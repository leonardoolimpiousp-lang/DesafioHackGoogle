package com.example.vacinaai.domain.rag

import com.example.vacinaai.domain.model.ChunkManual
import com.example.vacinaai.domain.model.Citacao
import com.example.vacinaai.domain.model.RespostaRag

data class RespostaValidada(
    val resposta: RespostaRag,
    val trechos: List<Citacao>,
    val descartadas: Int,
)

/**
 * Validador de citações: só passa citação que casa com um trecho efetivamente recuperado.
 * Regra: mesma seção (ou seção/subseção uma da outra) E página dentro de [paginaIni, paginaFim].
 * Sem citação válida, ou constaNoManual=false → recusa.
 */
object CitacaoValidator {
    private val PALAVRAS_SECAO = Regex("\\b(secao|subsecao|item|capitulo|cap)\\b\\.?")
    private val ESPACOS = Regex("\\s+")
    private val PONTO_FINAL = Regex("[.\\s]+$")

    fun normalizarSecao(secao: String): String =
        TextoNormalizer.normalizar(secao)
            .replace("§", " ")
            .replace(PALAVRAS_SECAO, " ")
            .replace(ESPACOS, " ")
            .trim()
            .replace(PONTO_FINAL, "")

    fun secaoCasa(citada: String, doTrecho: String): Boolean {
        val a = normalizarSecao(citada)
        val b = normalizarSecao(doTrecho)
        if (a.isEmpty() || b.isEmpty()) return false
        return a == b || a.startsWith("$b.") || b.startsWith("$a.")
    }

    private fun encontrarTrecho(c: Citacao, chunks: List<ChunkManual>): ChunkManual? =
        chunks.find { ch ->
            secaoCasa(c.secao, ch.secaoId) && c.pagina in ch.paginaIni..ch.paginaFim
        }

    fun validarResposta(bruta: RespostaRag, chunks: List<ChunkManual>): RespostaValidada {
        if (!bruta.constaNoManual || bruta.resposta.isBlank()) {
            return RespostaValidada(
                resposta = RecusaManual.respostaRecusa(),
                trechos = emptyList(),
                descartadas = bruta.citacoes.size,
            )
        }

        val validas = mutableListOf<Citacao>()
        val vistas = mutableSetOf<String>()

        for (c in bruta.citacoes) {
            val ch = encontrarTrecho(c, chunks) ?: continue
            val secao = if (normalizarSecao(c.secao).length < normalizarSecao(ch.secaoId).length) {
                ch.secaoId
            } else {
                c.secao.trim()
            }
            val paginaFim = c.paginaFim?.takeIf { it > c.pagina && it <= ch.paginaFim }
            val chave = "${normalizarSecao(secao)}|${c.pagina}|${paginaFim ?: ""}"
            if (!vistas.add(chave)) continue

            validas.add(
                Citacao(
                    secao = secao,
                    pagina = c.pagina,
                    paginaFim = paginaFim,
                    trecho = ch.texto,
                    chunkId = ch.id,
                ),
            )
        }

        val descartadas = bruta.citacoes.size - validas.size
        if (validas.isEmpty()) {
            return RespostaValidada(
                resposta = RecusaManual.respostaRecusa(),
                trechos = emptyList(),
                descartadas = descartadas,
            )
        }

        return RespostaValidada(
            resposta = RespostaRag(
                resposta = bruta.resposta.trim(),
                citacoes = validas,
                constaNoManual = true,
                confianca = bruta.confianca,
            ),
            trechos = validas,
            descartadas = descartadas,
        )
    }
}
