package com.example.vacinaai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vacinaai.data.CodigoErroRag
import com.example.vacinaai.domain.model.Confianca
import com.example.vacinaai.domain.model.FontePaciente
import com.example.vacinaai.domain.profissional.RespostaFormatters
import com.example.vacinaai.ui.PerguntaUiState
import com.example.vacinaai.ui.components.CitationChip
import com.example.vacinaai.ui.components.FeedbackSection
import com.example.vacinaai.ui.components.IconeUi
import com.example.vacinaai.ui.components.NotInManualCard
import com.example.vacinaai.ui.components.VacinAiIcon
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskManualScreen(
    state: PerguntaUiState,
    modoOffline: Boolean,
    onVoltar: () -> Unit,
    onEnviarPergunta: (String) -> Unit,
    onMostrarAoPaciente: (FontePaciente.Resposta) -> Unit,
    onEnviarFeedback: (pergunta: String, util: Boolean, motivo: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    var novaPergunta by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        // Barra superior fixa
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(onClick = onVoltar) {
                        VacinAiIcon(IconeUi.VOLTAR, tint = colors.ink, tamanho = 20.dp)
                    }
                    Text(
                        text = "Pergunta ao manual",
                        style = VacinAiType.ProLg,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VacinAiRadii.Pill))
                        .background(if (modoOffline) colors.surfaceSubtle else colors.greenTint)
                        .border(
                            1.dp,
                            if (modoOffline) colors.line else colors.green.copy(alpha = 0.25f),
                            RoundedCornerShape(VacinAiRadii.Pill),
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (modoOffline) colors.inkSoft else colors.green),
                    )
                    Text(
                        text = if (modoOffline) "Local" else "Gemini AI",
                        style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (modoOffline) colors.inkSoft else colors.green,
                    )
                }
            }
            HorizontalDivider(color = colors.line)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (modoOffline) {
                item {
                    Text(
                        text = "Modo local ativo (busca BM25 + trechos diretos do manual). Configure GEMINI_API_KEY em local.properties para síntese com Gemini.",
                        style = VacinAiType.ProCaption,
                        color = colors.inkSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VacinAiRadii.Control))
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }

            when (state) {
                PerguntaUiState.Vazio -> {
                    item {
                        Text(
                            text = "Escreva a dúvida como perguntaria a uma colega. A resposta vem só do manual, com seção e página. Se o manual não trouxer a informação, o VacinAI avisa em vez de inventar.",
                            style = VacinAiType.ProBase,
                            color = colors.inkSoft,
                        )
                    }
                }

                is PerguntaUiState.Carregando -> {
                    item { CartaoPerguntaAtual(state.pergunta) }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                                .background(colors.surface)
                                .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                                .padding(18.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.blue,
                                strokeWidth = 2.2.dp,
                            )
                            Text(
                                text = state.status,
                                style = VacinAiType.ProBase.copy(fontWeight = FontWeight.Medium),
                                color = colors.ink,
                            )
                        }
                    }
                }

                is PerguntaUiState.Erro -> {
                    item { CartaoPerguntaAtual(state.pergunta) }
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                                .background(colors.surface)
                                .border(1.dp, colors.red.copy(alpha = 0.35f), RoundedCornerShape(VacinAiRadii.Sheet))
                                .padding(15.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.redTint),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    VacinAiIcon(
                                        icone = if (state.codigo == CodigoErroRag.SEM_CONEXAO) IconeUi.SEM_CONEXAO else IconeUi.ALERTA,
                                        tint = colors.red,
                                        tamanho = 18.dp,
                                    )
                                }
                                Text(
                                    text = state.mensagem,
                                    style = VacinAiType.ProBase,
                                    color = colors.ink,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedButton(
                                onClick = { onEnviarPergunta(state.pergunta) },
                                shape = RoundedCornerShape(VacinAiRadii.Control),
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                            ) {
                                Text("Tentar de novo", style = VacinAiType.ProLabel, color = colors.ink)
                            }
                        }
                    }
                }

                is PerguntaUiState.Sucesso -> {
                    item { CartaoPerguntaAtual(state.pergunta) }
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (state.resposta.constaNoManual) {
                                val (primeira, resto) = RespostaFormatters.separarPrimeiraFrase(state.resposta.resposta)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                                        .background(colors.surface)
                                        .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "RESPOSTA DO MANUAL",
                                        style = VacinAiType.ProXsMono,
                                        color = colors.blue,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(
                                        text = primeira,
                                        style = VacinAiType.ProBase.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink,
                                    )
                                    if (resto.isNotEmpty()) {
                                        Text(
                                            text = resto,
                                            style = VacinAiType.ProBase,
                                            color = colors.ink,
                                        )
                                    }
                                    if (state.resposta.confianca == Confianca.BAIXA) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(VacinAiRadii.Control))
                                                .background(colors.amberTint)
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            VacinAiIcon(IconeUi.ALERTA, tint = colors.amber, tamanho = 16.dp)
                                            Text(
                                                text = "Confiança baixa: confira o trecho original antes de usar.",
                                                style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.ink,
                                            )
                                        }
                                    }
                                    if (state.citacoes.isNotEmpty()) {
                                        HorizontalDivider(color = colors.line)
                                        Text(
                                            text = if (state.citacoes.size == 1) "Fonte no manual" else "Fontes no manual",
                                            style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.inkSoft,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            state.citacoes.forEach { cit ->
                                                CitationChip(citacao = cit)
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        onMostrarAoPaciente(
                                            FontePaciente.Resposta(
                                                pergunta = state.pergunta,
                                                resposta = state.resposta,
                                            ),
                                        )
                                    },
                                    shape = RoundedCornerShape(VacinAiRadii.Control),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.blue,
                                        contentColor = colors.onBlue,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp),
                                ) {
                                    VacinAiIcon(IconeUi.TELA_PACIENTE, tint = colors.onBlue, tamanho = 18.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Mostrar ao paciente", style = VacinAiType.ProLabel)
                                }
                            } else {
                                NotInManualCard()
                            }

                            FeedbackSection(
                                onEnviar = { util, motivo -> onEnviarFeedback(state.pergunta, util, motivo) },
                            )
                        }
                    }
                }
            }

            // Campo para nova pergunta
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (state is PerguntaUiState.Vazio) "Sua pergunta" else "Fazer outra pergunta",
                        style = VacinAiType.ProLabel,
                        color = colors.ink,
                    )
                    OutlinedTextField(
                        value = novaPergunta,
                        onValueChange = { if (it.length <= 500) novaPergunta = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        placeholder = {
                            Text(
                                text = "Digite sua dúvida sobre o manual…",
                                style = VacinAiType.ProSm,
                                color = colors.inkSoft.copy(alpha = 0.75f),
                            )
                        },
                        textStyle = VacinAiType.ProBase.copy(color = colors.ink),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.blue,
                            unfocusedBorderColor = colors.line,
                            focusedContainerColor = colors.bg.copy(alpha = 0.6f),
                            unfocusedContainerColor = colors.bg.copy(alpha = 0.6f),
                            cursorColor = colors.blue,
                        ),
                    )
                    Button(
                        onClick = {
                            val q = novaPergunta.trim()
                            if (q.isNotEmpty()) {
                                onEnviarPergunta(q)
                                novaPergunta = ""
                            }
                        },
                        enabled = novaPergunta.trim().isNotEmpty(),
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.blue,
                            contentColor = colors.onBlue,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Consultar manual", style = VacinAiType.ProLabel)
                    }
                }
            }

            item {
                Spacer(
                    Modifier
                        .navigationBarsPadding()
                        .height(12.dp),
                )
            }
        }
    }
}

@Composable
private fun CartaoPerguntaAtual(pergunta: String) {
    val colors = LocalVacinAiColors.current
    val accentColor = colors.blue
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VacinAiRadii.Sheet))
            .background(colors.blueTint)
            .drawBehind {
                drawLine(
                    color = accentColor,
                    start = Offset(0f, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 4.dp.toPx(),
                )
            }
            .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = "Sua pergunta",
            style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.SemiBold),
            color = colors.blue,
        )
        Text(
            text = pergunta,
            style = VacinAiType.ProBase.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
    }
}
