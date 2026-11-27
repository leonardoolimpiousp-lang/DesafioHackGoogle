package com.example.vacinaai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.EstadoDose
import com.example.vacinaai.domain.profissional.RespostaFormatters
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

/**
 * Selo de dose — marca do produto (design system §3.9).
 * Carimbo com borda dupla de 52 dp, ícone + texto e descrição acessível completa.
 */
@Composable
fun DoseStamp(
    vacina: String,
    rotulo: String,
    estado: EstadoDose,
    modifier: Modifier = Modifier,
    data: String? = null,
    lote: String? = null,
) {
    val colors = LocalVacinAiColors.current
    val acessivel = RespostaFormatters.nomeAcessivelDose(vacina, rotulo, estado, data, lote)
    val textoEstado = RespostaFormatters.textoEstadoDose(estado, data)
    val carimboTexto = RespostaFormatters.rotuloNoCarimbo(rotulo)

    val (corBorda, corFundo, icone) = when (estado) {
        EstadoDose.APLICADA -> Triple(colors.green, colors.greenTint, IconeUi.VISTO)
        EstadoDose.PENDENTE -> Triple(colors.lineStrong, colors.surface, IconeUi.CALENDARIO)
        EstadoDose.ATRASADA -> Triple(colors.amber, colors.amberTint, IconeUi.RELOGIO)
        EstadoDose.NAO_INDICADA -> Triple(colors.lineStrong, colors.bg, IconeUi.TRACO)
    }

    val corTexto = when (estado) {
        EstadoDose.APLICADA -> colors.green
        EstadoDose.PENDENTE -> colors.ink
        EstadoDose.ATRASADA -> colors.amber
        EstadoDose.NAO_INDICADA -> colors.inkSoft
    }

    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = acessivel },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(corFundo, RoundedCornerShape(VacinAiRadii.Stamp))
                .then(
                    if (estado == EstadoDose.PENDENTE) {
                        Modifier.drawBehind {
                            val strokeW = 1.8.dp.toPx()
                            val inset = strokeW / 2f
                            drawRoundRect(
                                color = corBorda,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokeW, size.height - strokeW),
                                cornerRadius = CornerRadius(VacinAiRadii.Stamp.toPx()),
                                style = Stroke(
                                    width = strokeW,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                                ),
                            )
                        }
                    } else {
                        Modifier
                            .border(1.8.dp, corBorda, RoundedCornerShape(VacinAiRadii.Stamp))
                            .padding(3.dp)
                            .border(1.dp, corBorda.copy(alpha = 0.6f), RoundedCornerShape(VacinAiRadii.Stamp))
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = carimboTexto,
                style = VacinAiType.ProLabel.copy(fontWeight = FontWeight.ExtraBold),
                color = corTexto,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VacinAiIcon(icone = icone, tint = corTexto, tamanho = 18.dp)
                Text(
                    text = textoEstado,
                    style = if (estado == EstadoDose.NAO_INDICADA) {
                        VacinAiType.ProBase
                    } else {
                        VacinAiType.ProBase.copy(fontFamily = VacinAiType.Mono, fontWeight = FontWeight.SemiBold)
                    },
                    color = corTexto,
                )
            }
            if (estado == EstadoDose.APLICADA && !lote.isNullOrBlank()) {
                Text(
                    text = "Lote $lote",
                    style = VacinAiType.ProXsMono,
                    color = colors.inkSoft,
                )
            }
        }
    }
}
