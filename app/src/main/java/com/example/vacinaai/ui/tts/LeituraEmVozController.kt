package com.example.vacinaai.ui.tts

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

enum class EstadoVoz {
    PARADO,
    FALANDO,
    PAUSADO,
}

/**
 * Controlador de leitura em voz alta em pt-BR (TextToSpeech nativo) para o Modo Paciente.
 * Suporta Ouvir / Pausar / Continuar por blocos, compatível com API 24+.
 */
class LeituraEmVozController(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _estado = mutableStateOf(EstadoVoz.PARADO)
    val estado: State<EstadoVoz> get() = _estado

    private val _disponivel = mutableStateOf(false)
    val disponivel: State<Boolean> get() = _disponivel

    private var fila: List<String> = emptyList()
    private var indiceAtual: Int = 0
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val ptBr = Locale.Builder().setLanguage("pt").setRegion("BR").build()
                val res = engine.setLanguage(ptBr)
                val ok = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ok) {
                    engine.setLanguage(Locale.getDefault())
                }
                engine.setSpeechRate(0.95f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (_estado.value != EstadoVoz.FALANDO) return@post
                            indiceAtual++
                            if (indiceAtual < fila.size) {
                                falarAtual()
                            } else {
                                _estado.value = EstadoVoz.PARADO
                                indiceAtual = 0
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { _estado.value = EstadoVoz.PARADO }
                    }
                })
                mainHandler.post { _disponivel.value = true }
            }
        }
    }

    fun ler(textos: List<String>) {
        val limpos = textos.map { it.trim() }.filter { it.isNotEmpty() }
        if (limpos.isEmpty() || !_disponivel.value) return
        fila = limpos
        indiceAtual = 0
        _estado.value = EstadoVoz.FALANDO
        falarAtual()
    }

    fun pausar() {
        if (_estado.value != EstadoVoz.FALANDO) return
        tts?.stop()
        _estado.value = EstadoVoz.PAUSADO
    }

    fun retomar() {
        if (_estado.value != EstadoVoz.PAUSADO || fila.isEmpty()) return
        if (indiceAtual >= fila.size) indiceAtual = 0
        _estado.value = EstadoVoz.FALANDO
        falarAtual()
    }

    fun parar() {
        tts?.stop()
        _estado.value = EstadoVoz.PARADO
        indiceAtual = 0
    }

    private fun falarAtual() {
        val texto = fila.getOrNull(indiceAtual) ?: return
        tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "vacinai-$indiceAtual")
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

@Composable
fun rememberLeituraEmVozController(): LeituraEmVozController {
    val context = LocalContext.current
    val controller = remember { LeituraEmVozController(context) }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return controller
}
