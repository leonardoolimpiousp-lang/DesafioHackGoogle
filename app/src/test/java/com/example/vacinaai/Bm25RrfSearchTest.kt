package com.example.vacinaai

import com.example.vacinaai.domain.model.ChunkManual
import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.domain.rag.Bm25RrfSearch
import com.example.vacinaai.domain.rag.CitacaoValidator
import com.example.vacinaai.domain.rag.ExtrativaFallback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Bm25RrfSearchTest {
    private val fichas = listOf(
        FichaVacina(
            slug = "triplice-viral",
            nome = "Vacina sarampo, caxumba e rubéola (tríplice viral)",
            sigla = "SCR",
            apelidos = listOf("tríplice viral", "SCR", "sarampo", "caxumba", "rubéola"),
            secao = "12.2.12",
            paginaIni = 203,
            paginaFim = 206,
        ),
        FichaVacina(
            slug = "bcg",
            nome = "Vacina BCG",
            sigla = "BCG",
            apelidos = listOf("BCG", "tuberculose"),
            secao = "12.2.1",
            paginaIni = 177,
            paginaFim = 181,
        ),
    )

    private val chunks = listOf(
        ChunkManual(
            id = "scr-simult",
            documentoId = "manual-normas-vacinacao",
            versao = "2024-2ed-rev",
            secaoId = "12.2.12",
            secaoTitulo = "Vacina sarampo, caxumba e rubéola",
            paginaIni = 205,
            paginaFim = 206,
            vacinaSlug = "triplice-viral",
            texto = "Em crianças menores de 2 anos, não administrar a vacina tríplice viral simultaneamente com a vacina febre amarela. Respeitar o intervalo entre as duas vacinas.",
        ),
        ChunkManual(
            id = "conservacao",
            documentoId = "manual-normas-vacinacao",
            versao = "2024-2ed-rev",
            secaoId = "9.4.3",
            secaoTitulo = "Conservação dos imunobiológicos",
            paginaIni = 119,
            paginaFim = 119,
            vacinaSlug = null,
            texto = "Os imunobiológicos devem ser conservados em temperatura positiva na câmara refrigerada.",
        ),
        ChunkManual(
            id = "bcg-lesao",
            documentoId = "manual-normas-vacinacao",
            versao = "2024-2ed-rev",
            secaoId = "12.2.1",
            secaoTitulo = "Vacina BCG",
            paginaIni = 177,
            paginaFim = 181,
            vacinaSlug = "bcg",
            texto = "A lesão vacinal da BCG evolui com mácula, pústula, crosta e cicatriz. Não cobrir a lesão.",
        ),
    )

    private val search = Bm25RrfSearch(chunks = chunks, fichas = fichas)

    @Test
    fun achaSimultaneidadeSiglaESemAcento() {
        val r = search.buscar("Posso aplicar tríplice viral e febre amarela juntas num bebê?")
        assertEquals("scr-simult", r.trechos.first().chunk.id)
        assertTrue(r.relevante)

        val r2 = search.buscar("conservacao dos imunobiologicos")
        assertEquals("conservacao", r2.trechos.first().chunk.id)

        val r3 = search.buscar("cuidados com a lesão da BCG")
        assertEquals("bcg-lesao", r3.trechos.first().chunk.id)
    }

    @Test
    fun perguntaForaDoManualFicaAbaixoDoLimiar() {
        val r = search.buscar("Qual o esquema da vacina da dengue?")
        assertFalse(r.relevante)
    }

    @Test
    fun detectaVacinasPorApelidoESiglaEPassaNoValidador() {
        assertTrue("triplice-viral" in search.detectarVacinas("vacina contra sarampo").slugs)
        assertTrue("triplice-viral" in search.detectarVacinas("SCR").slugs)

        val r = search.buscar("tríplice viral e febre amarela em menores de 2 anos")
        val bruta = ExtrativaFallback.responder("tríplice viral e febre amarela em menores de 2 anos", r.trechos)
        val validada = CitacaoValidator.validarResposta(bruta, r.trechos.map { it.chunk })
        assertTrue(validada.resposta.constaNoManual)
        assertEquals("12.2.12", validada.resposta.citacoes.first().secao)
        assertEquals(205, validada.resposta.citacoes.first().pagina)
        assertEquals(206, validada.resposta.citacoes.first().paginaFim)
        assertEquals("scr-simult", validada.resposta.citacoes.first().chunkId)
        assertTrue(validada.resposta.resposta.contains("febre amarela"))
    }
}
