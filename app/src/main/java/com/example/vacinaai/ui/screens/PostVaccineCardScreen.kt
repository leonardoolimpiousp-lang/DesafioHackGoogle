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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.CartaoPosVacina
import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.domain.paciente.CartaoPosVacinaBuilder
import com.example.vacinaai.domain.paciente.FormatacaoPaciente
import com.example.vacinaai.domain.paciente.OrientacoesFixas
import com.example.vacinaai.ui.components.AlarmCard
import com.example.vacinaai.ui.components.IconeUi
import com.example.vacinaai.ui.components.ListaBlocosPaciente
import com.example.vacinaai.ui.components.VacinAiIcon
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType
import com.example.vacinaai.ui.tts.EstadoVoz
import com.example.vacinaai.ui.tts.rememberLeituraEmVozController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val OPCOES_DOSE = listOf("" to "Sem próxima dose", "D2" to "D2", "D3" to "D3", "Reforço" to "Reforço")

/**
 * Cartão pós-vacina (P0-5) em dois passos:
 * 1. Profissional informa (opcionalmente) próxima dose e data já aprazada no cartão.
 * 2. Folha AAA do paciente com orientações de espera, AlarmCard, DoseStamp e TTS.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostVaccineCardScreen(
    ficha: FichaVacina?,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    if (ficha == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
                .statusBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Cartão pós-vacina", style = VacinAiType.ProXl, color = colors.ink)
            Text(
                "Nenhuma vacina foi indicada. Abra o cartão a partir da ficha da vacina.",
                style = VacinAiType.ProBase,
                color = colors.inkSoft,
            )
            Button(
                onClick = onVoltar,
                shape = RoundedCornerShape(VacinAiRadii.Control),
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = colors.onBlue),
                modifier = Modifier.defaultMinSize(minHeight = 46.dp),
            ) {
                Text("Voltar", style = VacinAiType.ProLabel)
            }
        }
        return
    }

    var rotulo by rememberSaveable(ficha.slug) { mutableStateOf("") }
    var dataIso by rememberSaveable(ficha.slug) { mutableStateOf("") }
    var erro by rememberSaveable(ficha.slug) { mutableStateOf<String?>(null) }
    var abrirSeletorData by remember { mutableStateOf(false) }
    var cartaoMostrando by remember(ficha.slug) { mutableStateOf<CartaoPosVacina?>(null) }

    val mostra = cartaoMostrando
    if (mostra != null) {
        CartaoPacienteFolha(
            cartao = mostra,
            nomeVacina = ficha.nome,
            onVoltarProfissional = { cartaoMostrando = null },
            modifier = modifier,
        )
        return
    }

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
                    .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onVoltar) {
                    VacinAiIcon(IconeUi.VOLTAR, tint = colors.ink, tamanho = 20.dp)
                }
                Text(
                    text = "Cartão pós-vacina",
                    style = VacinAiType.ProLg,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
            HorizontalDivider(color = colors.line)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Banner da vacina selecionada
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                        .background(colors.blueTint)
                        .border(1.dp, colors.blue.copy(alpha = 0.2f), RoundedCornerShape(VacinAiRadii.Sheet))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = ficha.nome,
                            style = VacinAiType.ProLg,
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        if (!ficha.sigla.isNullOrBlank()) {
                            Text(
                                text = ficha.sigla,
                                style = VacinAiType.ProXsMono,
                                color = colors.onBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(VacinAiRadii.Chip))
                                    .background(colors.blue)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = "O cartão mostra ao paciente o que é normal, sinais de alarme e a próxima dose. Os textos vêm do manual; a próxima dose, só de você.",
                        style = VacinAiType.ProSm,
                        color = colors.inkSoft,
                    )
                }
            }

            // Formulário da próxima dose
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Próxima dose (opcional)",
                            style = VacinAiType.ProLg,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "Use a data aprazada no cartão de vacinação. O VacinAI não calcula datas.",
                            style = VacinAiType.ProCaption,
                            color = colors.inkSoft,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Dose",
                            style = VacinAiType.ProLabel,
                            color = colors.ink,
                        )
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OPCOES_DOSE.forEach { (valor, label) ->
                                val selected = rotulo == valor
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(VacinAiRadii.Pill))
                                        .background(if (selected) colors.blue else colors.surfaceSubtle)
                                        .border(
                                            1.dp,
                                            if (selected) colors.blue else colors.line,
                                            RoundedCornerShape(VacinAiRadii.Pill),
                                        )
                                        .selectable(
                                            selected = selected,
                                            onClick = {
                                                rotulo = valor
                                                erro = null
                                            },
                                            role = Role.RadioButton,
                                        )
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = VacinAiType.ProSm.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (selected) colors.onBlue else colors.ink,
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Data da próxima dose",
                            style = VacinAiType.ProLabel,
                            color = colors.ink,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 46.dp)
                                    .clip(RoundedCornerShape(VacinAiRadii.Control))
                                    .background(colors.bg.copy(alpha = 0.6f))
                                    .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Control))
                                    .clickable { abrirSeletorData = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VacinAiIcon(IconeUi.CALENDARIO, tint = colors.blue, tamanho = 18.dp)
                                Text(
                                    text = if (dataIso.isNotEmpty() && FormatacaoPaciente.ehDataIso(dataIso)) {
                                        FormatacaoPaciente.formatarDataBR(dataIso)
                                    } else {
                                        "Escolher data (opcional)"
                                    },
                                    style = VacinAiType.ProBase,
                                    color = if (dataIso.isNotEmpty()) colors.ink else colors.inkSoft,
                                )
                            }
                            if (dataIso.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        dataIso = ""
                                        erro = null
                                    },
                                    shape = RoundedCornerShape(VacinAiRadii.Control),
                                    modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                                ) {
                                    Text("Limpar", style = VacinAiType.ProSm, color = colors.inkSoft)
                                }
                            }
                        }
                    }

                    if (erro != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VacinAiRadii.Control))
                                .background(colors.redTint)
                                .padding(11.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VacinAiIcon(IconeUi.ALERTA, tint = colors.red, tamanho = 18.dp)
                            Text(
                                text = erro.orEmpty(),
                                style = VacinAiType.ProSm.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.ink,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (dataIso.isNotEmpty() && rotulo.isEmpty()) {
                                erro = "Escolha qual é a próxima dose ou apague a data."
                                return@Button
                            }
                            try {
                                val prox = CartaoPosVacinaBuilder.lerProximaDose(rotulo, dataIso)
                                erro = null
                                cartaoMostrando = CartaoPosVacinaBuilder.montarCartao(ficha.slug, prox)
                            } catch (_: IllegalArgumentException) {
                                erro = "A data da próxima dose não é válida. Confira dia, mês e ano."
                            }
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
                }
            }

            item {
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }

    if (abrirSeletorData) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { abrirSeletorData = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dataIso = fmt.format(Date(millis))
                            erro = null
                        }
                        abrirSeletorData = false
                    },
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { abrirSeletorData = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun CartaoPacienteFolha(
    cartao: CartaoPosVacina,
    nomeVacina: String,
    onVoltarProfissional: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    val tts = rememberLeituraEmVozController()
    val esperaBlocos = remember { OrientacoesFixas.paraBlocos(OrientacoesFixas.ESPERA) }
    val retornoBlocos = remember { OrientacoesFixas.paraBlocos(OrientacoesFixas.RETORNO) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.patientBg),
    ) {
        // Barra superior fixa do cartão do paciente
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
                                    val textos = buildList {
                                        add("Depois da vacina. $nomeVacina.")
                                        addAll(esperaBlocos.map { it.texto })
                                        add("Pode acontecer e é normal.")
                                        if (cartao.normal != null) {
                                            addAll(cartao.normal.map { it.texto })
                                        } else {
                                            add("Pergunte ao profissional que aplicou a vacina.")
                                        }
                                        add("Procure a UBS ou um serviço de saúde se:")
                                        addAll(cartao.alarme.map { it.texto })
                                        add("Sua próxima dose.")
                                        if (cartao.proximaDose != null) {
                                            add(
                                                if (cartao.proximaDose.data != null) {
                                                    "Volte à unidade de saúde em ${FormatacaoPaciente.formatarDataBR(cartao.proximaDose.data)}."
                                                } else {
                                                    "Pergunte ao profissional a data em que você deve voltar."
                                                },
                                            )
                                        } else {
                                            add("Pergunte ao profissional se há outra dose desta vacina.")
                                        }
                                        addAll(retornoBlocos.map { it.texto })
                                    }
                                    tts.ler(textos)
                                }
                            }
                        },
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "DEPOIS DA VACINA",
                        style = VacinAiType.ProXsMono,
                        color = colors.blue,
                    )
                    Text(
                        text = nomeVacina,
                        style = VacinAiType.PatientXl,
                        color = colors.patientInk,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            item {
                ListaBlocosPaciente(
                    blocos = esperaBlocos,
                    emCartao = true,
                )
            }

            item {
                AlarmCard(cartao = cartao, nomeVacina = nomeVacina)
            }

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
                        if (cartao.paginasFonte.isNotEmpty()) {
                            Text(
                                text = "Fonte: Manual do Ministério da Saúde, p. ${FormatacaoPaciente.formatarPaginas(cartao.paginasFonte)}",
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
