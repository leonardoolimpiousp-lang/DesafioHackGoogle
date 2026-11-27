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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.FichaVacina
import com.example.vacinaai.domain.model.Publico
import com.example.vacinaai.domain.search.VacinaSearchEngine
import com.example.vacinaai.domain.search.toItemBusca
import com.example.vacinaai.ui.components.IconeUi
import com.example.vacinaai.ui.components.VacinAiIcon
import com.example.vacinaai.ui.theme.LocalVacinAiColors
import com.example.vacinaai.ui.theme.VacinAiRadii
import com.example.vacinaai.ui.theme.VacinAiType

private val SUGESTOES_PERGUNTA = listOf(
    "Tríplice viral + febre amarela" to "Posso aplicar tríplice viral e febre amarela juntas?",
    "Cuidados após BCG" to "Quais cuidados orientar após a vacina BCG?",
    "Conservação de vacinas" to "Qual a temperatura de conservação das vacinas?",
)

@Composable
fun HomeSearchScreen(
    fichas: List<FichaVacina>,
    carregando: Boolean,
    modoOffline: Boolean,
    onAbrirVacina: (slug: String) -> Unit,
    onPerguntar: (pergunta: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVacinAiColors.current
    var termo by rememberSaveable { mutableStateOf("") }
    var perguntaLivre by rememberSaveable { mutableStateOf("") }
    var publicoSelecionado by rememberSaveable { mutableStateOf<String?>(null) }

    val itensBusca = remember(fichas) { fichas.map { it.toItemBusca() } }
    val resultados = remember(itensBusca, termo) { VacinaSearchEngine.buscarVacinas(itensBusca, termo) }
    val temTermo = termo.trim().isNotEmpty()

    val filtroPublico = remember(publicoSelecionado) {
        Publico.entries.find { it.name == publicoSelecionado }
    }
    val vacinasFiltradas = remember(itensBusca, filtroPublico) {
        val base = if (filtroPublico == null) {
            itensBusca
        } else {
            itensBusca.filter { filtroPublico in it.publicos }
        }
        VacinaSearchEngine.ordenarPorNomePtBr(base)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        // Barra superior da marca
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.blue),
                        contentAlignment = Alignment.Center,
                    ) {
                        VacinAiIcon(
                            icone = IconeUi.ESCUDO_CRUZ,
                            tint = colors.onBlue,
                            tamanho = 22.dp,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "VacinAI",
                            style = VacinAiType.ProXl,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "Manual de Vacinação · MS 2024",
                            style = VacinAiType.ProCaption,
                            color = colors.inkSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Indicador discreto de modo (Local / Gemini AI)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VacinAiRadii.Pill))
                        .background(if (modoOffline) colors.surfaceSubtle else colors.greenTint)
                        .border(
                            1.dp,
                            if (modoOffline) colors.line else colors.green.copy(alpha = 0.25f),
                            RoundedCornerShape(VacinAiRadii.Pill),
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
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
            // Campo de busca rápida de vacinas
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
                    OutlinedTextField(
                        value = termo,
                        onValueChange = { termo = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        placeholder = {
                            Text(
                                text = "Buscar vacina, sigla ou doença…",
                                style = VacinAiType.ProBase,
                                color = colors.inkSoft.copy(alpha = 0.75f),
                            )
                        },
                        leadingIcon = {
                            VacinAiIcon(IconeUi.BUSCA, tint = colors.blue, tamanho = 19.dp)
                        },
                        trailingIcon = if (temTermo) {
                            {
                                IconButton(onClick = { termo = "" }) {
                                    VacinAiIcon(IconeUi.FECHAR, tint = colors.inkSoft, tamanho = 18.dp)
                                }
                            }
                        } else {
                            null
                        },
                        textStyle = VacinAiType.ProBase.copy(color = colors.ink),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                resultados.firstOrNull()?.let { onAbrirVacina(it.item.slug) }
                            },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.blue,
                            unfocusedBorderColor = colors.line,
                            focusedContainerColor = colors.bg.copy(alpha = 0.6f),
                            unfocusedContainerColor = colors.bg.copy(alpha = 0.6f),
                            cursorColor = colors.blue,
                        ),
                    )

                    if (temTermo && resultados.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VacinAiRadii.Control))
                                .background(colors.surfaceSubtle)
                                .padding(12.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Nenhuma ficha encontrada para “${termo.trim()}”.",
                                style = VacinAiType.ProSm,
                                color = colors.inkSoft,
                            )
                            OutlinedButton(
                                onClick = { onPerguntar(termo.trim()) },
                                shape = RoundedCornerShape(VacinAiRadii.Control),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                            ) {
                                VacinAiIcon(IconeUi.CHAT_MANUAL, tint = colors.blue, tamanho = 16.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Perguntar ao manual",
                                    style = VacinAiType.ProSm.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.blue,
                                )
                            }
                        }
                    }

                    if (temTermo && resultados.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VacinAiRadii.Control))
                                .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Control)),
                        ) {
                            resultados.forEachIndexed { idx, res ->
                                val mostrarMatch =
                                    VacinaSearchEngine.normalizar(res.casouCom) != VacinaSearchEngine.normalizar(res.item.nome) &&
                                        VacinaSearchEngine.normalizar(res.casouCom) != VacinaSearchEngine.normalizar(res.item.sigla.orEmpty())
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clickable { onAbrirVacina(res.item.slug) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = res.item.nome,
                                            style = VacinAiType.ProBase.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (mostrarMatch) {
                                            Text(
                                                text = "Corresponde a “${res.casouCom}”",
                                                style = VacinAiType.ProCaption,
                                                color = colors.inkSoft,
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (!res.item.sigla.isNullOrBlank()) {
                                            Text(
                                                text = res.item.sigla,
                                                style = VacinAiType.ProXsMono,
                                                color = colors.blue,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(VacinAiRadii.Chip))
                                                    .background(colors.blueTint)
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                            )
                                        }
                                        VacinAiIcon(IconeUi.AVANCAR, tint = colors.inkSoft, tamanho = 16.dp)
                                    }
                                }
                                if (idx < resultados.lastIndex) {
                                    HorizontalDivider(color = colors.line)
                                }
                            }
                        }
                    }
                }
            }

            // Assistente: Perguntar ao manual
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
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.blueTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            VacinAiIcon(IconeUi.CHAT_MANUAL, tint = colors.blue, tamanho = 18.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Perguntar ao manual",
                                style = VacinAiType.ProLg,
                                color = colors.ink,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = "Respostas fundamentadas com seção e página",
                                style = VacinAiType.ProCaption,
                                color = colors.inkSoft,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = perguntaLivre,
                        onValueChange = { if (it.length <= 500) perguntaLivre = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(VacinAiRadii.Control),
                        placeholder = {
                            Text(
                                text = "Ex.: Posso aplicar tríplice viral e febre amarela juntas?",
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

                    // Sugestões rápidas de 1 toque
                    if (perguntaLivre.isEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(SUGESTOES_PERGUNTA) { (rotulo, pergunta) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VacinAiRadii.Pill))
                                        .background(colors.surfaceSubtle)
                                        .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Pill))
                                        .clickable { onPerguntar(pergunta) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = rotulo,
                                        style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.Medium),
                                        color = colors.inkSoft,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                val q = perguntaLivre.trim()
                                if (q.isNotEmpty()) onPerguntar(q)
                            },
                            enabled = perguntaLivre.trim().isNotEmpty(),
                            shape = RoundedCornerShape(VacinAiRadii.Control),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.blue,
                                contentColor = colors.onBlue,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp),
                        ) {
                            Text("Consultar manual", style = VacinAiType.ProLabel)
                        }
                        if (perguntaLivre.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { perguntaLivre = "" },
                                shape = RoundedCornerShape(VacinAiRadii.Control),
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                            ) {
                                Text("Limpar", style = VacinAiType.ProLabel, color = colors.inkSoft)
                            }
                        }
                    }
                }
            }

            // Diretório de vacinas com filtros por público (sem duplicação)
            if (!temTermo) {
                if (carregando) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.blue,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Carregando fichas do manual…",
                                style = VacinAiType.ProSm,
                                color = colors.inkSoft,
                            )
                        }
                    }
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Fichas de vacinas",
                                    style = VacinAiType.ProLg,
                                    color = colors.ink,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    text = "${vacinasFiltradas.size} vacinas",
                                    style = VacinAiType.ProCaption.copy(fontWeight = FontWeight.Medium),
                                    color = colors.inkSoft,
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                item {
                                    FiltroPublicoChip(
                                        rotulo = "Todas",
                                        selecionado = filtroPublico == null,
                                        onClick = { publicoSelecionado = null },
                                    )
                                }
                                items(Publico.entries) { publico ->
                                    FiltroPublicoChip(
                                        rotulo = publico.rotulo,
                                        selecionado = filtroPublico == publico,
                                        onClick = { publicoSelecionado = publico.name },
                                    )
                                }
                            }
                        }
                    }

                    items(vacinasFiltradas, key = { it.slug }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clip(RoundedCornerShape(VacinAiRadii.Sheet))
                                .background(colors.surface)
                                .border(1.dp, colors.line, RoundedCornerShape(VacinAiRadii.Sheet))
                                .clickable { onAbrirVacina(item.slug) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = item.nome,
                                    style = VacinAiType.ProBase.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.publicos.isNotEmpty()) {
                                    Text(
                                        text = item.publicos.joinToString(" · ") { it.rotulo },
                                        style = VacinAiType.ProCaption,
                                        color = colors.inkSoft,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!item.sigla.isNullOrBlank()) {
                                    Text(
                                        text = item.sigla,
                                        style = VacinAiType.ProXsMono,
                                        color = colors.blue,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(VacinAiRadii.Chip))
                                            .background(colors.blueTint)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                VacinAiIcon(IconeUi.AVANCAR, tint = colors.inkSoft, tamanho = 16.dp)
                            }
                        }
                    }
                }
            }

            // Rodapé obrigatório (design system §1)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = colors.line)
                    Text(
                        text = "VacinAI — projeto de hackathon, sem vínculo com o Ministério da Saúde. Fonte: Manual de Normas e Procedimentos para Vacinação, 2ª ed. rev., 2024.",
                        style = VacinAiType.ProCaption,
                        color = colors.inkSoft,
                    )
                }
            }
        }
    }
}

@Composable
private fun FiltroPublicoChip(
    rotulo: String,
    selecionado: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalVacinAiColors.current
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(VacinAiRadii.Pill))
            .background(if (selecionado) colors.blue else colors.surface)
            .border(
                1.dp,
                if (selecionado) colors.blue else colors.line,
                RoundedCornerShape(VacinAiRadii.Pill),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rotulo,
            style = VacinAiType.ProSm.copy(
                fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selecionado) colors.onBlue else colors.inkSoft,
        )
    }
}
