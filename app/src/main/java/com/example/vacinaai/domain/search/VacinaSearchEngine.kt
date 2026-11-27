package com.example.vacinaai.domain.search

import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.domain.model.Publico
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class ItemBusca(
    val slug: String,
    val nome: String,
    val sigla: String? = null,
    val apelidos: List<String> = emptyList(),
    val publicos: List<Publico> = emptyList(),
)

fun FichaVacina.toItemBusca(): ItemBusca = ItemBusca(
    slug = slug,
    nome = nome,
    sigla = sigla,
    apelidos = apelidos,
    publicos = publicos,
)

data class ResultadoBuscaVacina(
    val item: ItemBusca,
    val pontuacao: Int,
    val casouCom: String,
)

/**
 * Busca de vacina por nome, sigla e apelidos (P0-1).
 * Tolerante a acento, caixa e erro de digitação (Damerau-Levenshtein OSA).
 */
object VacinaSearchEngine {
    private val DIACRITICOS = Regex("\\p{Mn}+")
    private val NAO_ALFANUM = Regex("[^a-z0-9]+")
    private val PT_BR = Locale.Builder().setLanguage("pt").setRegion("BR").build()

    /** Minúsculas, sem acento, só letras e dígitos separados por um espaço. */
    fun normalizar(texto: String): String {
        val semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(DIACRITICOS, "")
            .lowercase(Locale.ROOT)
        return semAcento.replace(NAO_ALFANUM, " ").trim()
    }

    /** Distância de Damerau-Levenshtein (variante OSA: troca de letras vizinhas custa 1). */
    fun distancia(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        val linhas = a.length + 1
        val colunas = b.length + 1
        val d = IntArray(linhas * colunas)
        fun at(i: Int, j: Int) = d[i * colunas + j]

        for (i in 0 until linhas) d[i * colunas] = i
        for (j in 0 until colunas) d[j] = j

        for (i in 1 until linhas) {
            for (j in 1 until colunas) {
                val custo = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(
                    at(i - 1, j) + 1,
                    at(i, j - 1) + 1,
                    at(i - 1, j - 1) + custo,
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    v = minOf(v, at(i - 2, j - 2) + 1)
                }
                d[i * colunas + j] = v
            }
        }
        return at(a.length, b.length)
    }

    private fun tolerancia(tamanho: Int): Int = when {
        tamanho < 4 -> 0
        tamanho < 7 -> 1
        else -> 2
    }

    private fun distanciaPalavra(termo: String, palavra: String): Int {
        var melhor = distancia(termo, palavra)
        for (n in (termo.length - 1)..(termo.length + 1)) {
            if (n > 0 && n < palavra.length) {
                melhor = minOf(melhor, distancia(termo, palavra.substring(0, n)))
            }
        }
        return melhor
    }

    private fun pontuarTermo(consulta: String, alvo: String): Int {
        if (consulta.isEmpty() || alvo.isEmpty()) return 0
        if (alvo == consulta) return 100
        if (alvo.startsWith(consulta)) return 90
        val palavras = alvo.split(" ")
        if (palavras.any { it.startsWith(consulta) }) return 80
        if (alvo.contains(consulta)) return 70

        val tokens = consulta.split(" ")
        var erros = 0
        for (token in tokens) {
            if (palavras.any { it.startsWith(token) }) continue
            val limite = tolerancia(token.length)
            if (limite == 0) return 0
            val menor = palavras.minOf { distanciaPalavra(token, it) }
            if (menor > limite) return 0
            erros += menor
        }
        return if (erros == 0) 65 else maxOf(10, 60 - erros * 10)
    }

    fun buscarVacinas(itens: List<ItemBusca>, termo: String, limite: Int = 8): List<ResultadoBuscaVacina> {
        val consulta = normalizar(termo)
        if (consulta.isEmpty()) return emptyList()

        val resultados = mutableListOf<ResultadoBuscaVacina>()
        for (item in itens) {
            val candidatos = buildList {
                add(item.nome)
                item.sigla?.takeIf { it.isNotBlank() }?.let { add(it) }
                addAll(item.apelidos.filter { it.isNotBlank() })
            }
            var melhor = 0
            var casouCom = item.nome
            for (candidato in candidatos) {
                val p = pontuarTermo(consulta, normalizar(candidato))
                if (p > melhor) {
                    melhor = p
                    casouCom = candidato
                }
            }
            if (melhor > 0) {
                resultados.add(ResultadoBuscaVacina(item = item, pontuacao = melhor, casouCom = casouCom))
            }
        }

        val collator = Collator.getInstance(PT_BR)
        return resultados
            .sortedWith(
                Comparator<ResultadoBuscaVacina> { a, b ->
                    val diff = b.pontuacao.compareTo(a.pontuacao)
                    if (diff != 0) diff else collator.compare(a.item.nome, b.item.nome)
                },
            )
            .take(limite)
    }

    fun ordenarPorNomePtBr(itens: List<ItemBusca>): List<ItemBusca> {
        val collator = Collator.getInstance(PT_BR)
        return itens.sortedWith { a, b -> collator.compare(a.nome, b.nome) }
    }
}
