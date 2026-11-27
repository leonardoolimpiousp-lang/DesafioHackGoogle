package com.example.vacinaai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vacinaai.domain.model.PictogramaId

/**
 * Biblioteca fechada de 14 pictogramas do Modo Paciente (design system §4).
 */
@Composable
fun PictogramaIcon(
    id: PictogramaId,
    color: Color,
    modifier: Modifier = Modifier,
    tamanho: Dp = 44.dp,
    decorativo: Boolean = false,
) {
    val semMod = if (decorativo) {
        modifier.clearAndSetSemantics {}
    } else {
        modifier.clearAndSetSemantics {
            role = Role.Image
            contentDescription = id.textoAlternativo
        }
    }

    Canvas(modifier = semMod.size(tamanho)) {
        val s = size.minDimension / 64f
        val stroke = Stroke(
            width = 2.6f * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        when (id) {
            PictogramaId.LOCAL_BRACO -> {
                drawBusto(color, s, stroke)
                drawCircle(color = color, radius = 3.5f * s, center = Offset(36f * s, 37f * s))
                drawLine(color, Offset(44f * s, 30f * s), Offset(52f * s, 25f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(46f * s, 37f * s), Offset(55f * s, 37f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(44f * s, 44f * s), Offset(52f * s, 49f * s), 2.5f * s, StrokeCap.Round)
            }
            PictogramaId.LOCAL_COXA -> {
                val p = Path().apply {
                    moveTo(18f * s, 6f * s)
                    cubicTo(16f * s, 14f * s, 16f * s, 24f * s, 19f * s, 32f * s)
                    cubicTo(21f * s, 37f * s, 22f * s, 41f * s, 22f * s, 46f * s)
                    lineTo(22f * s, 54f * s)
                    lineTo(42f * s, 54f * s)
                    cubicTo(45f * s, 54f * s, 45f * s, 48f * s, 42f * s, 48f * s)
                    lineTo(33f * s, 48f * s)
                    lineTo(33f * s, 44f * s)
                    cubicTo(33f * s, 39f * s, 35f * s, 35f * s, 37f * s, 30f * s)
                    cubicTo(40f * s, 22f * s, 40f * s, 14f * s, 38f * s, 6f * s)
                }
                drawPath(p, color, style = stroke)
                drawLine(color, Offset(20f * s, 30f * s), Offset(25f * s, 30f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(36f * s, 30f * s), Offset(32f * s, 30f * s), 2.5f * s, StrokeCap.Round)
                drawCircle(color = color, radius = 3.5f * s, center = Offset(28f * s, 17f * s))
            }
            PictogramaId.GOTA_ORAL -> {
                val gota = Path().apply {
                    moveTo(32f * s, 6f * s)
                    cubicTo(28f * s, 12f * s, 24f * s, 16f * s, 24f * s, 21f * s)
                    cubicTo(24f * s, 25.4f * s, 27.6f * s, 29f * s, 32f * s, 29f * s)
                    cubicTo(36.4f * s, 29f * s, 40f * s, 25.4f * s, 40f * s, 21f * s)
                    cubicTo(40f * s, 16f * s, 36f * s, 12f * s, 32f * s, 6f * s)
                    close()
                }
                drawPath(gota, color, style = stroke)
                val boca = Path().apply {
                    moveTo(12f * s, 44f * s)
                    cubicTo(18f * s, 38f * s, 46f * s, 38f * s, 52f * s, 44f * s)
                    cubicTo(46f * s, 53f * s, 18f * s, 53f * s, 12f * s, 44f * s)
                    close()
                }
                drawPath(boca, color, style = stroke)
                val linha = Path().apply {
                    moveTo(12f * s, 44f * s)
                    cubicTo(22f * s, 47f * s, 42f * s, 47f * s, 52f * s, 44f * s)
                }
                drawPath(linha, color, style = stroke)
            }
            PictogramaId.FEBRE -> {
                val corpo = Path().apply {
                    moveTo(26f * s, 39f * s)
                    lineTo(26f * s, 12f * s)
                    cubicTo(26f * s, 8.7f * s, 28.7f * s, 6f * s, 32f * s, 6f * s)
                    cubicTo(35.3f * s, 6f * s, 38f * s, 8.7f * s, 38f * s, 12f * s)
                    lineTo(38f * s, 39f * s)
                    cubicTo(43f * s, 42f * s, 44.5f * s, 48.5f * s, 41.5f * s, 53.5f * s)
                    cubicTo(38.5f * s, 58.5f * s, 32f * s, 60f * s, 27f * s, 57.5f * s)
                    cubicTo(21f * s, 54.5f * s, 19.5f * s, 45f * s, 26f * s, 39f * s)
                    close()
                }
                drawPath(corpo, color, style = stroke)
                drawLine(color, Offset(32f * s, 46f * s), Offset(32f * s, 22f * s), 5f * s, StrokeCap.Round)
                drawCircle(color, radius = 5f * s, center = Offset(32f * s, 48f * s))
                drawLine(color, Offset(44f * s, 14f * s), Offset(50f * s, 14f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(44f * s, 22f * s), Offset(50f * s, 22f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(44f * s, 30f * s), Offset(50f * s, 30f * s), 2.5f * s, StrokeCap.Round)
            }
            PictogramaId.DOR_LOCAL -> {
                drawBusto(color, s, stroke)
                drawCircle(color, radius = 3.5f * s, center = Offset(36f * s, 37f * s), style = stroke)
                val z1 = Path().apply {
                    moveTo(44f * s, 27f * s); lineTo(48f * s, 30f * s); lineTo(44f * s, 33f * s); lineTo(48f * s, 36f * s)
                }
                val z2 = Path().apply {
                    moveTo(47f * s, 40f * s); lineTo(51f * s, 43f * s); lineTo(47f * s, 46f * s); lineTo(51f * s, 49f * s)
                }
                drawPath(z1, color, style = stroke)
                drawPath(z2, color, style = stroke)
            }
            PictogramaId.INCHACO -> {
                val pele = Path().apply {
                    moveTo(4f * s, 46f * s)
                    cubicTo(16f * s, 46f * s, 18f * s, 32f * s, 32f * s, 32f * s)
                    cubicTo(46f * s, 32f * s, 48f * s, 46f * s, 60f * s, 46f * s)
                }
                drawPath(pele, color, style = stroke)
                drawCircle(
                    color = color,
                    radius = 16f * s,
                    center = Offset(32f * s, 38f * s),
                    style = Stroke(
                        width = 2.5f * s,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * s, 5f * s)),
                    ),
                )
                drawLine(color, Offset(4f * s, 54f * s), Offset(60f * s, 54f * s), 2.5f * s, StrokeCap.Round)
            }
            PictogramaId.ALARME -> {
                val tri = Path().apply {
                    moveTo(32f * s, 8f * s); lineTo(58f * s, 54f * s); lineTo(6f * s, 54f * s); close()
                }
                drawPath(tri, color, style = stroke)
                drawLine(color, Offset(32f * s, 24f * s), Offset(32f * s, 39f * s), 4f * s, StrokeCap.Round)
                drawCircle(color, radius = 2.6f * s, center = Offset(32f * s, 47f * s))
            }
            PictogramaId.FALTA_AR -> {
                val traq = Path().apply {
                    moveTo(32f * s, 6f * s); lineTo(32f * s, 28f * s); lineTo(26f * s, 34f * s)
                    moveTo(32f * s, 28f * s); lineTo(38f * s, 34f * s)
                }
                drawPath(traq, color, style = stroke)
                val esq = Path().apply {
                    moveTo(26f * s, 20f * s)
                    cubicTo(18f * s, 20f * s, 10f * s, 30f * s, 10f * s, 44f * s)
                    cubicTo(10f * s, 52f * s, 14f * s, 56f * s, 20f * s, 54f * s)
                    cubicTo(25f * s, 53f * s, 27f * s, 48f * s, 27f * s, 42f * s)
                    lineTo(27f * s, 20f * s)
                }
                val dir = Path().apply {
                    moveTo(38f * s, 20f * s)
                    cubicTo(46f * s, 20f * s, 54f * s, 30f * s, 54f * s, 44f * s)
                    cubicTo(54f * s, 52f * s, 50f * s, 56f * s, 44f * s, 54f * s)
                    cubicTo(39f * s, 53f * s, 37f * s, 48f * s, 37f * s, 42f * s)
                    lineTo(37f * s, 20f * s)
                }
                drawPath(esq, color, style = stroke)
                drawPath(dir, color, style = stroke)
            }
            PictogramaId.DESMAIO -> {
                drawCircle(color, radius = 6f * s, center = Offset(13f * s, 40f * s), style = stroke)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(22f * s, 36f * s),
                    size = Size(34f * s, 10f * s),
                    cornerRadius = CornerRadius(5f * s, 5f * s),
                    style = stroke,
                )
                drawLine(color, Offset(4f * s, 54f * s), Offset(60f * s, 54f * s), 2.5f * s, StrokeCap.Round)
                val onda1 = Path().apply {
                    moveTo(8f * s, 26f * s); cubicTo(10f * s, 22f * s, 16f * s, 22f * s, 18f * s, 26f * s)
                }
                val onda2 = Path().apply {
                    moveTo(18f * s, 20f * s); cubicTo(20f * s, 16f * s, 26f * s, 16f * s, 28f * s, 20f * s)
                }
                drawPath(onda1, color, style = stroke)
                drawPath(onda2, color, style = stroke)
            }
            PictogramaId.RETORNO -> {
                val casa = Path().apply {
                    moveTo(24f * s, 30f * s); lineTo(41f * s, 16f * s); lineTo(58f * s, 30f * s)
                    lineTo(58f * s, 54f * s); lineTo(24f * s, 54f * s); close()
                }
                drawPath(casa, color, style = stroke)
                drawLine(color, Offset(41f * s, 32f * s), Offset(41f * s, 44f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(35f * s, 38f * s), Offset(47f * s, 38f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(4f * s, 44f * s), Offset(18f * s, 44f * s), 2.5f * s, StrokeCap.Round)
                val seta = Path().apply {
                    moveTo(12f * s, 37f * s); lineTo(19f * s, 44f * s); lineTo(12f * s, 51f * s)
                }
                drawPath(seta, color, style = stroke)
            }
            PictogramaId.CALENDARIO -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(9f * s, 14f * s),
                    size = Size(46f * s, 42f * s),
                    cornerRadius = CornerRadius(4f * s, 4f * s),
                    style = stroke,
                )
                drawLine(color, Offset(9f * s, 26f * s), Offset(55f * s, 26f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(21f * s, 8f * s), Offset(21f * s, 20f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(43f * s, 8f * s), Offset(43f * s, 20f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(18f * s, 36f * s), Offset(22f * s, 36f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(30f * s, 36f * s), Offset(34f * s, 36f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(18f * s, 46f * s), Offset(22f * s, 46f * s), 2.5f * s, StrokeCap.Round)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(38f * s, 40f * s),
                    size = Size(10f * s, 10f * s),
                    cornerRadius = CornerRadius(2f * s, 2f * s),
                )
            }
            PictogramaId.GESTANTE -> {
                drawCircle(color, radius = 6f * s, center = Offset(30f * s, 11f * s), style = stroke)
                val costas = Path().apply {
                    moveTo(26f * s, 21f * s)
                    cubicTo(22f * s, 28f * s, 22f * s, 35f * s, 24f * s, 40f * s)
                    cubicTo(26f * s, 46f * s, 27f * s, 52f * s, 25f * s, 58f * s)
                }
                val barriga = Path().apply {
                    moveTo(34f * s, 21f * s)
                    cubicTo(36f * s, 26f * s, 36f * s, 29f * s, 38f * s, 31f * s)
                    cubicTo(48f * s, 35f * s, 48f * s, 47f * s, 38f * s, 49f * s)
                    cubicTo(36f * s, 52f * s, 36f * s, 55f * s, 36f * s, 58f * s)
                }
                drawPath(costas, color, style = stroke)
                drawPath(barriga, color, style = stroke)
                drawLine(color, Offset(27f * s, 28f * s), Offset(34f * s, 34f * s), 2.5f * s, StrokeCap.Round)
            }
            PictogramaId.ALERGIA -> {
                val mao = Path().apply {
                    moveTo(20f * s, 34f * s); lineTo(20f * s, 16f * s)
                    cubicTo(20f * s, 13f * s, 26f * s, 13f * s, 26f * s, 16f * s)
                    lineTo(26f * s, 30f * s)
                    moveTo(26f * s, 28f * s); lineTo(26f * s, 11f * s)
                    cubicTo(26f * s, 8f * s, 32f * s, 8f * s, 32f * s, 11f * s)
                    lineTo(32f * s, 28f * s)
                    moveTo(32f * s, 28f * s); lineTo(32f * s, 13f * s)
                    cubicTo(32f * s, 10f * s, 38f * s, 10f * s, 38f * s, 13f * s)
                    lineTo(38f * s, 30f * s)
                    moveTo(38f * s, 30f * s); lineTo(38f * s, 19f * s)
                    cubicTo(38f * s, 16f * s, 44f * s, 16f * s, 44f * s, 19f * s)
                    lineTo(44f * s, 38f * s)
                    cubicTo(44f * s, 49f * s, 37f * s, 56f * s, 29f * s, 56f * s)
                    lineTo(27f * s, 56f * s)
                    cubicTo(21f * s, 56f * s, 17f * s, 53f * s, 14f * s, 48f * s)
                    lineTo(8f * s, 38f * s)
                    cubicTo(6f * s, 35f * s, 11f * s, 32f * s, 13f * s, 35f * s)
                    lineTo(18f * s, 41f * s)
                }
                drawPath(mao, color, style = stroke)
                drawCircle(color, radius = 1.8f * s, center = Offset(27f * s, 42f * s))
                drawCircle(color, radius = 1.8f * s, center = Offset(35f * s, 38f * s))
                drawCircle(color, radius = 1.8f * s, center = Offset(33f * s, 47f * s))
            }
            PictogramaId.AGUARDAR -> {
                drawCircle(color, radius = 22f * s, center = Offset(32f * s, 36f * s), style = stroke)
                drawArc(
                    color = color.copy(alpha = 0.2f),
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = Offset(14f * s, 18f * s),
                    size = Size(36f * s, 36f * s),
                )
                drawLine(color, Offset(32f * s, 36f * s), Offset(32f * s, 20f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(32f * s, 36f * s), Offset(44f * s, 36f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(27f * s, 8f * s), Offset(37f * s, 8f * s), 2.5f * s, StrokeCap.Round)
                drawLine(color, Offset(32f * s, 8f * s), Offset(32f * s, 14f * s), 2.5f * s, StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawBusto(color: Color, s: Float, stroke: Stroke) {
    drawCircle(color = color, radius = 8f * s, center = Offset(24f * s, 15f * s), style = stroke)
    val tronco = Path().apply {
        moveTo(8f * s, 58f * s)
        lineTo(8f * s, 45f * s)
        cubicTo(8f * s, 35.6f * s, 15.2f * s, 29f * s, 24f * s, 29f * s)
        cubicTo(32.8f * s, 29f * s, 40f * s, 35.6f * s, 40f * s, 45f * s)
        lineTo(40f * s, 58f * s)
    }
    drawPath(tronco, color, style = stroke)
}

enum class IconeUi {
    VOLTAR,
    AVANCAR,
    BUSCA,
    ALERTA,
    LIVRO_DUVIDA,
    TELA_PACIENTE,
    VISTO,
    FECHAR,
    OUVIR,
    PAUSAR,
    SEM_CONEXAO,
    CALENDARIO,
    RELOGIO,
    TRACO,
    CIRCULO,
    ESCUDO_CRUZ,
    CHAT_MANUAL,
}

@Composable
fun VacinAiIcon(
    icone: IconeUi,
    tint: Color,
    modifier: Modifier = Modifier,
    tamanho: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(tamanho).clearAndSetSemantics {}) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (icone) {
            IconeUi.VOLTAR -> {
                val p = Path().apply { moveTo(15f * s, 5f * s); lineTo(8f * s, 12f * s); lineTo(15f * s, 19f * s) }
                drawPath(p, tint, style = stroke)
            }
            IconeUi.AVANCAR -> {
                val p = Path().apply { moveTo(9f * s, 6f * s); lineTo(15f * s, 12f * s); lineTo(9f * s, 18f * s) }
                drawPath(p, tint, style = stroke)
            }
            IconeUi.BUSCA -> {
                drawCircle(tint, radius = 6.5f * s, center = Offset(10.5f * s, 10.5f * s), style = stroke)
                drawLine(tint, Offset(15.5f * s, 15.5f * s), Offset(20f * s, 20f * s), 2.2f * s, StrokeCap.Round)
            }
            IconeUi.ALERTA -> {
                val tri = Path().apply { moveTo(12f * s, 3f * s); lineTo(21.5f * s, 20f * s); lineTo(2.5f * s, 20f * s); close() }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, Offset(12f * s, 9.5f * s), Offset(12f * s, 14f * s), 2.2f * s, StrokeCap.Round)
                drawCircle(tint, radius = 1.2f * s, center = Offset(12f * s, 17f * s))
            }
            IconeUi.LIVRO_DUVIDA -> {
                drawRoundRect(tint, Offset(4f * s, 3.5f * s), Size(16f * s, 17f * s), CornerRadius(2f * s, 2f * s), style = stroke)
                drawLine(tint, Offset(8f * s, 3.5f * s), Offset(8f * s, 20.5f * s), 2f * s, StrokeCap.Round)
                val q = Path().apply {
                    moveTo(11.5f * s, 9.5f * s)
                    cubicTo(11.5f * s, 7.5f * s, 16f * s, 7.5f * s, 16f * s, 10f * s)
                    cubicTo(16f * s, 11.5f * s, 13.8f * s, 12f * s, 13.8f * s, 13.5f * s)
                }
                drawPath(q, tint, style = stroke)
                drawCircle(tint, radius = 1.1f * s, center = Offset(13.8f * s, 16.5f * s))
            }
            IconeUi.TELA_PACIENTE -> {
                drawRoundRect(tint, Offset(3f * s, 4f * s), Size(18f * s, 13f * s), CornerRadius(2.5f * s, 2.5f * s), style = stroke)
                drawLine(tint, Offset(8f * s, 20f * s), Offset(16f * s, 20f * s), 2.2f * s, StrokeCap.Round)
                drawLine(tint, Offset(12f * s, 17f * s), Offset(12f * s, 20f * s), 2.2f * s, StrokeCap.Round)
            }
            IconeUi.VISTO -> {
                val p = Path().apply { moveTo(5f * s, 12.5f * s); lineTo(9.5f * s, 17f * s); lineTo(19f * s, 7.5f * s) }
                drawPath(p, tint, style = stroke)
            }
            IconeUi.FECHAR -> {
                drawLine(tint, Offset(6f * s, 6f * s), Offset(18f * s, 18f * s), 2.2f * s, StrokeCap.Round)
                drawLine(tint, Offset(18f * s, 6f * s), Offset(6f * s, 18f * s), 2.2f * s, StrokeCap.Round)
            }
            IconeUi.OUVIR -> {
                val spk = Path().apply {
                    moveTo(4f * s, 9.5f * s); lineTo(4f * s, 14.5f * s); lineTo(8f * s, 14.5f * s)
                    lineTo(13f * s, 19f * s); lineTo(13f * s, 5f * s); lineTo(8f * s, 9.5f * s); close()
                }
                drawPath(spk, tint, style = stroke)
                val w1 = Path().apply {
                    moveTo(16.5f * s, 8.5f * s); cubicTo(18.5f * s, 10.5f * s, 18.5f * s, 13.5f * s, 16.5f * s, 15.5f * s)
                }
                val w2 = Path().apply {
                    moveTo(19f * s, 6f * s); cubicTo(22f * s, 9.5f * s, 22f * s, 14.5f * s, 19f * s, 18f * s)
                }
                drawPath(w1, tint, style = stroke)
                drawPath(w2, tint, style = stroke)
            }
            IconeUi.PAUSAR -> {
                drawLine(tint, Offset(8f * s, 5f * s), Offset(8f * s, 19f * s), 2.6f * s, StrokeCap.Round)
                drawLine(tint, Offset(16f * s, 5f * s), Offset(16f * s, 19f * s), 2.6f * s, StrokeCap.Round)
            }
            IconeUi.SEM_CONEXAO -> {
                drawLine(tint, Offset(3f * s, 3f * s), Offset(21f * s, 21f * s), 2.2f * s, StrokeCap.Round)
                val a1 = Path().apply { moveTo(5f * s, 10f * s); cubicTo(9f * s, 6.5f * s, 15f * s, 6.5f * s, 19f * s, 10f * s) }
                val a2 = Path().apply { moveTo(8.5f * s, 14f * s); cubicTo(10.5f * s, 12f * s, 13.5f * s, 12f * s, 15.5f * s, 14f * s) }
                drawPath(a1, tint, style = stroke)
                drawPath(a2, tint, style = stroke)
                drawCircle(tint, radius = 1.4f * s, center = Offset(12f * s, 18f * s))
            }
            IconeUi.CALENDARIO -> {
                drawRoundRect(tint, Offset(4f * s, 5f * s), Size(16f * s, 15f * s), CornerRadius(2.5f * s, 2.5f * s), style = stroke)
                drawLine(tint, Offset(4f * s, 10f * s), Offset(20f * s, 10f * s), 2f * s, StrokeCap.Round)
                drawLine(tint, Offset(9f * s, 3f * s), Offset(9f * s, 7f * s), 2f * s, StrokeCap.Round)
                drawLine(tint, Offset(15f * s, 3f * s), Offset(15f * s, 7f * s), 2f * s, StrokeCap.Round)
            }
            IconeUi.RELOGIO -> {
                drawCircle(tint, radius = 8.5f * s, center = Offset(12f * s, 12f * s), style = stroke)
                drawLine(tint, Offset(12f * s, 7.5f * s), Offset(12f * s, 12f * s), 2f * s, StrokeCap.Round)
                drawLine(tint, Offset(12f * s, 12f * s), Offset(15f * s, 14f * s), 2f * s, StrokeCap.Round)
            }
            IconeUi.TRACO -> {
                drawLine(tint, Offset(6f * s, 12f * s), Offset(18f * s, 12f * s), 2.2f * s, StrokeCap.Round)
            }
            IconeUi.CIRCULO -> {
                drawCircle(tint, radius = 6.5f * s, center = Offset(12f * s, 12f * s), style = stroke)
            }
            IconeUi.ESCUDO_CRUZ -> {
                val shield = Path().apply {
                    moveTo(12f * s, 2.8f * s)
                    lineTo(19.5f * s, 5.8f * s)
                    lineTo(19.5f * s, 11.8f * s)
                    cubicTo(19.5f * s, 16.5f * s, 16.2f * s, 19.7f * s, 12f * s, 21.2f * s)
                    cubicTo(7.8f * s, 19.7f * s, 4.5f * s, 16.5f * s, 4.5f * s, 11.8f * s)
                    lineTo(4.5f * s, 5.8f * s)
                    close()
                }
                drawPath(shield, tint, style = stroke)
                drawLine(tint, Offset(12f * s, 8.2f * s), Offset(12f * s, 15.4f * s), 2.2f * s, StrokeCap.Round)
                drawLine(tint, Offset(8.4f * s, 11.8f * s), Offset(15.6f * s, 11.8f * s), 2.2f * s, StrokeCap.Round)
            }
            IconeUi.CHAT_MANUAL -> {
                val bubble = Path().apply {
                    moveTo(4f * s, 6f * s)
                    cubicTo(4f * s, 4.8f * s, 4.8f * s, 4f * s, 6f * s, 4f * s)
                    lineTo(18f * s, 4f * s)
                    cubicTo(19.2f * s, 4f * s, 20f * s, 4.8f * s, 20f * s, 6f * s)
                    lineTo(20f * s, 15f * s)
                    cubicTo(20f * s, 16.2f * s, 19.2f * s, 17f * s, 18f * s, 17f * s)
                    lineTo(9.5f * s, 17f * s)
                    lineTo(5f * s, 20.5f * s)
                    lineTo(5f * s, 17f * s)
                    cubicTo(4.4f * s, 16.8f * s, 4f * s, 16f * s, 4f * s, 15f * s)
                    close()
                }
                drawPath(bubble, tint, style = stroke)
                drawLine(tint, Offset(8f * s, 9f * s), Offset(16f * s, 9f * s), 2f * s, StrokeCap.Round)
                drawLine(tint, Offset(8f * s, 12.8f * s), Offset(13.5f * s, 12.8f * s), 2f * s, StrokeCap.Round)
            }
        }
    }
}
