package com.example.vacinaai

import com.example.vacinaai.domain.model.NivelLinguagem
import com.example.vacinaai.domain.model.PictogramaId
import com.example.vacinaai.domain.rag.FonteMontada
import com.example.vacinaai.domain.rag.PacienteAdapter
import com.example.vacinaai.domain.rag.SaidaBlocoModelo
import com.example.vacinaai.domain.rag.SaidaModeloPaciente
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PacienteAdapterTest {
    private val textoResposta =
        "Em menores de 2 anos, não aplicar tríplice viral e febre amarela no mesmo dia. O intervalo é de 30 dias, mínimo de 15 dias."

    private val fonte = FonteMontada(
        titulo = "Orientação sobre a vacina",
        texto = textoResposta,
        paginasFonte = listOf(205, 206),
    )

    @Test
    fun extraiDigitosDecimaisEPorExtenso() {
        val nums = PacienteAdapter.extrairNumeros("0,5 mL aos 15 meses, trinta dias, duas doses")
        assertEquals(setOf("0.5", "15", "2", "30"), nums)
    }

    @Test
    fun detectaNumerosNovosEBlocaSaidaComNumeroInventado() {
        assertEquals(emptyList<String>(), PacienteAdapter.numerosNovos("Espere trinta dias. No mínimo 15.", textoResposta))
        assertEquals(listOf("60"), PacienteAdapter.numerosNovos("Volte em 60 dias.", textoResposta))
        assertEquals(listOf("3"), PacienteAdapter.numerosNovos("Tome três doses.", textoResposta))

        val rejeitada = PacienteAdapter.sanearSaidaModelo(
            SaidaModeloPaciente(
                titulo = "Duas vacinas",
                blocos = listOf(SaidaBlocoModelo("calendario", "Espere 45 dias entre as vacinas.")),
            ),
            fonte,
            NivelLinguagem.BEM_SIMPLES,
        )
        assertNull(rejeitada)
    }

    @Test
    fun saidaValidaFiltraPictogramaForaDaListaEUsaPaginasDaFonte() {
        val tela = PacienteAdapter.sanearSaidaModelo(
            SaidaModeloPaciente(
                titulo = "Duas vacinas",
                blocos = listOf(
                    SaidaBlocoModelo("calendario", "Espere 30 dias entre as duas vacinas."),
                    SaidaBlocoModelo("foguete", "Nunca no mesmo dia antes dos 2 anos."),
                ),
            ),
            fonte,
            NivelLinguagem.BEM_SIMPLES,
        )
        assertNotNull(tela)
        assertEquals(listOf(PictogramaId.CALENDARIO, null), tela!!.blocos.map { it.pictograma })
        assertEquals(listOf(205, 206), tela.paginasFonte)
    }

    @Test
    fun fallbackDeterministicoGeraUmaFrasePorBlocoSemPictograma() {
        val tela = PacienteAdapter.telaDeterministica(fonte, NivelLinguagem.SIMPLES)
        assertEquals(2, tela.blocos.size)
        assertTrue(tela.blocos.all { it.pictograma == null })
    }
}
