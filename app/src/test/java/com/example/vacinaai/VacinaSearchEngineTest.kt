package com.example.vacinaai

import com.example.vacinaai.domain.model.Publico
import com.example.vacinaai.domain.search.ItemBusca
import com.example.vacinaai.domain.search.VacinaSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VacinaSearchEngineTest {
    private val itens = listOf(
        ItemBusca(
            slug = "triplice-viral",
            nome = "Vacina sarampo, caxumba e rubéola (tríplice viral)",
            sigla = "SCR",
            apelidos = listOf("tríplice viral", "SCR", "sarampo", "caxumba", "rubéola"),
            publicos = listOf(Publico.CRIANCA, Publico.ADOLESCENTE, Publico.ADULTO),
        ),
        ItemBusca(
            slug = "febre-amarela",
            nome = "Vacina febre amarela (atenuada)",
            sigla = "VFA",
            apelidos = listOf("febre amarela", "VFA", "FA"),
            publicos = listOf(Publico.CRIANCA, Publico.ADULTO),
        ),
        ItemBusca(
            slug = "tetraviral",
            nome = "Vacina sarampo, caxumba, rubéola e varicela (tetraviral)",
            sigla = "SCRV",
            apelidos = listOf("tetraviral", "SCRV", "varicela", "catapora", "sarampo"),
            publicos = listOf(Publico.CRIANCA),
        ),
        ItemBusca(
            slug = "influenza",
            nome = "Vacina influenza trivalente",
            apelidos = listOf("gripe", "influenza"),
            publicos = listOf(Publico.CRIANCA, Publico.GESTANTE, Publico.IDOSO),
        ),
    )

    private fun slugs(termo: String) = VacinaSearchEngine.buscarVacinas(itens, termo).map { it.item.slug }

    @Test
    fun normalizarRemoveAcentoCaixaPontuacao() {
        assertEquals("triplice viral", VacinaSearchEngine.normalizar("  Tríplice-VIRAL! "))
    }

    @Test
    fun distanciaContaEdicoesETransposicao() {
        assertEquals(1, VacinaSearchEngine.distancia("trplice", "triplice"))
        assertEquals(1, VacinaSearchEngine.distancia("tirplice", "triplice"))
        assertEquals(0, VacinaSearchEngine.distancia("abc", "abc"))
    }

    @Test
    fun buscaPorNomeSemAcentoSiglaDoencaEComposto() {
        assertEquals("triplice-viral", slugs("triplice").first())
        assertEquals("triplice-viral", slugs("SCR").first())
        assertEquals("triplice-viral", slugs("scr").first())
        val sarampo = slugs("sarampo")
        assertTrue("triplice-viral" in sarampo)
        assertTrue("tetraviral" in sarampo)
        assertFalse("febre-amarela" in sarampo)
        assertEquals("febre-amarela", slugs("febre amarela").first())
        assertEquals(listOf("febre-amarela"), slugs("VFA"))
    }

    @Test
    fun toleraErroDeDigitacaoMasNaoEmSiglasCurtas() {
        assertEquals("triplice-viral", slugs("trplice").first())
        assertEquals("febre-amarela", slugs("febre amarla").first())
        assertEquals(emptyList<String>(), slugs("SCX"))
        assertEquals(emptyList<String>(), slugs("dengue"))
        assertEquals(emptyList<String>(), slugs("   "))
    }

    @Test
    fun informaTermoCasadoERanqueiaExatoAcimaDePrefixo() {
        val primeiro = VacinaSearchEngine.buscarVacinas(itens, "gripe").first()
        assertEquals("influenza", primeiro.item.slug)
        assertEquals("gripe", primeiro.casouCom)

        val scr = VacinaSearchEngine.buscarVacinas(itens, "SCR")
        assertEquals("triplice-viral", scr[0].item.slug)
        assertEquals("tetraviral", scr[1].item.slug)
    }
}
