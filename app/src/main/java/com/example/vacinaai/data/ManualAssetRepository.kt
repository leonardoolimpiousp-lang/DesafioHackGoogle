package com.example.vacinaai.data

import android.content.Context
import com.example.vacinaai.domain.model.ChunkManual
import com.example.vacinaai.domain.model.FeedbackRegistro
import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.domain.rag.Bm25RrfSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ManualAssetRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mutex = Mutex()

    @Volatile
    private var fichasCache: List<FichaVacina>? = null

    @Volatile
    private var chunksCache: List<ChunkManual>? = null

    @Volatile
    private var searchEngineCache: Bm25RrfSearch? = null

    private val feedbacks = mutableListOf<FeedbackRegistro>()

    suspend fun listarFichas(): List<FichaVacina> {
        fichasCache?.let { return it }
        return mutex.withLock {
            fichasCache?.let { return it }
            withContext(Dispatchers.IO) {
                val raw = context.assets.open("fichas.json").bufferedReader().use { it.readText() }
                val decoded = json.decodeFromString<List<FichaVacina>>(raw)
                fichasCache = decoded
                decoded
            }
        }
    }

    suspend fun obterFicha(slug: String): FichaVacina? =
        listarFichas().find { it.slug == slug }

    fun obterFichaEmMemoria(slug: String): FichaVacina? =
        fichasCache?.find { it.slug == slug }

    suspend fun listarChunks(): List<ChunkManual> {
        chunksCache?.let { return it }
        return mutex.withLock {
            chunksCache?.let { return it }
            withContext(Dispatchers.IO) {
                val raw = context.assets.open("chunks.json").bufferedReader().use { it.readText() }
                val decoded = json.decodeFromString<List<ChunkManual>>(raw)
                chunksCache = decoded
                decoded
            }
        }
    }

    suspend fun obterMotorBuscaRag(): Bm25RrfSearch {
        searchEngineCache?.let { return it }
        val fichas = listarFichas()
        val chunks = listarChunks()
        return mutex.withLock {
            searchEngineCache?.let { return it }
            withContext(Dispatchers.Default) {
                Bm25RrfSearch(chunks = chunks, fichas = fichas).also { searchEngineCache = it }
            }
        }
    }

    suspend fun registrarFeedback(registro: FeedbackRegistro) {
        withContext(Dispatchers.IO) {
            synchronized(feedbacks) {
                feedbacks.add(registro)
            }
            val prefs = context.getSharedPreferences("vacinai_feedback", Context.MODE_PRIVATE)
            val count = prefs.getInt("count", 0)
            prefs.edit()
                .putInt("count", count + 1)
                .putBoolean("last_util", registro.util)
                .putString("last_motivo", registro.motivo)
                .putString("last_hash", registro.perguntaHash)
                .apply()
        }
    }
}
