package com.example.vacinaai

import com.example.vacinaai.domain.model.PictogramaId
import com.example.vacinaai.domain.model.ProximaDose
import com.example.vacinaai.domain.paciente.CartaoPosVacinaBuilder
import com.example.vacinaai.domain.paciente.FormatacaoPaciente
import com.example.vacinaai.domain.paciente.OrientacoesFixas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CartaoPosVacinaTest {
    @Test
    fun bcgTrazEvolucaoNormalEDemaisVacinasNull() {
        val bcg = CartaoPosVacinaBuilder.montarCartao("bcg")
        assertNotNull(bcg.normal)
        val texto = bcg.normal!!.joinToString(" ") { it.texto }
        assertTrue(texto.contains("3 a 4 semanas"))
        assertTrue(texto.contains("4 e 5 semanas"))
        assertTrue(texto.contains("6 e 12 semanas"))
        assertTrue(texto.contains("água e sabão"))
        assertEquals(listOf(83, 84, 181, 272, 287), bcg.paginasFonte)

        val scr = CartaoPosVacinaBuilder.montarCartao("triplice-viral")
        assertNull(scr.normal)
        assertEquals(listOf(83, 84, 272, 287), scr.paginasFonte)
        assertTrue(scr.alarme.map { it.pictograma }.containsAll(listOf(PictogramaId.FALTA_AR, PictogramaId.ALERGIA, PictogramaId.RETORNO)))

        assertNull(CartaoPosVacinaBuilder.montarCartao("dengue").normal)
    }

    @Test
    fun textosFixosTemAte15PalavrasEPaginaValida() {
        val todos = OrientacoesFixas.ESPERA +
            OrientacoesFixas.ALARME +
            OrientacoesFixas.RETORNO +
            CartaoPosVacinaBuilder.NORMAL_POR_VACINA.values.flatten()
        for (o in todos) {
            assertTrue("Página inválida em ${o.texto}", o.pagina > 0)
            assertTrue("Seção vazia em ${o.texto}", o.secao.isNotBlank())
            val palavras = o.texto.trim().split(Regex("\\s+")).size
            assertTrue("Mais de 15 palavras (${palavras}): ${o.texto}", palavras <= 15)
        }
    }

    @Test
    fun lerProximaDoseEFormatacaoDeDatasEPaginas() {
        assertNull(CartaoPosVacinaBuilder.lerProximaDose("", "2027-03-15"))
        assertNull(CartaoPosVacinaBuilder.lerProximaDose("   ", ""))
        assertEquals(ProximaDose("D2"), CartaoPosVacinaBuilder.lerProximaDose(" D2 ", ""))
        assertEquals(
            ProximaDose("Reforço", "2027-03-15"),
            CartaoPosVacinaBuilder.lerProximaDose("Reforço", "2027-03-15"),
        )
        assertThrows(IllegalArgumentException::class.java) {
            CartaoPosVacinaBuilder.lerProximaDose("D2", "2027-02-30")
        }
        assertThrows(IllegalArgumentException::class.java) {
            CartaoPosVacinaBuilder.lerProximaDose("D2", "15/03/2027")
        }

        assertTrue(FormatacaoPaciente.ehDataIso("2028-02-29"))
        assertFalse(FormatacaoPaciente.ehDataIso("2027-02-29"))
        assertEquals("12/02/2026", FormatacaoPaciente.formatarDataBR("2026-02-12"))
        assertEquals("", FormatacaoPaciente.formatarPaginas(emptyList()))
        assertEquals("204", FormatacaoPaciente.formatarPaginas(listOf(204)))
        assertEquals("83, 84 e 287", FormatacaoPaciente.formatarPaginas(listOf(287, 83, 84, 84)))
    }
}
