package com.example.vacinaai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

private val MOTIVOS_FEEDBACK = listOf(
    "Resposta errada",
    "Faltou informação",
    "A citação não confere com o manual",
    "Difícil de entender",
)

private enum class FaseFeedback {
    INICIO,
    MOTIVO,
    ENVIADO,
}

@Composable
fun FeedbackSection(
    onEnviar: (util: Boolean, motivo: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    var fase by remember { mutableStateOf(FaseFeedback.INICIO) }
    var motivoSelecionado by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(VacinAiRadii.Sheet))
            .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (fase) {
            FaseFeedback.INICIO -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Esta resposta ajudou?",
                        style = VacinAiType.ProLabel,
                        color = colors.ink,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onEnviar(true, null)
                                fase = FaseFeedback.ENVIADO
                            },
                            shape = RoundedCornerShape(VacinAiRadii.Control),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                        ) {
                            Text("Útil", style = VacinAiType.ProSm, color = colors.ink)
                        }
                        OutlinedButton(
                            onClick = { fase = FaseFeedback.MOTIVO },
                            shape = RoundedCornerShape(VacinAiRadii.Control),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                        ) {
                            Text("Não útil", style = VacinAiType.ProSm, color = colors.ink)
                        }
                    }
                }
            }
            FaseFeedback.MOTIVO -> {
                Text(
                    text = "O que faltou? (opcional)",
                    style = VacinAiType.ProLabel,
                    color = colors.ink,
                )
                Column(modifier = Modifier.selectableGroup()) {
                    MOTIVOS_FEEDBACK.forEach { motivo ->
                        val selected = motivoSelecionado == motivo
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 44.dp)
                                .selectable(
                                    selected = selected,
                                    onClick = { motivoSelecionado = motivo },
                                    role = Role.RadioButton,
                                )
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(6.dp))
                            Text(motivo, style = VacinAiType.ProSm, color = colors.ink)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onEnviar(false, motivoSelecionado)
                            fase = FaseFeedback.ENVIADO
                        },
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.blue,
                            contentColor = colors.onBlue,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Registrar", style = VacinAiType.ProLabel)
                    }
                    OutlinedButton(
                        onClick = {
                            motivoSelecionado = null
                            fase = FaseFeedback.INICIO
                        },
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Cancelar", style = VacinAiType.ProLabel, color = colors.ink)
                    }
                }
            }
            FaseFeedback.ENVIADO -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VacinAiIcon(IconeUi.VISTO, tint = colors.green, tamanho = 18.dp)
                    Text(
                        text = "Retorno registrado (sem armazenar o texto da pergunta).",
                        style = VacinAiType.ProSm,
                        color = colors.green,
                    )
                }
            }
        }
    }
}
