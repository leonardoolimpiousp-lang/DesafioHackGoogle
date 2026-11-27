package com.example.vacinaai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.BlocoPaciente
import com.example.vacinaai.domain.model.CartaoPosVacina
import com.example.vacinaai.domain.model.EstadoDose
import com.example.vacinaai.domain.model.PictogramaId
import com.example.vacinaai.domain.paciente.FormatacaoPaciente
import com.example.vacinaai.domain.paciente.OrientacoesFixas
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

/**
 * Lista de blocos do Modo Paciente: pictograma em medalhão suave + frase legível e arejada.
 */
@Composable
fun ListaBlocosPaciente(
    blocos: List<BlocoPaciente>,
    modifier: Modifier = Modifier,
    emCartao: Boolean = true,
    corIcone: Color? = null,
    fundoIcone: Color? = null,
) {
    val colors = LocalVacinAiColors.current
    val tintIcon = corIcone ?: colors.blue
    val bgIcon = fundoIcone ?: colors.blueTint

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocos.forEach { bloco ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (emCartao) {
                            Modifier
                                .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                                .background(colors.patientSurface)
                                .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                                .padding(14.dp)
                        } else {
                            Modifier.padding(vertical = 4.dp)
                        },
                    ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (bloco.pictograma != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgIcon),
                        contentAlignment = Alignment.Center,
                    ) {
                        PictogramaIcon(
                            id = bloco.pictograma,
                            color = tintIcon,
                            tamanho = 34.dp,
                            decorativo = true,
                        )
                    }
                }
                Text(
                    text = bloco.texto,
                    style = VacinAiType.PatientBase,
                    color = colors.patientInk,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Cartão de sinais de alarme (design system §3.8, P0-5). Três blocos fixos.
 */
@Composable
fun AlarmCard(
    cartao: CartaoPosVacina,
    nomeVacina: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    val retorno = OrientacoesFixas.paraBlocos(OrientacoesFixas.RETORNO)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Pode acontecer e é normal
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                .background(colors.patientSurface)
                .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Pode acontecer e é normal",
                style = VacinAiType.PatientLg,
                color = colors.patientInk,
                modifier = Modifier.semantics { heading() },
            )
            if (cartao.normal != null) {
                ListaBlocosPaciente(blocos = cartao.normal, emCartao = false)
            } else {
                Text(
                    text = "Pergunte ao profissional que aplicou a vacina.",
                    style = VacinAiType.PatientBase,
                    color = colors.patientInk,
                )
            }
        }

        // 2. Procure a UBS ou um serviço de saúde se… (AAA, redTint + borda esquerda red)
        val redBorder = colors.red
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                .background(colors.redTint)
                .border(1.dp, colors.red.copy(alpha = 0.3f), RoundedCornerShape(VacinAiRadii.Sheet))
                .drawBehind {
                    drawLine(
                        color = redBorder,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 4.5.dp.toPx(),
                    )
                }
                .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PictogramaIcon(
                    id = PictogramaId.ALARME,
                    color = colors.red,
                    tamanho = 30.dp,
                    decorativo = true,
                )
                Text(
                    text = "Procure a UBS ou um serviço de saúde se…",
                    style = VacinAiType.PatientLg,
                    color = colors.patientInk,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
            ListaBlocosPaciente(
                blocos = cartao.alarme,
                emCartao = false,
                corIcone = colors.red,
                fundoIcone = colors.red.copy(alpha = 0.12f),
            )
        }

        // 3. Sua próxima dose
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                .background(colors.patientSurface)
                .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Sua próxima dose",
                style = VacinAiType.PatientLg,
                color = colors.patientInk,
                modifier = Modifier.semantics { heading() },
            )
            if (cartao.proximaDose != null) {
                DoseStamp(
                    vacina = nomeVacina,
                    rotulo = cartao.proximaDose.rotulo,
                    estado = EstadoDose.PENDENTE,
                    data = cartao.proximaDose.data,
                )
                Text(
                    text = if (cartao.proximaDose.data != null) {
                        "Volte à unidade de saúde em ${FormatacaoPaciente.formatarDataBR(cartao.proximaDose.data)}."
                    } else {
                        "Pergunte ao profissional a data em que você deve voltar."
                    },
                    style = VacinAiType.PatientBase,
                    color = colors.patientInk,
                )
            } else {
                Text(
                    text = "Pergunte ao profissional se há outra dose desta vacina.",
                    style = VacinAiType.PatientBase,
                    color = colors.patientInk,
                )
            }
            Spacer(Modifier.height(2.dp))
            ListaBlocosPaciente(blocos = retorno, emCartao = false)
        }
    }
}
