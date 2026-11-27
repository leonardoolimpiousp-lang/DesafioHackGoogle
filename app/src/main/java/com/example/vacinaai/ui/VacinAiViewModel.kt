package com.example.vacinaai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.vacinaai.data.CodigoErroRag
import com.example.vacinaai.data.GeminiRagService
import com.example.vacinaai.data.ManualAssetRepository
import com.example.vacinaai.data.RagException
import com.example.vacinaai.domain.model.Citacao
import com.example.vacinaai.domain.model.FeedbackRegistro
import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.domain.model.FontePaciente
import com.example.vacinaai.domain.model.NivelLinguagem
import com.example.vacinaai.domain.model.RespostaRag
import com.example.vacinaai.domain.model.TelaPaciente
import com.example.vacinaai.domain.profissional.RespostaFormatters
import com.example.vacinaai.domain.search.VacinaSearchEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PerguntaUiState {
    data object Vazio : PerguntaUiState
    data class Carregando(val pergunta: String, val status: String = "Consultando o manual…") : PerguntaUiState
    data class Sucesso(
        val pergunta: String,
        val resposta: RespostaRag,
        val citacoes: List<Citacao>,
        val modoGeracao: String,
    ) : PerguntaUiState

    data class Erro(
        val pergunta: String,
        val codigo: CodigoErroRag,
        val mensagem: String,
    ) : PerguntaUiState
}

sealed interface PacienteUiState {
    data object SemFonte : PacienteUiState
    data class Carregando(val nivel: NivelLinguagem, val telaAnterior: TelaPaciente? = null) : PacienteUiState
    data class Sucesso(val nivel: NivelLinguagem, val tela: TelaPaciente, val origem: String) : PacienteUiState
    data class Erro(val nivel: NivelLinguagem, val mensagem: String, val telaAnterior: TelaPaciente? = null) : PacienteUiState
}

class VacinAiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ManualAssetRepository(application.applicationContext)
    private val ragService = GeminiRagService(repository)

    private val _fichas = MutableStateFlow<List<FichaVacina>>(emptyList())
    val fichas: StateFlow<List<FichaVacina>> = _fichas.asStateFlow()

    private val _carregandoFichas = MutableStateFlow(true)
    val carregandoFichas: StateFlow<Boolean> = _carregandoFichas.asStateFlow()

    private val _perguntaState = MutableStateFlow<PerguntaUiState>(PerguntaUiState.Vazio)
    val perguntaState: StateFlow<PerguntaUiState> = _perguntaState.asStateFlow()

    private val _fontePaciente = MutableStateFlow<FontePaciente?>(null)
    val fontePaciente: StateFlow<FontePaciente?> = _fontePaciente.asStateFlow()

    private val _pacienteState = MutableStateFlow<PacienteUiState>(PacienteUiState.SemFonte)
    val pacienteState: StateFlow<PacienteUiState> = _pacienteState.asStateFlow()

    private var perguntaJob: Job? = null
    private var pacienteJob: Job? = null

    val modoOfflineAtivo: Boolean
        get() = ragService.modoMockAtivo

    init {
        viewModelScope.launch {
            _carregandoFichas.value = true
            _fichas.value = repository.listarFichas()
            _carregandoFichas.value = false
        }
    }

    fun obterFicha(slug: String): FichaVacina? =
        _fichas.value.find { it.slug == slug }

    /**
     * Quando a pergunta vem de uma ficha e não cita a vacina, acrescenta o nome dela
     * para dar contexto à busca no manual (mesma regra de app/perguntar/page.tsx).
     */
    fun montarPerguntaContextual(textoBruto: String, vacinaSlug: String?): String {
        val texto = textoBruto.trim().take(500)
        if (texto.isEmpty() || vacinaSlug.isNullOrBlank()) return texto
        val ficha = obterFicha(vacinaSlug) ?: return texto
        val alvo = " ${VacinaSearchEngine.normalizar(texto)} "
        val candidatos = buildList {
            add(ficha.nome)
            ficha.sigla?.let { add(it) }
            addAll(ficha.apelidos)
        }
        val citaVacina = candidatos.any { alvo.contains(" ${VacinaSearchEngine.normalizar(it)} ") }
        val nome = ficha.nome.replaceFirst(Regex("^Vacina "), "vacina ")
        return if (citaVacina) texto else "Sobre a $nome: $texto"
    }

    fun consultarManual(pergunta: String) {
        val limpa = pergunta.trim()
        if (limpa.isEmpty()) {
            _perguntaState.value = PerguntaUiState.Vazio
            return
        }
        perguntaJob?.cancel()
        perguntaJob = viewModelScope.launch {
            _perguntaState.value = PerguntaUiState.Carregando(limpa)
            try {
                val res = ragService.responderPergunta(limpa)
                val citacoes = RespostaFormatters.citacoesUnicas(
                    RespostaFormatters.anexarTrechos(res.resposta.citacoes, res.trechos),
                )
                _perguntaState.value = PerguntaUiState.Sucesso(
                    pergunta = limpa,
                    resposta = res.resposta,
                    citacoes = citacoes,
                    modoGeracao = res.modoGeracao,
                )
            } catch (e: RagException) {
                val msg = when (e.codigo) {
                    CodigoErroRag.SEM_CONEXAO ->
                        "Sem conexão. As fichas continuam disponíveis; perguntas livres precisam de internet."
                    CodigoErroRag.LIMITE ->
                        "Muitas perguntas em pouco tempo. Espere um minuto e tente de novo."
                    CodigoErroRag.ENTRADA_INVALIDA ->
                        "Não foi possível entender a pergunta. Reescreva com mais detalhes."
                    CodigoErroRag.INTERNO ->
                        "Não foi possível consultar o manual agora. Tente de novo em instantes."
                }
                _perguntaState.value = PerguntaUiState.Erro(limpa, e.codigo, msg)
            } catch (_: Exception) {
                _perguntaState.value = PerguntaUiState.Erro(
                    limpa,
                    CodigoErroRag.INTERNO,
                    "Não foi possível consultar o manual agora. Tente de novo em instantes.",
                )
            }
        }
    }

    fun limparPergunta() {
        perguntaJob?.cancel()
        _perguntaState.value = PerguntaUiState.Vazio
    }

    fun abrirModoPaciente(fonte: FontePaciente, nivel: NivelLinguagem = NivelLinguagem.SIMPLES) {
        _fontePaciente.value = fonte
        carregarTelaPaciente(fonte, nivel, manterTelaAnterior = false)
    }

    fun alterarNivelPaciente(nivel: NivelLinguagem) {
        val fonte = _fontePaciente.value ?: return
        carregarTelaPaciente(fonte, nivel, manterTelaAnterior = true)
    }

    fun tentarNovamentePaciente() {
        val fonte = _fontePaciente.value ?: return
        val nivel = when (val s = _pacienteState.value) {
            is PacienteUiState.Carregando -> s.nivel
            is PacienteUiState.Sucesso -> s.nivel
            is PacienteUiState.Erro -> s.nivel
            PacienteUiState.SemFonte -> NivelLinguagem.SIMPLES
        }
        carregarTelaPaciente(fonte, nivel, manterTelaAnterior = true)
    }

    private fun carregarTelaPaciente(
        fonte: FontePaciente,
        nivel: NivelLinguagem,
        manterTelaAnterior: Boolean,
    ) {
        pacienteJob?.cancel()
        val telaAtual = if (manterTelaAnterior) {
            when (val s = _pacienteState.value) {
                is PacienteUiState.Sucesso -> s.tela
                is PacienteUiState.Carregando -> s.telaAnterior
                is PacienteUiState.Erro -> s.telaAnterior
                PacienteUiState.SemFonte -> null
            }
        } else {
            null
        }
        pacienteJob = viewModelScope.launch {
            _pacienteState.value = PacienteUiState.Carregando(nivel = nivel, telaAnterior = telaAtual)
            val res = ragService.gerarTelaPaciente(fonte, nivel)
            _pacienteState.value = if (res != null) {
                PacienteUiState.Sucesso(nivel = nivel, tela = res.tela, origem = res.origem)
            } else {
                PacienteUiState.Erro(
                    nivel = nivel,
                    mensagem = "Não foi possível preparar a explicação para esta vacina.",
                    telaAnterior = telaAtual,
                )
            }
        }
    }

    fun registrarFeedback(pergunta: String, util: Boolean, motivo: String?) {
        viewModelScope.launch {
            val hash = RespostaFormatters.hashPergunta(pergunta)
            repository.registrarFeedback(
                FeedbackRegistro(util = util, motivo = motivo, perguntaHash = hash),
            )
        }
    }
}
