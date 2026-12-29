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
    // Deep ocean-indigo liquid canvas
    val Background = Color(0xFF040814)
    val BackgroundAlt = Color(0x660B162C)
    val Surface = Color(0xAA0E1B33)
    val SurfaceElevated = Color(0xCC162647)
    val SurfaceGlass = Color(0xB80A152B)
    val Border = Color(0x30A5F3FC)
    val BorderHighlight = Color(0x45FFFFFF)

    val TextPrimary = Color(0xFFF8FBFF)
    val TextSecondary = Color(0xFFB3C7E0)
    val TextMuted = Color(0xFF7189AB)

    // Luminous Liquid Flow palette
    val Emerald = Color(0xFF14F5B8)
    val EmeraldSoft = Color(0x2814F5B8)
    val Sky = Color(0xFF38F2FF)
    val SkySoft = Color(0x2838F2FF)
    val Violet = Color(0xFFB388FF)
    val VioletSoft = Color(0x28B388FF)
    val Amber = Color(0xFFFFC94A)
    val AmberSoft = Color(0x28FFC94A)
    val Coral = Color(0xFFFF5D8F)
    val CoralSoft = Color(0x2EFF5D8F)
    val Crimson = Color(0xFFFF3864)

    val PrismGradient = Brush.linearGradient(listOf(Emerald, Sky, Violet))
    val PrismTriGradient = Brush.linearGradient(listOf(Emerald, Sky, Violet))
    val CardSheen = Brush.verticalGradient(
        listOf(
            Color(0x28FFFFFF),
            Color(0x14223B66),
            Color(0x55081124)
        )
    )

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
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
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
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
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
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp
    )
)

private val PocketGuardDarkScheme = darkColorScheme(
    primary = PgColors.Emerald,
    onPrimary = Color(0xFF01241B),
    primaryContainer = PgColors.EmeraldSoft,
    onPrimaryContainer = PgColors.Emerald,
    secondary = PgColors.Sky,
    onSecondary = Color(0xFF021E29),
    secondaryContainer = PgColors.SkySoft,
    onSecondaryContainer = PgColors.Sky,
    tertiary = PgColors.Violet,
    background = PgColors.Background,
    onBackground = PgColors.TextPrimary,
    surface = Color(0xFF0C172D),
    onSurface = PgColors.TextPrimary,
    surfaceVariant = Color(0xFF132240),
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
