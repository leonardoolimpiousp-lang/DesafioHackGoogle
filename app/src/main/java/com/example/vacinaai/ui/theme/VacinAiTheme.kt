package com.example.vacinaai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class VacinAiColors(
    val bg: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val ink: Color,
    val inkSoft: Color,
    val line: Color,
    val lineStrong: Color,
    val blue: Color,
    val onBlue: Color,
    val blueTint: Color,
    val green: Color,
    val greenTint: Color,
    val amber: Color,
    val amberTint: Color,
    val red: Color,
    val redTint: Color,
    val patientBg: Color,
    val patientSurface: Color,
    val patientInk: Color,
    val isDark: Boolean,
)

val LightVacinAiColors = VacinAiColors(
    bg = Color(0xFFF3F6F9),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEDF2F6),
    ink = Color(0xFF102A3A),
    inkSoft = Color(0xFF4A6273),
    line = Color(0xFFDCE4EA),
    lineStrong = Color(0xFF8C9FAB),
    blue = Color(0xFF0A5BA8),
    onBlue = Color(0xFFFFFFFF),
    blueTint = Color(0xFFE8F2FC),
    green = Color(0xFF1B6E44),
    greenTint = Color(0xFFE4F4EB),
    amber = Color(0xFF855600),
    amberTint = Color(0xFFFFF5D9),
    red = Color(0xFFB32020),
    redTint = Color(0xFFFDECEB),
    patientBg = Color(0xFFF7FAFC),
    patientSurface = Color(0xFFFFFFFF),
    patientInk = Color(0xFF0B1F2B),
    isDark = false,
)

val DarkVacinAiColors = VacinAiColors(
    bg = Color(0xFF0C151C),
    surface = Color(0xFF13222C),
    surfaceSubtle = Color(0xFF1A2D3A),
    ink = Color(0xFFEAF1F5),
    inkSoft = Color(0xFFA6BAC7),
    line = Color(0xFF253744),
    lineStrong = Color(0xFF6B8494),
    blue = Color(0xFF7DB8F0),
    onBlue = Color(0xFF0C151C),
    blueTint = Color(0xFF16324A),
    green = Color(0xFF7FD3A3),
    greenTint = Color(0xFF123326),
    amber = Color(0xFFF2C14E),
    amberTint = Color(0xFF382A08),
    red = Color(0xFFFF9A90),
    redTint = Color(0xFF3B1816),
    patientBg = Color(0xFF0A141B),
    patientSurface = Color(0xFF12212B),
    patientInk = Color(0xFFF2F7FA),
    isDark = true,
)

val LocalVacinAiColors = staticCompositionLocalOf { LightVacinAiColors }

object VacinAiRadii {
    val Control = 10.dp
    val Sheet = 14.dp
    val Chip = 8.dp
    val Pill = 999.dp
    val Stamp = 4.dp
}

/**
 * Escala tipográfica equilibrada para Android mobile:
 * hierarquia clara, leitura confortável e excelente aproveitamento de tela.
 */
object VacinAiType {
    val Sans = FontFamily.SansSerif
    val Mono = FontFamily.Monospace

    // Modo Profissional
    val ProXsMono = TextStyle(
        fontFamily = Mono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum",
    )
    val ProCaption = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum",
    )
    val ProSm = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum",
    )
    val ProLabel = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    )
    val ProBase = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
        fontFeatureSettings = "tnum",
    )
    val ProLg = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        fontFeatureSettings = "tnum",
    )
    val ProXl = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
    )
    val Pro2Xl = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    )

    // Modo Paciente (AAA, mais legível e acolhedor que o modo profissional, sem estourar a tela)
    val PatientSm = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum",
    )
    val PatientBase = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
    )
    val PatientLg = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 17.5.sp,
        lineHeight = 23.sp,
        fontFeatureSettings = "tnum",
    )
    val PatientXl = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
    )
}

@Composable
fun VacinAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkVacinAiColors else LightVacinAiColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.blue,
            onPrimary = palette.onBlue,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.blueTint,
            onSurfaceVariant = palette.inkSoft,
            outline = palette.lineStrong,
            outlineVariant = palette.line,
            error = palette.red,
            errorContainer = palette.redTint,
        )
    } else {
        lightColorScheme(
            primary = palette.blue,
            onPrimary = palette.onBlue,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.blueTint,
            onSurfaceVariant = palette.inkSoft,
            outline = palette.lineStrong,
            outlineVariant = palette.line,
            error = palette.red,
            errorContainer = palette.redTint,
        )
    }

    val typography = Typography(
        headlineLarge = VacinAiType.Pro2Xl,
        headlineMedium = VacinAiType.ProXl,
        titleLarge = VacinAiType.ProLg,
        titleMedium = VacinAiType.ProLabel,
        bodyLarge = VacinAiType.ProBase,
        bodyMedium = VacinAiType.ProSm,
        bodySmall = VacinAiType.ProCaption,
        labelLarge = VacinAiType.ProLabel,
    )

    CompositionLocalProvider(LocalVacinAiColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            content = content,
        )
    }
}
