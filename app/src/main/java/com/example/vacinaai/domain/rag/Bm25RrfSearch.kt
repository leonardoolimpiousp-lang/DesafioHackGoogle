package com.example.vacinaai.domain.rag

import com.example.vacinaai.domain.model.ChunkManual
import com.example.vacinaai.domain.model.FichaVacina
import kotlin.math.ln

data class TrechoRecuperado(
    val chunk: ChunkManual,
    val score: Double,
    val evidencia: Double,
)

data class ResultadoBuscaRag(
    val trechos: List<TrechoRecuperado>,
    val relevante: Boolean,
    val melhorEvidencia: Double,
    val limiar: Double,
    val vacinas: List<String>,
)

data class VacinasDetectadas(
    val slugs: List<String>,
    val tokens: Set<String>,
)

/**
 * Busca lexical local BM25 + RRF + boost por vacina sobre os chunks do manual.
 */
class Bm25RrfSearch(
    private val chunks: List<ChunkManual>,
    fichas: List<FichaVacina>,
) {
    private data class PadraoVacina(val slug: String, val frases: List<List<String>>)

    private val siglasFichas: Set<String> = fichas
        .mapNotNull { it.sigla?.let { s -> TextoNormalizer.normalizar(s) }?.takeIf { s -> s.isNotEmpty() } }
        .toSet()

    private val genericos: Set<String> = TextoNormalizer.tokenizar(
        "vacina vacinas contra dose doses adulto adulta infantil oral injetável atenuada inativada",
    ).toSet()

    private val padroesVacina: List<PadraoVacina> = fichas.map { f ->
        val nomes = buildList {
            add(f.nome)
            add(f.slug.replace("-", " "))
            f.sigla?.let { add(it) }
            addAll(f.apelidos)
        }
        val frases = nomes
            .map { n -> TextoNormalizer.tokenizar(n, siglasFichas).filter { it !in genericos } }
            .filter { it.isNotEmpty() }
        PadraoVacina(slug = f.slug, frases = frases)
    }

    private val tfs: List<Map<String, Int>>
    private val tamanhos: IntArray
    private val df: Map<String, Int>
    private val mediaTamanho: Double

    init {
        val tfList = ArrayList<Map<String, Int>>(chunks.size)
        val tamArr = IntArray(chunks.size)
        val dfMap = HashMap<String, Int>()

        chunks.forEachIndexed { i, c ->
            val toks = TextoNormalizer.tokenizar("${c.secaoId} ${c.secaoTitulo} ${c.texto}", siglasFichas)
            val tf = HashMap<String, Int>()
            for (t in toks) tf[t] = (tf[t] ?: 0) + 1
            for (t in tf.keys) dfMap[t] = (dfMap[t] ?: 0) + 1
            tfList.add(tf)
            tamArr[i] = toks.size
        }

        tfs = tfList
        tamanhos = tamArr
        df = dfMap
        mediaTamanho = if (tamArr.isEmpty()) 1.0 else tamArr.sum().toDouble() / tamArr.size
    }

    fun detectarVacinas(pergunta: String): VacinasDetectadas {
        val toks = TextoNormalizer.tokenizar(pergunta, siglasFichas).toSet()
        val slugs = mutableListOf<String>()
        val tokens = mutableSetOf<String>()
        for (p in padroesVacina) {
            val casadas = p.frases.filter { frase -> frase.all { it in toks } }
            if (casadas.isNotEmpty()) {
                slugs.add(p.slug)
                for (frase in casadas) tokens.addAll(frase)
            }
        }
        return VacinasDetectadas(slugs = slugs, tokens = tokens)
    }

    private fun idf(termo: String): Double {
        val n = chunks.size.toDouble()
        val d = (df[termo] ?: 0).toDouble()
        return ln(1.0 + (n - d + 0.5) / (d + 0.5))
    }

    private fun avaliarRelevancia(
        trechos: List<TrechoRecuperado>,
        melhorEvidencia: Double,
        limiar: Double,
        slugs: List<String>,
    ): Boolean {
        if (trechos.isEmpty()) return false
        if (melhorEvidencia >= limiar) return true
        return trechos.any { it.chunk.vacinaSlug != null && it.chunk.vacinaSlug in slugs }
    }

    private fun fundirRrf(listas: List<List<Int>>): Map<Int, Double> {
        val scores = HashMap<Int, Double>()
        for (lista in listas) {
            lista.forEachIndexed { pos, idx ->
                scores[idx] = (scores[idx] ?: 0.0) + 1.0 / (RRF_K + pos + 1)
            }
        }
        return scores
    }

    fun buscar(pergunta: String, k: Int = DEFAULT_K, limiar: Double = DEFAULT_LIMIAR): ResultadoBuscaRag {
        val termos = TextoNormalizer.tokenizar(pergunta, siglasFichas).distinct()
        val (slugs, tokensVacina) = detectarVacinas(pergunta)
        val k1 = 1.2
        val b = 0.75

        val massaTotal = termos.sumOf { idf(it) }
        val bm25 = DoubleArray(chunks.size)
        val cobertura = DoubleArray(chunks.size)

        chunks.forEachIndexed { i, c ->
            val tf = tfs[i]
            val tam = tamanhos[i].toDouble()
            val daVacina = c.vacinaSlug != null && c.vacinaSlug in slugs
            var score = 0.0
            var coberto = 0.0
            for (t in termos) {
                val f = tf[t] ?: 0
                val w = idf(t)
                if (f > 0) {
                    val denom = f + k1 * (1.0 - b + (b * tam) / maxOf(1.0, mediaTamanho))
                    score += (w * (f * (k1 + 1.0))) / denom
                    coberto += w
                } else if (daVacina && t in tokensVacina) {
                    coberto += w
                }
            }
            bm25[i] = score
            cobertura[i] = if (massaTotal > 0.0) coberto / massaTotal else 0.0
        }

        val comparator = Comparator<Int> { a, b2 ->
            val diff = bm25[b2].compareTo(bm25[a])
            if (diff != 0) diff else a.compareTo(b2)
        }

        val listaLexica = chunks.indices.filter { bm25[it] > 0.0 }.sortedWith(comparator)
        val listaVacina = chunks.indices
            .filter { i ->
                val s = chunks[i].vacinaSlug
                s != null && s in slugs
            }
            .sortedWith(comparator)

        val fundido = fundirRrf(listOf(listaLexica, listaVacina))
        val trechos = fundido.entries
            .sortedWith(
                Comparator<Map.Entry<Int, Double>> { a, b2 ->
                    val diff = b2.value.compareTo(a.value)
                    if (diff != 0) diff else a.key.compareTo(b2.key)
                },
            )
            .take(k)
            .map { (idx, score) ->
                TrechoRecuperado(chunk = chunks[idx], score = score, evidencia = cobertura[idx])
            }

        val melhorEvidencia = trechos.maxOfOrNull { it.evidencia } ?: 0.0
        return ResultadoBuscaRag(
            trechos = trechos,
            relevante = avaliarRelevancia(trechos, melhorEvidencia, limiar, slugs),
            melhorEvidencia = melhorEvidencia,
            limiar = limiar,
            vacinas = slugs,
        )
    }

    companion object {
        const val RRF_K = 60
        const val DEFAULT_K = 6
        const val DEFAULT_LIMIAR = 0.4
    }
}
