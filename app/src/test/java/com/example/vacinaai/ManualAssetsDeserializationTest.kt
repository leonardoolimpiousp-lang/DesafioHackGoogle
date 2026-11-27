package com.example.vacinaai

import com.example.vacinaai.domain.model.ChunkManual
import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.domain.rag.Bm25RrfSearch
import com.example.vacinaai.domain.rag.CitacaoValidator
import com.example.vacinaai.domain.rag.ExtrativaFallback
import com.example.vacinaai.domain.search.VacinaSearchEngine
import com.example.vacinaai.domain.search.toItemBusca
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManualAssetsDeserializationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun assetFile(name: String): File {
        val candidates = listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name"),
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Asset não encontrado: $name (cwd=${File(".").absolutePath})")
    }

    @Test
    fun deserializaFichasEChunksReaisEExecutaBuscaERagEndToEnd() {
        val fichas = json.decodeFromString<List<FichaVacina>>(assetFile("fichas.json").readText())
        val chunks = json.decodeFromString<List<ChunkManual>>(assetFile("chunks.json").readText())

        assertTrue("Esperava fichas carregadas", fichas.isNotEmpty())
        assertTrue("Esperava chunks carregados", chunks.isNotEmpty())

        // Busca de vacina sobre o catálogo real
        val buscaVacina = VacinaSearchEngine.buscarVacinas(fichas.map { it.toItemBusca() }, "sarampo")
        assertTrue("Esperava encontrar vacina para sarampo", buscaVacina.any { it.item.slug == "triplice-viral" })

        // Busca BM25+RRF + resposta extrativa + validador de citação sobre o corpus real
        val rag = Bm25RrfSearch(chunks = chunks, fichas = fichas)
        val res = rag.buscar("simultaneidade da vacina contra sarampo")
        assertTrue("Esperava resultado relevante no corpus real", res.relevante)
        assertTrue("Esperava trechos recuperados", res.trechos.isNotEmpty())

        val bruta = ExtrativaFallback.responder("simultaneidade da vacina contra sarampo", res.trechos)
        val validada = CitacaoValidator.validarResposta(bruta, res.trechos.map { it.chunk })
        assertTrue("Esperava resposta validada com citação", validada.resposta.constaNoManual)
        assertTrue("Esperava ao menos 1 citação com trecho", validada.trechos.isNotEmpty())
    }
}
