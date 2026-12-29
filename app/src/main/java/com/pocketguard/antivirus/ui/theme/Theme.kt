package com.pocketguard.antivirus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pocketguard.antivirus.model.Severity

object PgColors {
    // Void-Obsidian futuristic depth hierarchy
    val Background = Color(0xFF03060D)
    val BackgroundAlt = Color(0xFF070D1B)
    val Surface = Color(0xFF0B1222)
    val SurfaceElevated = Color(0xFF111B33)
    val SurfaceGlass = Color(0xD80A1224)
    val Border = Color(0xFF1D2D4E)
    val BorderHighlight = Color(0x3200F0FF)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFA0B4D0)
    val TextMuted = Color(0xFF647899)

    // Holographic Neon Prism accent system
    val Emerald = Color(0xFF00F5A8)
    val EmeraldSoft = Color(0xFF052A22)
    val Sky = Color(0xFF00F0FF)
    val SkySoft = Color(0xFF062738)
    val Violet = Color(0xFFA855F7)
    val VioletSoft = Color(0xFF21123B)
    val Amber = Color(0xFFFFB800)
    val AmberSoft = Color(0xFF332506)
    val Coral = Color(0xFFFF3366)
    val CoralSoft = Color(0xFF3A0E1E)
    val Crimson = Color(0xFFFF1744)

    val PrismGradient = Brush.linearGradient(listOf(Emerald, Sky))
    val PrismTriGradient = Brush.linearGradient(listOf(Emerald, Sky, Violet))
    val CardSheen = Brush.verticalGradient(listOf(Color(0xE8101B33), Color(0xE8080F1E)))

    fun forSeverity(severity: Severity): Color = when (severity) {
        Severity.CLEAN -> Emerald
        Severity.LOW -> Sky
        Severity.MEDIUM -> Amber
        Severity.HIGH -> Coral
        Severity.CRITICAL -> Crimson
    }

    fun softForSeverity(severity: Severity): Color = when (severity) {
        Severity.CLEAN -> EmeraldSoft
        Severity.LOW -> SkySoft
        Severity.MEDIUM -> AmberSoft
        Severity.HIGH, Severity.CRITICAL -> CoralSoft
    }
}

private val PrysmTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.05.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.75.sp
    )
)

private val PocketGuardDarkScheme = darkColorScheme(
    primary = PgColors.Emerald,
    onPrimary = Color(0xFF012219),
    primaryContainer = PgColors.EmeraldSoft,
    onPrimaryContainer = PgColors.Emerald,
    secondary = PgColors.Sky,
    onSecondary = Color(0xFF021E2A),
    secondaryContainer = PgColors.SkySoft,
    onSecondaryContainer = PgColors.Sky,
    tertiary = PgColors.Violet,
    background = PgColors.Background,
    onBackground = PgColors.TextPrimary,
    surface = PgColors.Surface,
    onSurface = PgColors.TextPrimary,
    surfaceVariant = PgColors.SurfaceElevated,
    onSurfaceVariant = PgColors.TextSecondary,
    outline = PgColors.Border,
    error = PgColors.Coral,
    onError = Color.White,
    errorContainer = PgColors.CoralSoft,
    onErrorContainer = PgColors.Coral
)

@Composable
fun PocketGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PocketGuardDarkScheme,
        typography = PrysmTypography,
        content = content
    )
}
