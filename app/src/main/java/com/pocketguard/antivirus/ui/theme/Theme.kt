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
    // Obsidian Midnight depth hierarchy
    val Background = Color(0xFF060913)
    val BackgroundAlt = Color(0xFF0A1122)
    val Surface = Color(0xFF0F172A)
    val SurfaceElevated = Color(0xFF162038)
    val SurfaceGlass = Color(0xCC111A30)
    val Border = Color(0xFF233252)
    val BorderHighlight = Color(0x28FFFFFF)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFA3B3CA)
    val TextMuted = Color(0xFF6B7D99)

    // Luminous Prism accent system
    val Emerald = Color(0xFF00E5B0)
    val EmeraldSoft = Color(0xFF062925)
    val Sky = Color(0xFF38BDF8)
    val SkySoft = Color(0xFF0B253B)
    val Violet = Color(0xFF8B5CF6)
    val VioletSoft = Color(0xFF1F163B)
    val Amber = Color(0xFFFBBF24)
    val AmberSoft = Color(0xFF332609)
    val Coral = Color(0xFFFF4D6D)
    val CoralSoft = Color(0xFF38111D)
    val Crimson = Color(0xFFF43F5E)

    val PrismGradient = Brush.linearGradient(listOf(Emerald, Sky))
    val PrismTriGradient = Brush.linearGradient(listOf(Emerald, Sky, Violet))
    val CardSheen = Brush.verticalGradient(listOf(Color(0xFF16223C), Color(0xFF0D1527)))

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
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

private val PocketGuardDarkScheme = darkColorScheme(
    primary = PgColors.Emerald,
    onPrimary = Color(0xFF02211A),
    primaryContainer = PgColors.EmeraldSoft,
    onPrimaryContainer = PgColors.Emerald,
    secondary = PgColors.Sky,
    onSecondary = Color(0xFF042031),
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
