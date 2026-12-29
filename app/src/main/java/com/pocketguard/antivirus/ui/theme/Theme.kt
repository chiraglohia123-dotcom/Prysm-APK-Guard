package com.pocketguard.antivirus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.pocketguard.antivirus.model.Severity

object PgColors {
    val Background = Color(0xFF0A101D)
    val Surface = Color(0xFF111A2B)
    val SurfaceElevated = Color(0xFF18243A)
    val Border = Color(0xFF23324D)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val Emerald = Color(0xFF10B981)
    val EmeraldSoft = Color(0xFF0B2E26)
    val Sky = Color(0xFF38BDF8)
    val SkySoft = Color(0xFF0F2940)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0xFF33260B)
    val Coral = Color(0xFFEF4444)
    val CoralSoft = Color(0xFF351317)
    val Crimson = Color(0xFFDC2626)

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

private val PocketGuardDarkScheme = darkColorScheme(
    primary = PgColors.Emerald,
    onPrimary = Color(0xFF032319),
    primaryContainer = PgColors.EmeraldSoft,
    onPrimaryContainer = PgColors.Emerald,
    secondary = PgColors.Sky,
    onSecondary = Color(0xFF042031),
    secondaryContainer = PgColors.SkySoft,
    onSecondaryContainer = PgColors.Sky,
    tertiary = PgColors.Amber,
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
        content = content
    )
}
