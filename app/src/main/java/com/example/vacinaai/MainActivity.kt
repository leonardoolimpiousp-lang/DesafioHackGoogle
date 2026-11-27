package com.example.vacinaai

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.vacinaai.domain.model.FontePaciente
import com.example.vacinaai.ui.VacinAiViewModel
import com.example.vacinaai.ui.screens.AskManualScreen
import com.example.vacinaai.ui.screens.HomeSearchScreen
import com.example.vacinaai.ui.screens.PatientModeScreen
import com.example.vacinaai.ui.screens.PostVaccineCardScreen
import com.example.vacinaai.ui.screens.VaccineSheetScreen
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VacinAiTheme {
                VacinAiApp()
            }
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val VACINA = "vacina/{slug}"
    const val PERGUNTAR = "perguntar"
    const val PACIENTE = "paciente"
    const val CARTAO = "cartao/{slug}"

    fun vacina(slug: String) = "vacina/${Uri.encode(slug)}"
    fun cartao(slug: String) = "cartao/${Uri.encode(slug)}"
}

@Composable
fun VacinAiApp(viewModel: VacinAiViewModel = viewModel()) {
    val navController = rememberNavController()
    val colors = LocalVacinAiColors.current
    val fichas by viewModel.fichas.collectAsStateWithLifecycle()
    val carregandoFichas by viewModel.carregandoFichas.collectAsStateWithLifecycle()
    val perguntaState by viewModel.perguntaState.collectAsStateWithLifecycle()
    val fontePaciente by viewModel.fontePaciente.collectAsStateWithLifecycle()
    val pacienteState by viewModel.pacienteState.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.bg,
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(Routes.HOME) {
                HomeSearchScreen(
                    fichas = fichas,
                    carregando = carregandoFichas,
                    modoOffline = viewModel.modoOfflineAtivo,
                    onAbrirVacina = { slug -> navController.navigate(Routes.vacina(slug)) },
                    onPerguntar = { pergunta ->
                        viewModel.consultarManual(pergunta)
                        navController.navigate(Routes.PERGUNTAR)
                    },
                )
            }

            composable(
                route = Routes.VACINA,
                arguments = listOf(navArgument("slug") { type = NavType.StringType }),
            ) { backStackEntry ->
                val slug = backStackEntry.arguments?.getString("slug").orEmpty()
                val ficha = fichas.find { it.slug == slug }
                VaccineSheetScreen(
                    ficha = ficha,
                    onVoltar = { navController.popBackStack() },
                    onPerguntarSobreVacina = { texto, vacinaSlug ->
                        val contextual = viewModel.montarPerguntaContextual(texto, vacinaSlug)
                        viewModel.consultarManual(contextual)
                        navController.navigate(Routes.PERGUNTAR)
                    },
                    onMostrarAoPaciente = { vacinaSlug ->
                        viewModel.abrirModoPaciente(FontePaciente.Ficha(vacinaSlug))
                        navController.navigate(Routes.PACIENTE)
                    },
                    onAbrirCartaoPosVacina = { vacinaSlug ->
                        navController.navigate(Routes.cartao(vacinaSlug))
                    },
                )
            }

            composable(Routes.PERGUNTAR) {
                AskManualScreen(
                    state = perguntaState,
                    modoOffline = viewModel.modoOfflineAtivo,
                    onVoltar = { navController.popBackStack() },
                    onEnviarPergunta = { viewModel.consultarManual(it) },
                    onMostrarAoPaciente = { fonteResposta ->
                        viewModel.abrirModoPaciente(fonteResposta)
                        navController.navigate(Routes.PACIENTE)
                    },
                    onEnviarFeedback = { pergunta, util, motivo ->
                        viewModel.registrarFeedback(pergunta, util, motivo)
                    },
                )
            }

            composable(Routes.PACIENTE) {
                PatientModeScreen(
                    fonte = fontePaciente,
                    state = pacienteState,
                    onVoltarProfissional = { navController.popBackStack() },
                    onMudarNivel = { viewModel.alterarNivelPaciente(it) },
                    onTentarNovamente = { viewModel.tentarNovamentePaciente() },
                    onAbrirCartaoPosVacina = { slug -> navController.navigate(Routes.cartao(slug)) },
                )
            }

            composable(
                route = Routes.CARTAO,
                arguments = listOf(navArgument("slug") { type = NavType.StringType }),
            ) { backStackEntry ->
                val slug = backStackEntry.arguments?.getString("slug").orEmpty()
                val ficha = fichas.find { it.slug == slug }
                PostVaccineCardScreen(
                    ficha = ficha,
                    onVoltar = { navController.popBackStack() },
                )
            }
        }
    }
}
