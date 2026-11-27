package com.example.vacinaai

import com.example.vacinaai.domain.rag.TextoNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextoNormalizerTest {
    @Test
    fun removeAcentosEBaixaCaixa() {
        assertEquals(
            "rubeola, vacinacao e contraindicacoes",
            TextoNormalizer.normalizar("Rubéola, VACINAÇÃO e Contraindicações"),
        )
    }

    @Test
    fun casaTermosComESemAcento() {
        assertEquals(TextoNormalizer.tokenizar("triplice"), TextoNormalizer.tokenizar("tríplice"))
        assertEquals(TextoNormalizer.tokenizar("contraindicacao"), TextoNormalizer.tokenizar("contraindicações"))
    }

    @Test
    fun removeStopwordsEAplicaRadicalLeve() {
        val t = TextoNormalizer.tokenizar("Qual o esquema das vacinas para a criança?")
        assertFalse("qual" in t)
        assertFalse("o" in t)
        assertFalse("para" in t)
        assertEquals(TextoNormalizer.tokenizar("esquema vacina criancas"), t)
    }

    @Test
    fun preservaSiglasENumeros() {
        val t = TextoNormalizer.tokenizar("Aplicar SCR, VFA e BCG; reforço com dTpa e HPV4")
        assertTrue(t.containsAll(listOf("scr", "vfa", "bcg", "dtpa", "hpv4")))
        assertEquals(listOf("scr"), TextoNormalizer.tokenizar("scr"))
        assertTrue("dt" in TextoNormalizer.tokenizar("vacina dT"))
        assertTrue("30" in TextoNormalizer.tokenizar("intervalo de 30 dias"))
    }

    @Test
    fun divideFrasesEContaPalavras() {
        assertEquals(3, TextoNormalizer.dividirFrases("Primeira frase. Segunda frase? Terceira").size)
        assertEquals(6, TextoNormalizer.contarPalavras("Volte à UBS em 30 dias."))
    }
}
