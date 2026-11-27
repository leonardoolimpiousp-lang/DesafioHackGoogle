package com.example.vacinaai.data

import com.example.vacinaai.BuildConfig
import com.example.vacinaai.domain.model.Citacao
import com.example.vacinaai.domain.model.Confianca
import com.example.vacinaai.domain.model.FontePaciente
import com.example.vacinaai.domain.model.NivelLinguagem
import com.example.vacinaai.domain.model.PictogramaId
import com.example.vacinaai.domain.model.RespostaRag
import com.example.vacinaai.domain.model.TelaPaciente
import com.example.vacinaai.domain.rag.CitacaoValidator
import com.example.vacinaai.domain.rag.ExtrativaFallback
import com.example.vacinaai.domain.rag.PacienteAdapter
import com.example.vacinaai.domain.rag.RagPrompts
import com.example.vacinaai.domain.rag.RecusaManual
import com.example.vacinaai.domain.rag.SaidaModeloPaciente
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

enum class CodigoErroRag {
    SEM_CONEXAO,
    LIMITE,
    ENTRADA_INVALIDA,
    INTERNO,
}

class RagException(val codigo: CodigoErroRag, message: String, cause: Throwable? = null) : Exception(message, cause)

data class ResultadoPergunta(
    val resposta: RespostaRag,
    val trechos: List<Citacao>,
    val modoGeracao: String,
)

data class ResultadoTelaPaciente(
    val tela: TelaPaciente,
    val origem: String,
)

@Serializable
private data class CitacaoDto(
    val secao: String,
    val pagina: Int,
    val paginaFim: Int? = null,
)

@Serializable
private data class RespostaRagDto(
    val resposta: String,
    val citacoes: List<CitacaoDto> = emptyList(),
    val consta_no_manual: Boolean,
    val confianca: Confianca = Confianca.MEDIA,
)

/**
 * Orquestra o pipeline completo do VacinAI:
 * - Busca local BM25 + RRF sobre data/chunks.json
 * - Geração estruturada via Gemini REST API (quando GEMINI_API_KEY está configurada e VACINAI_MOCK != "1")
 * - Fallback automático extrativo/determinístico quando sem chave ou offline
 * - Validador estrito de citações e guarda anti-acréscimo de números
 */
class GeminiRagService(
    private val repository: ManualAssetRepository,
    private val apiKey: String = BuildConfig.GEMINI_API_KEY,
    private val model: String = BuildConfig.GEMINI_MODEL.ifBlank { "gemini-2.5-flash" },
    private val forceMock: Boolean = BuildConfig.VACINAI_MOCK == "1",
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    val modoMockAtivo: Boolean
        get() = forceMock || apiKey.isBlank()

    suspend fun responderPergunta(pergunta: String): ResultadoPergunta {
        val limpa = pergunta.trim()
        if (limpa.length < 3) {
            throw RagException(
                CodigoErroRag.ENTRADA_INVALIDA,
                "Não foi possível entender a pergunta. Reescreva com mais detalhes.",
            )
        }

        val motor = repository.obterMotorBuscaRag()
        val busca = withContext(Dispatchers.Default) { motor.buscar(limpa) }
        if (!busca.relevante) {
            return ResultadoPergunta(
                resposta = RecusaManual.respostaRecusa(),
                trechos = emptyList(),
                modoGeracao = "nenhuma",
            )
        }

        val chunks = busca.trechos.map { it.chunk }
        val (bruta, modo) = if (modoMockAtivo) {
            ExtrativaFallback.responder(limpa, busca.trechos) to "extrativa"
        } else {
            try {
                gerarRespostaGemini(
                    sistema = RagPrompts.PROMPT_SISTEMA_PROFISSIONAL,
                    usuario = RagPrompts.montarMensagemUsuario(limpa, chunks),
                ) to "gemini"
            } catch (_: RagException) {
                // Em caso de falha de rede ou erro remoto, mantemos fallback seguro e citável offline.
                ExtrativaFallback.responder(limpa, busca.trechos) to "extrativa"
            }
        }

        val validada = CitacaoValidator.validarResposta(bruta, chunks)
        return ResultadoPergunta(
            resposta = validada.resposta,
            trechos = validada.trechos,
            modoGeracao = modo,
        )
    }

    suspend fun gerarTelaPaciente(fonteReq: FontePaciente, nivel: NivelLinguagem): ResultadoTelaPaciente? {
        repository.listarFichas()
        val fonte = PacienteAdapter.montarFonte(fonteReq) { repository.obterFichaEmMemoria(it) } ?: return null

        if (modoMockAtivo) {
            return ResultadoTelaPaciente(
                tela = PacienteAdapter.telaDeterministica(fonte, nivel),
                origem = "deterministica",
            )
        }
        if (fonteReq is FontePaciente.Resposta && !fonteReq.resposta.constaNoManual) {
            return ResultadoTelaPaciente(
                tela = PacienteAdapter.telaDeterministica(fonte, nivel),
                origem = "deterministica",
            )
        }

        return try {
            val saida = gerarTelaPacienteGemini(
                sistema = PacienteAdapter.promptSistemaPaciente(nivel),
                usuario = "FONTE (título: ${fonte.titulo}):\n${fonte.texto}",
            )
            val saneada = PacienteAdapter.sanearSaidaModelo(saida, fonte, nivel)
            if (saneada != null) {
                ResultadoTelaPaciente(tela = saneada, origem = "gemini")
            } else {
                ResultadoTelaPaciente(
                    tela = PacienteAdapter.telaDeterministica(fonte, nivel),
                    origem = "deterministica",
                )
            }
        } catch (_: Exception) {
            ResultadoTelaPaciente(
                tela = PacienteAdapter.telaDeterministica(fonte, nivel),
                origem = "deterministica",
            )
        }
    }

    private suspend fun gerarRespostaGemini(sistema: String, usuario: String): RespostaRag {
        val schema = buildJsonObject {
            put("type", JsonPrimitive("OBJECT"))
            put(
                "properties",
                buildJsonObject {
                    put("resposta", buildJsonObject { put("type", JsonPrimitive("STRING")) })
                    put(
                        "citacoes",
                        buildJsonObject {
                            put("type", JsonPrimitive("ARRAY"))
                            put(
                                "items",
                                buildJsonObject {
                                    put("type", JsonPrimitive("OBJECT"))
                                    put(
                                        "properties",
                                        buildJsonObject {
                                            put("secao", buildJsonObject { put("type", JsonPrimitive("STRING")) })
                                            put("pagina", buildJsonObject { put("type", JsonPrimitive("INTEGER")) })
                                            put(
                                                "paginaFim",
                                                buildJsonObject {
                                                    put("type", JsonPrimitive("INTEGER"))
                                                    put("nullable", JsonPrimitive(true))
                                                },
                                            )
                                        },
                                    )
                                    put(
                                        "required",
                                        buildJsonArray {
                                            add(JsonPrimitive("secao"))
                                            add(JsonPrimitive("pagina"))
                                        },
                                    )
                                },
                            )
                        },
                    )
                    put("consta_no_manual", buildJsonObject { put("type", JsonPrimitive("BOOLEAN")) })
                    put(
                        "confianca",
                        buildJsonObject {
                            put("type", JsonPrimitive("STRING"))
                            put(
                                "enum",
                                buildJsonArray {
                                    add(JsonPrimitive("alta"))
                                    add(JsonPrimitive("media"))
                                    add(JsonPrimitive("baixa"))
                                },
                            )
                        },
                    )
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("resposta"))
                    add(JsonPrimitive("citacoes"))
                    add(JsonPrimitive("consta_no_manual"))
                    add(JsonPrimitive("confianca"))
                },
            )
        }

        val textoJson = chamarGeminiJson(sistema = sistema, usuario = usuario, schema = schema, temperature = 0.1)
        val dto = json.decodeFromString<RespostaRagDto>(textoJson)
        return RespostaRag(
            resposta = dto.resposta,
            citacoes = dto.citacoes.map { Citacao(secao = it.secao, pagina = it.pagina, paginaFim = it.paginaFim) },
            constaNoManual = dto.consta_no_manual,
            confianca = dto.confianca,
        )
    }

    private suspend fun gerarTelaPacienteGemini(sistema: String, usuario: String): SaidaModeloPaciente {
        val schema = buildJsonObject {
            put("type", JsonPrimitive("OBJECT"))
            put(
                "properties",
                buildJsonObject {
                    put("titulo", buildJsonObject { put("type", JsonPrimitive("STRING")) })
                    put(
                        "blocos",
                        buildJsonObject {
                            put("type", JsonPrimitive("ARRAY"))
                            put(
                                "items",
                                buildJsonObject {
                                    put("type", JsonPrimitive("OBJECT"))
                                    put(
                                        "properties",
                                        buildJsonObject {
                                            put(
                                                "pictograma",
                                                buildJsonObject {
                                                    put("type", JsonPrimitive("STRING"))
                                                    put("nullable", JsonPrimitive(true))
                                                    put(
                                                        "enum",
                                                        buildJsonArray {
                                                            PictogramaId.entries.forEach { add(JsonPrimitive(it.id)) }
                                                        },
                                                    )
                                                },
                                            )
                                            put("texto", buildJsonObject { put("type", JsonPrimitive("STRING")) })
                                        },
                                    )
                                    put("required", buildJsonArray { add(JsonPrimitive("texto")) })
                                },
                            )
                        },
                    )
                },
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("titulo"))
                    add(JsonPrimitive("blocos"))
                },
            )
        }

        val textoJson = chamarGeminiJson(sistema = sistema, usuario = usuario, schema = schema, temperature = 0.2)
        return json.decodeFromString<SaidaModeloPaciente>(textoJson)
    }

    private suspend fun chamarGeminiJson(
        sistema: String,
        usuario: String,
        schema: JsonObject,
        temperature: Double,
    ): String = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put(
                "systemInstruction",
                buildJsonObject {
                    put("parts", buildJsonArray { add(buildJsonObject { put("text", JsonPrimitive(sistema)) }) })
                },
            )
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put("parts", buildJsonArray { add(buildJsonObject { put("text", JsonPrimitive(usuario)) }) })
                        },
                    )
                },
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("temperature", JsonPrimitive(temperature))
                    put("responseMimeType", JsonPrimitive("application/json"))
                    put("responseSchema", schema)
                },
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        try {
            client.newCall(req).execute().use { resp ->
                if (resp.code == 429) {
                    throw RagException(CodigoErroRag.LIMITE, "Muitas perguntas em pouco tempo.")
                }
                if (!resp.isSuccessful) {
                    throw RagException(CodigoErroRag.INTERNO, "Erro HTTP ${resp.code} ao consultar Gemini.")
                }
                val body = resp.body.string()
                val root = json.parseToJsonElement(body).jsonObject
                val text = root["candidates"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("content")
                    ?.jsonObject
                    ?.get("parts")
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("text")
                    ?.jsonPrimitive
                    ?.content
                    ?: throw RagException(CodigoErroRag.INTERNO, "Resposta vazia do modelo.")
                text
            }
        } catch (e: RagException) {
            throw e
        } catch (e: UnknownHostException) {
            throw RagException(CodigoErroRag.SEM_CONEXAO, "Sem conexão.", e)
        } catch (e: SocketTimeoutException) {
            throw RagException(CodigoErroRag.SEM_CONEXAO, "Tempo esgotado.", e)
        } catch (e: IOException) {
            throw RagException(CodigoErroRag.SEM_CONEXAO, "Erro de rede.", e)
        } catch (e: Exception) {
            throw RagException(CodigoErroRag.INTERNO, "Erro interno ao processar resposta.", e)
        }
    }
}
