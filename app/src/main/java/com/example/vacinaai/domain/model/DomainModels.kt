package com.example.vacinaai.domain.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object DocumentoManual {
    const val ID = "manual-normas-vacinacao"
    const val VERSAO = "2024-2ed-rev"
    const val TITULO = "Manual de Normas e Procedimentos para Vacinação"
}

@Serializable
data class Citacao(
    val secao: String,
    val pagina: Int,
    val paginaFim: Int? = null,
    val trecho: String? = null,
    val chunkId: String? = null,
)

@Serializable
enum class CampoFicha(val chave: String, val rotulo: String) {
    @SerialName("indicacao")
    INDICACAO("indicacao", "Indicação"),

    @SerialName("idadeMinima")
    IDADE_MINIMA("idadeMinima", "Idade mínima"),

    @SerialName("esquema")
    ESQUEMA("esquema", "Esquema, dose e volume"),

    @SerialName("contraindicacoes")
    CONTRAINDICACOES("contraindicacoes", "Contraindicações"),

    @SerialName("precaucoes")
    PRECAUCOES("precaucoes", "Precauções"),

    @SerialName("via")
    VIA("via", "Via de administração"),

    @SerialName("conservacao")
    CONSERVACAO("conservacao", "Conservação"),

    @SerialName("preparo")
    PREPARO("preparo", "Preparo"),

    @SerialName("simultaneidade")
    SIMULTANEIDADE("simultaneidade", "Simultaneidade"),

    @SerialName("aposAdministracao")
    APOS_ADMINISTRACAO("aposAdministracao", "Após a administração"),

    @SerialName("apresentacao")
    APRESENTACAO("apresentacao", "Apresentação"),

    @SerialName("composicao")
    COMPOSICAO("composicao", "Composição"),
}

@Serializable(with = CampoValorSerializer::class)
sealed interface CampoValor {
    data class Consta(val texto: String, val citacao: Citacao) : CampoValor
    data object NaoConsta : CampoValor
}

object CampoValorSerializer : KSerializer<CampoValor> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("CampoValor")

    override fun deserialize(decoder: Decoder): CampoValor {
        val input = decoder as JsonDecoder
        val obj = input.decodeJsonElement().jsonObject
        val consta = obj["consta"]?.jsonPrimitive?.boolean ?: false
        return if (consta) {
            val texto = obj["texto"]?.jsonPrimitive?.content.orEmpty()
            val citacaoElem = obj["citacao"] ?: error("Campo com consta=true sem citacao")
            val citacao = input.json.decodeFromJsonElement<Citacao>(citacaoElem)
            CampoValor.Consta(texto = texto, citacao = citacao)
        } else {
            CampoValor.NaoConsta
        }
    }

    override fun serialize(encoder: Encoder, value: CampoValor) {
        val output = encoder as JsonEncoder
        val obj: JsonObject = when (value) {
            is CampoValor.Consta -> buildJsonObject {
                put("consta", JsonPrimitive(true))
                put("texto", JsonPrimitive(value.texto))
                put("citacao", output.json.encodeToJsonElement(value.citacao))
            }
            CampoValor.NaoConsta -> buildJsonObject {
                put("consta", JsonPrimitive(false))
            }
        }
        output.encodeJsonElement(obj)
    }
}

@Serializable
enum class Publico(val rotulo: String) {
    @SerialName("crianca")
    CRIANCA("Criança"),

    @SerialName("adolescente")
    ADOLESCENTE("Adolescente"),

    @SerialName("adulto")
    ADULTO("Adulto"),

    @SerialName("gestante")
    GESTANTE("Gestante"),

    @SerialName("idoso")
    IDOSO("Idoso"),
}

@Serializable
data class FichaVacina(
    val slug: String,
    val nome: String,
    val sigla: String? = null,
    val apelidos: List<String> = emptyList(),
    val publicos: List<Publico> = emptyList(),
    val secao: String,
    val paginaIni: Int,
    val paginaFim: Int,
    val campos: Map<CampoFicha, CampoValor> = emptyMap(),
    val documentoId: String = DocumentoManual.ID,
    val versao: String = DocumentoManual.VERSAO,
)

@Serializable
data class ChunkManual(
    val id: String,
    @SerialName("documento_id") val documentoId: String,
    val versao: String,
    @SerialName("secao_id") val secaoId: String,
    @SerialName("secao_titulo") val secaoTitulo: String,
    @SerialName("pagina_ini") val paginaIni: Int,
    @SerialName("pagina_fim") val paginaFim: Int,
    @SerialName("vacina_slug") val vacinaSlug: String? = null,
    val campo: CampoFicha? = null,
    val texto: String,
)

@Serializable
enum class Confianca {
    @SerialName("alta")
    ALTA,

    @SerialName("media")
    MEDIA,

    @SerialName("baixa")
    BAIXA,
}

@Serializable
data class RespostaRag(
    val resposta: String,
    val citacoes: List<Citacao>,
    @SerialName("consta_no_manual") val constaNoManual: Boolean,
    val confianca: Confianca,
)

@Serializable
enum class NivelLinguagem(val chave: String, val rotulo: String) {
    @SerialName("bem-simples")
    BEM_SIMPLES("bem-simples", "Bem simples"),

    @SerialName("simples")
    SIMPLES("simples", "Simples"),

    @SerialName("completo")
    COMPLETO("completo", "Completo"),
}

@Serializable
enum class PictogramaId(val id: String, val textoAlternativo: String, val descricaoPrompt: String) {
    @SerialName("local-braco")
    LOCAL_BRACO("local-braco", "Vacina no braço", "aplicação no braço"),

    @SerialName("local-coxa")
    LOCAL_COXA("local-coxa", "Vacina na coxa", "aplicação na coxa"),

    @SerialName("gota-oral")
    GOTA_ORAL("gota-oral", "Vacina em gotas, pela boca", "vacina em gotas pela boca"),

    @SerialName("febre")
    FEBRE("febre", "Febre", "febre"),

    @SerialName("dor-local")
    DOR_LOCAL("dor-local", "Dor no local da vacina", "dor no local da aplicação"),

    @SerialName("inchaco")
    INCHACO("inchaco", "Vermelhidão ou inchaço no local", "inchaço ou vermelhidão no local"),

    @SerialName("alarme")
    ALARME("alarme", "Sinal de alarme", "sinal de alarme, procurar atendimento"),

    @SerialName("falta-ar")
    FALTA_AR("falta-ar", "Falta de ar", "falta de ar"),

    @SerialName("desmaio")
    DESMAIO("desmaio", "Tontura ou desmaio", "desmaio ou tontura"),

    @SerialName("retorno")
    RETORNO("retorno", "Volte à unidade de saúde", "voltar à unidade de saúde"),

    @SerialName("calendario")
    CALENDARIO("calendario", "Data da próxima dose", "data, próxima dose ou intervalo"),

    @SerialName("gestante")
    GESTANTE("gestante", "Gestante", "gestante ou gravidez"),

    @SerialName("alergia")
    ALERGIA("alergia", "Alergia", "alergia"),

    @SerialName("aguardar")
    AGUARDAR("aguardar", "Espere 15 minutos na unidade", "aguardar alguns minutos na unidade");

    companion object {
        private val porId = entries.associateBy { it.id }
        fun fromIdOrNull(id: String?): PictogramaId? = id?.let { porId[it] }
    }
}

@Serializable
data class BlocoPaciente(
    val pictograma: PictogramaId? = null,
    val texto: String,
)

@Serializable
data class TelaPaciente(
    val nivel: NivelLinguagem,
    val titulo: String,
    val blocos: List<BlocoPaciente>,
    val paginasFonte: List<Int>,
)

sealed interface FontePaciente {
    data class Ficha(val slug: String) : FontePaciente
    data class Resposta(val pergunta: String, val resposta: RespostaRag) : FontePaciente
}

data class ProximaDose(
    val rotulo: String,
    val data: String? = null,
)

data class CartaoPosVacina(
    val vacinaSlug: String,
    val normal: List<BlocoPaciente>?,
    val alarme: List<BlocoPaciente>,
    val proximaDose: ProximaDose?,
    val paginasFonte: List<Int>,
)

enum class EstadoDose {
    APLICADA,
    PENDENTE,
    ATRASADA,
    NAO_INDICADA,
}

data class FeedbackRegistro(
    val util: Boolean,
    val motivo: String? = null,
    val perguntaHash: String,
    val timestampMs: Long = System.currentTimeMillis(),
)
