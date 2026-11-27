package com.example.vacinaai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.CampoFicha
import com.example.vacinaai.domain.model.CampoValor
import com.example.vacinaai.domain.model.Citacao
import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.ui.components.CitationChip
import com.example.vacinaai.ui.components.IconeUi
import com.example.vacinaai.ui.components.VacinAiIcon
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

private data class SecaoFicha(
    val titulo: String,
    val campos: List<CampoFicha>,
)

/** Ordem exata do design system §3.3. */
private val SECOES_FICHA = listOf(
    SecaoFicha("Indicação e idade mínima", listOf(CampoFicha.INDICACAO, CampoFicha.IDADE_MINIMA)),
    SecaoFicha(CampoFicha.ESQUEMA.rotulo, listOf(CampoFicha.ESQUEMA)),
    SecaoFicha(CampoFicha.CONTRAINDICACOES.rotulo, listOf(CampoFicha.CONTRAINDICACOES)),
    SecaoFicha(CampoFicha.PRECAUCOES.rotulo, listOf(CampoFicha.PRECAUCOES)),
    SecaoFicha(CampoFicha.VIA.rotulo, listOf(CampoFicha.VIA)),
    SecaoFicha(CampoFicha.CONSERVACAO.rotulo, listOf(CampoFicha.CONSERVACAO)),
    SecaoFicha(CampoFicha.PREPARO.rotulo, listOf(CampoFicha.PREPARO)),
    SecaoFicha(CampoFicha.SIMULTANEIDADE.rotulo, listOf(CampoFicha.SIMULTANEIDADE)),
    SecaoFicha(CampoFicha.APOS_ADMINISTRACAO.rotulo, listOf(CampoFicha.APOS_ADMINISTRACAO)),
    SecaoFicha("Apresentação e composição", listOf(CampoFicha.APRESENTACAO, CampoFicha.COMPOSICAO)),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaccineSheetScreen(
    ficha: FichaVacina?,
    onVoltar: () -> Unit,
    onPerguntarSobreVacina: (pergunta: String, slug: String) -> Unit,
    onMostrarAoPaciente: (slug: String) -> Unit,
    onAbrirCartaoPosVacina: (slug: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    var perguntaVacina by rememberSaveable(ficha?.slug) { mutableStateOf("") }

    if (ficha == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
                .statusBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Vacina não encontrada", style = VacinAiType.ProXl, color = colors.ink)
            Text(
                "Não encontramos essa ficha no manual carregado.",
                style = VacinAiType.ProBase,
                color = colors.inkSoft,
            )
            Button(
                onClick = onVoltar,
                shape = RoundedCornerShape(VacinAiRadii.Control),
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = colors.onBlue),
                modifier = Modifier.defaultMinSize(minHeight = 46.dp),
            ) {
                Text("Voltar para a busca", style = VacinAiType.ProLabel)
            }
        }
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.bg,
        topBar = {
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
                            text = "Ficha técnica",
                            style = VacinAiType.ProLg,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VacinAiRadii.Pill))
                            .background(colors.blueTint)
                            .clickable { onAbrirCartaoPosVacina(ficha.slug) }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        VacinAiIcon(IconeUi.CALENDARIO, tint = colors.blue, tamanho = 15.dp)
                        Text(
                            text = "Pós-vacina",
                            style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.blue,
                        )
                    }
                }
                HorizontalDivider(color = colors.line)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .navigationBarsPadding(),
            ) {
                HorizontalDivider(color = colors.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onMostrarAoPaciente(ficha.slug) },
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.blue,
                            contentColor = colors.onBlue,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp),
                    ) {
                        VacinAiIcon(IconeUi.TELA_PACIENTE, tint = colors.onBlue, tamanho = 18.dp)
                        Spacer(Modifier.width(7.dp))
                        Text("Mostrar ao paciente", style = VacinAiType.ProLabel)
                    }
                    OutlinedButton(
                        onClick = { onAbrirCartaoPosVacina(ficha.slug) },
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                    ) {
                        Text("Pós-vacina", style = VacinAiType.ProLabel, color = colors.ink)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cabeçalho Hero da ficha
            item {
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
                        text = ficha.nome,
                        style = VacinAiType.Pro2Xl,
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!ficha.sigla.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(VacinAiRadii.Chip))
                                    .background(colors.blue)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = ficha.sigla,
                                    style = VacinAiType.ProXsMono,
                                    color = colors.onBlue,
                                )
                            }
                        }
                        CitationChip(
                            citacao = Citacao(
                                secao = ficha.secao,
                                pagina = ficha.paginaIni,
                                paginaFim = ficha.paginaFim,
                            ),
                        )
                    }

                    if (ficha.publicos.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ficha.publicos.forEach { publico ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VacinAiRadii.Pill))
                                        .background(colors.surfaceSubtle)
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = publico.rotulo,
                                        style = VacinAiType.ProCaption,
                                        color = colors.inkSoft,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.line)
                    Text(
                        text = "Manual de Normas e Procedimentos para Vacinação (${ficha.versao}). Em caso de divergência, vale o Calendário Nacional de Vacinação vigente.",
                        style = VacinAiType.ProCaption,
                        color = colors.inkSoft,
                    )
                }
            }

            // 10 seções determinísticas
            SECOES_FICHA.forEach { secao ->
                item(key = secao.titulo) {
                    val alerta = CampoFicha.CONTRAINDICACOES in secao.campos
                    val agrupado = secao.campos.size > 1
                    val redColor = colors.red

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                            .background(colors.surface)
                            .border(
                                1.dp,
                                if (alerta) colors.red.copy(alpha = 0.35f) else colors.line,
                                RoundedCornerShape(VacinAiRadii.Sheet),
                            )
                            .then(
                                if (alerta) {
                                    Modifier.drawBehind {
                                        drawLine(
                                            color = redColor,
                                            start = Offset(0f, 0f),
                                            end = Offset(0f, size.height),
                                            strokeWidth = 4.dp.toPx(),
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(start = if (alerta) 18.dp else 15.dp, end = 15.dp, top = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (alerta) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.redTint),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    VacinAiIcon(IconeUi.ALERTA, tint = colors.red, tamanho = 16.dp)
                                }
                            }
                            Text(
                                text = secao.titulo,
                                style = VacinAiType.ProLg,
                                color = if (alerta) colors.red else colors.ink,
                                modifier = Modifier.semantics { heading() },
                            )
                        }

                        secao.campos.forEachIndexed { idx, campo ->
                            if (idx > 0) {
                                HorizontalDivider(color = colors.line)
                            }
                            CampoFichaBloco(
                                ficha = ficha,
                                campo = campo,
                                comSubtitulo = agrupado,
                            )
                        }
                    }
                }
            }

            // Perguntar sobre esta vacina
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.blueTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            VacinAiIcon(IconeUi.CHAT_MANUAL, tint = colors.blue, tamanho = 17.dp)
                        }
                        Text(
                            text = "Perguntar sobre esta vacina",
                            style = VacinAiType.ProLg,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    OutlinedTextField(
                        value = perguntaVacina,
                        onValueChange = { if (it.length <= 500) perguntaVacina = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        placeholder = {
                            Text(
                                text = "Ex.: Qual o intervalo mínimo ou cuidado especial?",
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
                            val q = perguntaVacina.trim()
                            if (q.isNotEmpty()) onPerguntarSobreVacina(q, ficha.slug)
                        },
                        enabled = perguntaVacina.trim().isNotEmpty(),
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.blue,
                            contentColor = colors.onBlue,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Perguntar ao manual", style = VacinAiType.ProLabel)
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun CampoFichaBloco(
    ficha: FichaVacina,
    campo: CampoFicha,
    comSubtitulo: Boolean,
) {
    val colors = LocalVacinAiColors.current
    val valor = ficha.campos[campo] ?: CampoValor.NaoConsta

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (comSubtitulo) {
            Text(
                text = campo.rotulo,
                style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkSoft,
            )
        }
        when (valor) {
            is CampoValor.Consta -> {
                Text(
                    text = valor.texto,
                    style = VacinAiType.ProBase,
                    color = colors.ink,
                )
                CitationChip(
                    citacao = valor.citacao.copy(
                        trecho = valor.citacao.trecho ?: valor.texto,
                    ),
                )
            }
            CampoValor.NaoConsta -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VacinAiRadii.Control))
                        .background(colors.amberTint)
                        .border(1.dp, colors.amber.copy(alpha = 0.3f), RoundedCornerShape(VacinAiRadii.Control))
                        .padding(11.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    VacinAiIcon(IconeUi.LIVRO_DUVIDA, tint = colors.amber, tamanho = 18.dp)
                    Text(
                        text = "Não consta no manual. A seção ${ficha.secao} não traz informação sobre “${campo.rotulo}” para esta vacina.",
                        style = VacinAiType.ProSm,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
