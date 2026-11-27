package com.example.vacinaai.domain.profissional

import com.example.vacinaai.domain.model.Citacao
import com.example.vacinaai.domain.model.EstadoDose
import com.example.vacinaai.domain.paciente.FormatacaoPaciente
import java.security.MessageDigest

object RespostaFormatters {
    private val PRIMEIRA_FRASE_REGEX = Regex("[.!?](?=\\s+[A-ZÁÉÍÓÚÂÊÔÃÕÀÇ])")
    private val DOSE_NUM_REGEX = Regex("^D(\\d+)$", RegexOption.IGNORE_CASE)

    fun rotuloPaginas(pagina: Int, paginaFim: Int?): String =
        if (paginaFim != null && paginaFim != pagina) "$pagina–$paginaFim" else "$pagina"

    fun rotuloCitacao(c: Citacao): String = "§ ${c.secao} · p. ${rotuloPaginas(c.pagina, c.paginaFim)}"

    fun nomeAcessivelCitacao(c: Citacao): String {
        val paginas = if (c.paginaFim != null && c.paginaFim != c.pagina) {
            "páginas ${c.pagina} a ${c.paginaFim}"
        } else {
            "página ${c.pagina}"
        }
        return "Fonte: seção ${c.secao}, $paginas do manual. Abrir trecho"
    }

    fun separarPrimeiraFrase(texto: String): Pair<String, String> {
        val limpo = texto.trim()
        val m = PRIMEIRA_FRASE_REGEX.find(limpo) ?: return limpo to ""
        val corte = m.range.first + 1
        return limpo.substring(0, corte) to limpo.substring(corte).trim()
    }

    fun anexarTrechos(citacoes: List<Citacao>, trechos: List<Citacao>): List<Citacao> =
        citacoes.map { c ->
            if (!c.trecho.isNullOrBlank()) {
                c
            } else {
                val achado = trechos.find { c.chunkId != null && it.chunkId == c.chunkId }
                    ?: trechos.find { it.secao == c.secao && it.pagina == c.pagina }
                if (!achado?.trecho.isNullOrBlank()) c.copy(trecho = achado?.trecho) else c
            }
        }

    fun citacoesUnicas(citacoes: List<Citacao>): List<Citacao> {
        val vistas = mutableSetOf<String>()
        return citacoes.filter { c ->
            vistas.add("${c.secao}|${c.pagina}|${c.paginaFim ?: ""}")
        }
    }

    /** SHA-256 em hexadecimal da pergunta (nunca envia o texto livre no feedback). */
    fun hashPergunta(pergunta: String): String {
        val bytes = pergunta.trim().lowercase().toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    // ---------- Helpers do DoseStamp ----------

    fun rotuloPorExtenso(rotulo: String): String {
        val r = rotulo.trim()
        val m = DOSE_NUM_REGEX.matchEntire(r)
        return if (m != null) "dose ${m.groupValues[1]}" else r.lowercase()
    }

    fun rotuloNoCarimbo(rotulo: String): String {
        val r = rotulo.trim()
        return if (r.length <= 3) r else "${r.take(3)}."
    }

    fun textoEstadoDose(estado: EstadoDose, data: String? = null): String {
        val d = data?.let { FormatacaoPaciente.formatarDataBR(it) }
        return when (estado) {
            EstadoDose.APLICADA -> if (d != null) "aplicada em $d" else "aplicada"
            EstadoDose.PENDENTE -> if (d != null) "a partir de $d" else "pendente"
            EstadoDose.ATRASADA -> if (d != null) "atrasada desde $d" else "atrasada"
            EstadoDose.NAO_INDICADA -> "não se aplica nesta idade"
        }
    }

    fun nomeAcessivelDose(
        vacina: String,
        rotulo: String,
        estado: EstadoDose,
        data: String? = null,
        lote: String? = null,
    ): String {
        val partes = mutableListOf(vacina, rotuloPorExtenso(rotulo))
        val texto = textoEstadoDose(estado, data)
        partes.add(if (estado == EstadoDose.PENDENTE && data != null) "pendente, $texto" else texto)
        if (estado == EstadoDose.APLICADA && !lote.isNullOrBlank()) {
            partes.add("lote $lote")
        }
        return partes.joinToString(", ")
    }
}
