package com.example.vacinaai

import com.example.vacinaai.domain.model.CampoFicha
import com.example.vacinaai.domain.model.ChunkManual
import com.example.vacinaai.domain.model.Citacao
import com.example.vacinaai.domain.model.Confianca
import com.example.vacinaai.domain.model.RespostaRag
import com.example.vacinaai.domain.rag.CitacaoValidator
import com.example.vacinaai.domain.rag.RecusaManual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CitacaoValidatorTest {
    private val recuperados = listOf(
        ChunkManual(
            id = "c1",
            documentoId = "manual-normas-vacinacao",
            versao = "2024-2ed-rev",
            secaoId = "12.2.12",
            secaoTitulo = "Vacina sarampo, caxumba e rubéola",
            paginaIni = 205,
            paginaFim = 206,
            vacinaSlug = "triplice-viral",
            campo = CampoFicha.SIMULTANEIDADE,
            texto = "Texto original do manual sobre simultaneidade.",
        ),
        ChunkManual(
            id = "c2",
            documentoId = "manual-normas-vacinacao",
            versao = "2024-2ed-rev",
            secaoId = "Quadro 12",
            secaoTitulo = "Quadro",
            paginaIni = 98,
            paginaFim = 98,
            vacinaSlug = null,
            texto = "Quadro.",
        ),
    )

    private fun resposta(citacoes: List<Citacao>, consta: Boolean = true) = RespostaRag(
        resposta = "Em menores de 2 anos, não aplicar simultaneamente.",
        citacoes = citacoes,
        constaNoManual = consta,
        confianca = Confianca.ALTA,
    )

    @Test
    fun mantemCitacaoValidaEAnexaTrecho() {
        val v = CitacaoValidator.validarResposta(
            resposta(listOf(Citacao(secao = "12.2.12", pagina = 205, paginaFim = 206))),
            recuperados,
        )
        assertTrue(v.resposta.constaNoManual)
        assertEquals(1, v.resposta.citacoes.size)
        val c = v.resposta.citacoes.first()
        assertEquals("Texto original do manual sobre simultaneidade.", c.trecho)
        assertEquals("c1", c.chunkId)
    }

    @Test
    fun descartaCitacaoInvalidaEPaginaForaDoIntervalo() {
        val v1 = CitacaoValidator.validarResposta(
            resposta(listOf(Citacao("12.2.12", 205), Citacao("12.2.7", 205))),
            recuperados,
        )
        assertEquals(1, v1.resposta.citacoes.size)
        assertEquals(1, v1.descartadas)

        val v2 = CitacaoValidator.validarResposta(resposta(listOf(Citacao("12.2.12", 210))), recuperados)
        assertFalse(v2.resposta.constaNoManual)
        assertEquals(RecusaManual.MENSAGEM_RECUSA, v2.resposta.resposta)

        val v3 = CitacaoValidator.validarResposta(resposta(emptyList()), recuperados)
        assertFalse(v3.resposta.constaNoManual)
        assertTrue(v3.trechos.isEmpty())

        val v4 = CitacaoValidator.validarResposta(resposta(listOf(Citacao("12.2.12", 205)), consta = false), recuperados)
        assertEquals(RecusaManual.MENSAGEM_RECUSA, v4.resposta.resposta)
    }

    @Test
    fun aceitaSubsecaoSecaoMaeQuadrosEDeduplica() {
        assertTrue(CitacaoValidator.secaoCasa("12.2.12.1", "12.2.12"))
        assertTrue(CitacaoValidator.secaoCasa("§ 12.2.12", "12.2.12"))
        assertFalse(CitacaoValidator.secaoCasa("12.2.1", "12.2.12"))
        assertTrue(CitacaoValidator.secaoCasa("quadro 12", "Quadro 12"))
        assertFalse(CitacaoValidator.secaoCasa("Quadro 1", "Quadro 12"))

        val vMae = CitacaoValidator.validarResposta(resposta(listOf(Citacao("12.2", 206))), recuperados)
        assertEquals("12.2.12", vMae.resposta.citacoes.first().secao)

        val vDedup = CitacaoValidator.validarResposta(
            resposta(listOf(Citacao("12.2.12", 205, 230), Citacao("12.2.12", 205))),
            recuperados,
        )
        assertEquals(1, vDedup.resposta.citacoes.size)
        assertNull(vDedup.resposta.citacoes.first().paginaFim)
    }
}
