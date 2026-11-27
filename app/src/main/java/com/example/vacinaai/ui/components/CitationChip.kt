package com.example.vacinaai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.Citacao
import com.example.vacinaai.domain.model.DocumentoManual
import com.example.vacinaai.domain.profissional.RespostaFormatters
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

/**
 * Chip de citação compacto (§ 12.2.12 · p. 204) com alvo mínimo de 48 dp e bottom sheet do trecho.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitationChip(
    citacao: Citacao,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    var aberto by remember { mutableStateOf(false) }
    val rotulo = remember(citacao) { RespostaFormatters.rotuloCitacao(citacao) }
    val acessivel = remember(citacao) { RespostaFormatters.nomeAcessivelCitacao(citacao) }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .clickable(onClick = { aberto = true })
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = acessivel
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(VacinAiRadii.Chip))
                .background(colors.blueTint)
                .border(1.dp, colors.blue.copy(alpha = 0.25f), RoundedCornerShape(VacinAiRadii.Chip))
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = rotulo,
                style = VacinAiType.ProXsMono,
                color = colors.blue,
            )
        }
    }

    if (aberto) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { aberto = false },
            sheetState = sheetState,
            containerColor = colors.surface,
            contentColor = colors.ink,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Trecho do manual",
                            style = VacinAiType.ProLg,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = rotulo,
                            style = VacinAiType.ProXsMono,
                            color = colors.blue,
                        )
                    }
                    IconButton(onClick = { aberto = false }) {
                        VacinAiIcon(IconeUi.FECHAR, tint = colors.inkSoft, tamanho = 20.dp)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Seção ${citacao.secao}, p. ${RespostaFormatters.rotuloPaginas(citacao.pagina, citacao.paginaFim)} — ${DocumentoManual.TITULO}",
                    style = VacinAiType.ProCaption,
                    color = colors.inkSoft,
                )

                Spacer(Modifier.height(14.dp))
                if (!citacao.trecho.isNullOrBlank()) {
                    val borderColor = colors.blue
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VacinAiRadii.Control))
                            .background(colors.bg)
                            .drawBehind {
                                drawLine(
                                    color = borderColor,
                                    start = Offset(0f, 0f),
                                    end = Offset(0f, size.height),
                                    strokeWidth = 3.5.dp.toPx(),
                                )
                            }
                            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                    ) {
                        Text(
                            text = citacao.trecho,
                            style = VacinAiType.ProBase,
                            color = colors.ink,
                        )
                    }
                } else {
                    Text(
                        text = "O trecho original não veio junto desta citação. Confira no manual impresso: seção ${citacao.secao}, p. ${RespostaFormatters.rotuloPaginas(citacao.pagina, citacao.paginaFim)}.",
                        style = VacinAiType.ProBase,
                        color = colors.inkSoft,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
