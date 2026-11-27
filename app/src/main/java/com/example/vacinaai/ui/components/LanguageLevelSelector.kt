package com.example.vacinaai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.NivelLinguagem
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

/**
 * Seletor segmentado de nível de linguagem (Bem simples | Simples | Completo).
 */
@Composable
fun LanguageLevelSelector(
    valor: NivelLinguagem,
    onChange: (NivelLinguagem) -> Unit,
    modifier: Modifier = Modifier,
    rotulo: String = "Nível de linguagem",
) {
    val colors = LocalVacinAiColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = rotulo,
            style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.SemiBold),
            color = colors.inkSoft,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VacinAiRadii.Control))
                .background(colors.surfaceSubtle)
                .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Control))
                .padding(3.dp)
                .selectableGroup()
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            NivelLinguagem.entries.forEach { nivel ->
                val marcado = nivel == valor
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (marcado) colors.blue else colors.surfaceSubtle)
                        .selectable(
                            selected = marcado,
                            onClick = { if (!marcado) onChange(nivel) },
                            role = Role.RadioButton,
                        )
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = nivel.rotulo,
                        style = VacinAiType.ProSm.copy(
                            fontWeight = if (marcado) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (marcado) colors.onBlue else colors.patientInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
