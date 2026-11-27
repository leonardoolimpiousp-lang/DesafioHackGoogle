package com.example.vacinaai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.FontePaciente
import com.example.vacinaai.domain.model.NivelLinguagem
import com.example.vacinaai.domain.paciente.FormatacaoPaciente
import com.example.vacinaai.ui.PacienteUiState
import com.example.vacinaai.ui.components.IconeUi
import com.example.vacinaai.ui.components.LanguageLevelSelector
import com.example.vacinaai.ui.components.ListaBlocosPaciente
import com.example.vacinaai.ui.components.VacinAiIcon
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType
import com.example.vacinaai.ui.tts.EstadoVoz
import com.example.vacinaai.ui.tts.rememberLeituraEmVozController

/**
 * Folha "Mostrar ao paciente" (design system §3.7, P0-4).
 * Contraste AAA, tipografia confortável e acolhedora, seletor segmentado de nível, leitura em voz alta (pt-BR).
 */
@Composable
fun PatientModeScreen(
    fonte: FontePaciente?,
    state: PacienteUiState,
    onVoltarProfissional: () -> Unit,
    onMudarNivel: (NivelLinguagem) -> Unit,
    onTentarNovamente: () -> Unit,
    onAbrirCartaoPosVacina: (slug: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    val tts = rememberLeituraEmVozController()

    val tela = when (state) {
        is PacienteUiState.Sucesso -> state.tela
        is PacienteUiState.Carregando -> state.telaAnterior
        is PacienteUiState.Erro -> state.telaAnterior
        PacienteUiState.SemFonte -> null
    }

    val nivelAtual = when (state) {
        is PacienteUiState.Sucesso -> state.nivel
        is PacienteUiState.Carregando -> state.nivel
        is PacienteUiState.Erro -> state.nivel
        PacienteUiState.SemFonte -> NivelLinguagem.SIMPLES
    }

    val ocupado = state is PacienteUiState.Carregando

    // Se o texto ou nível mudou, para a leitura antiga
    LaunchedEffect(tela) {
        tts.parar()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.patientBg),
    ) {
        // Barra superior fixa do Modo Paciente
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.patientSurface)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(VacinAiRadii.Pill))
                        .background(colors.surfaceSubtle)
                        .clickable {
                            tts.parar()
                            onVoltarProfissional()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    VacinAiIcon(IconeUi.VOLTAR, tint = colors.patientInk, tamanho = 18.dp)
                    Text("Profissional", style = VacinAiType.ProLabel, color = colors.patientInk)
                }

                if (tts.disponivel.value) {
                    val estadoVoz = tts.estado.value
                    val rotuloVoz = when (estadoVoz) {
                        EstadoVoz.FALANDO -> "Pausar"
                        EstadoVoz.PAUSADO -> "Continuar"
                        EstadoVoz.PARADO -> "Ouvir"
                    }
                    Button(
                        onClick = {
                            when (estadoVoz) {
                                EstadoVoz.FALANDO -> tts.pausar()
                                EstadoVoz.PAUSADO -> tts.retomar()
                                EstadoVoz.PARADO -> {
                                    if (tela != null) {
                                        tts.ler(listOf(tela.titulo) + tela.blocos.map { it.texto })
                                    }
                                }
                            }
                        },
                        enabled = !ocupado && tela != null,
                        shape = RoundedCornerShape(VacinAiRadii.Pill),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.blue,
                            contentColor = colors.onBlue,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        VacinAiIcon(
                            icone = if (estadoVoz == EstadoVoz.FALANDO) IconeUi.PAUSAR else IconeUi.OUVIR,
                            tint = colors.onBlue,
                            tamanho = 18.dp,
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(rotuloVoz, style = VacinAiType.ProLabel)
                    }
                }
            }
            HorizontalDivider(color = colors.line)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (fonte == null || state is PacienteUiState.SemFonte) {
                item {
                    Text(
                        text = "Nada para mostrar ao paciente",
                        style = VacinAiType.PatientXl,
                        color = colors.patientInk,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                item {
                    Text(
                        text = "Esta tela abre a partir de uma ficha de vacina ou de uma resposta. Volte para o profissional e toque em “Mostrar ao paciente”.",
                        style = VacinAiType.PatientBase,
                        color = colors.patientInk,
                    )
                }
                return@LazyColumn
            }

            // Seletor segmentado de nível
            item {
                LanguageLevelSelector(
                    valor = nivelAtual,
                    onChange = onMudarNivel,
                )
            }

            if (ocupado) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VacinAiRadii.Control))
                            .background(colors.blueTint)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = colors.blue,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = "Preparando a explicação…",
                            style = VacinAiType.PatientSm,
                            color = colors.patientInk,
                        )
                    }
                }
            }

            if (state is PacienteUiState.Erro) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                            .background(colors.redTint)
                            .border(1.dp, colors.red.copy(alpha = 0.35f), RoundedCornerShape(VacinAiRadii.Sheet))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${state.mensagem} Tente de novo ou volte para o profissional.",
                            style = VacinAiType.PatientSm,
                            color = colors.patientInk,
                        )
                        OutlinedButton(
                            onClick = onTentarNovamente,
                            shape = RoundedCornerShape(VacinAiRadii.Control),
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        ) {
                            Text("Tentar de novo", style = VacinAiType.ProLabel, color = colors.patientInk)
                        }
                    }
                }
            }

            if (tela != null) {
                item {
                    Text(
                        text = tela.titulo,
                        style = VacinAiType.PatientXl,
                        color = colors.patientInk,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                item {
                    ListaBlocosPaciente(
                        blocos = tela.blocos,
                        emCartao = true,
                    )
                }
            }

            // Acesso ao cartão pós-vacina quando veio de uma ficha
            if (fonte is FontePaciente.Ficha) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                            .background(colors.blueTint)
                            .border(1.dp, colors.blue.copy(alpha = 0.25f), RoundedCornerShape(VacinAiRadii.Sheet))
                            .clickable {
                                tts.parar()
                                onAbrirCartaoPosVacina(fonte.slug)
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.blue),
                            contentAlignment = Alignment.Center,
                        ) {
                            VacinAiIcon(IconeUi.CALENDARIO, tint = colors.onBlue, tamanho = 20.dp)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Cartão pós-vacina",
                                style = VacinAiType.ProLg.copy(fontWeight = FontWeight.Bold),
                                color = colors.patientInk,
                            )
                            Text(
                                text = "O que é normal, sinais de alarme e próxima dose",
                                style = VacinAiType.ProSm,
                                color = colors.inkSoft,
                            )
                        }
                        VacinAiIcon(IconeUi.AVANCAR, tint = colors.blue, tamanho = 18.dp)
                    }
                }
            }

            // Rodapé discreto (design system §3.7)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 6.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = colors.line)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (tela != null && tela.paginasFonte.isNotEmpty()) {
                            Text(
                                text = "Fonte: Manual do Ministério da Saúde, p. ${FormatacaoPaciente.formatarPaginas(tela.paginasFonte)}",
                                style = VacinAiType.ProCaption,
                                color = colors.inkSoft,
                            )
                        }
                        Text(
                            text = "VacinAI — projeto de hackathon",
                            style = VacinAiType.ProCaption,
                            color = colors.inkSoft,
                        )
                    }
                }
            }
        }
    }
}
