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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

/**
 * Aviso "não consta no manual" (design system §3.5).
 * Nunca mostra número de dose, idade ou intervalo.
 */
@Composable
fun NotInManualCard(modifier: Modifier = Modifier) {
    val colors = LocalVacinAiColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.amberTint, RoundedCornerShape(VacinAiRadii.Sheet))
            .border(1.dp, colors.amber.copy(alpha = 0.35f), RoundedCornerShape(VacinAiRadii.Sheet))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(colors.amber.copy(alpha = 0.14f), RoundedCornerShape(VacinAiRadii.Chip)),
                contentAlignment = Alignment.Center,
            ) {
                VacinAiIcon(icone = IconeUi.LIVRO_DUVIDA, tint = colors.amber, tamanho = 20.dp)
            }
            Text(
                text = "O manual não traz essa informação",
                style = VacinAiType.ProLg,
                color = colors.ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }

        Text(
            text = "Nenhum trecho do Manual de Normas e Procedimentos para Vacinação responde a esta pergunta. Para não arriscar uma informação inventada, o VacinAI não responde.",
            style = VacinAiType.ProBase,
            color = colors.ink,
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Onde procurar:",
                style = VacinAiType.ProLabel,
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            listOf(
                "Calendário Nacional de Vacinação vigente",
                "Notas técnicas do Programa Nacional de Imunizações (PNI)",
                "Coordenação de imunização do seu município ou estado",
            ).forEach { item ->
                Text(
                    text = "• $item",
                    style = VacinAiType.ProSm,
                    color = colors.ink,
                )
            }
        }
    }
}
