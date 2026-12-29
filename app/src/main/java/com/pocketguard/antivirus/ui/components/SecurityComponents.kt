package com.pocketguard.antivirus.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketguard.antivirus.model.Finding
import com.pocketguard.antivirus.model.ScanProgress
import com.pocketguard.antivirus.model.Severity
import com.pocketguard.antivirus.ui.theme.PgColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Frosted obsidian card with a subtle specular highlight border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = PgColors.Border,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PgColors.CardSheen)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.10f),
                        borderColor.copy(alpha = 0.55f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * High-resolution faceted prism-shield brand mark for headers.
 */
@Composable
fun PrismLogoMark(modifier: Modifier = Modifier.size(34.dp)) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(PgColors.Emerald.copy(alpha = 0.65f), PgColors.Violet.copy(alpha = 0.5f))
                ),
                shape = shape
            )
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.pocketguard.antivirus.R.drawable.ic_prysm_logo),
            contentDescription = "Prysm APK Guard Logo",
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}

/**
 * Animated radar/prism shield gauge used as the centerpiece of the Shield dashboard.
 */
@Composable
fun PrismOrbGauge(
    statusColor: Color,
    isScanning: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier.size(168.dp)
) {
    val animatedColor by animateColorAsState(
        targetValue = statusColor,
        animationSpec = tween(500),
        label = "orbColor"
    )
    val transition = rememberInfiniteTransition(label = "prismOrb")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1800 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbRotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 900 else 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedColor.copy(alpha = 0.28f * pulse),
                        animatedColor.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Subtle degree tick ring
            val tickOuter = radius * 0.92f
            val tickInner = radius * 0.85f
            for (i in 0 until 36) {
                val angleRad = Math.toRadians((i * 10).toDouble())
                val start = Offset(
                    center.x + (tickInner * cos(angleRad)).toFloat(),
                    center.y + (tickInner * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuter * cos(angleRad)).toFloat(),
                    center.y + (tickOuter * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = animatedColor.copy(alpha = if (i % 3 == 0) 0.42f else 0.14f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 3 == 0) 2.2f else 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // Track ring
            val ringRadius = radius * 0.72f
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 7.dp.toPx())
            )

            // Luminous sweeping arc
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        PgColors.Sky.copy(alpha = 0.65f),
                        animatedColor
                    ),
                    center = center
                ),
                startAngle = rotation,
                sweepAngle = if (isScanning) 140f else 220f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )

            // Inner glass disc
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        animatedColor.copy(alpha = 0.22f),
                        PgColors.Surface.copy(alpha = 0.92f)
                    ),
                    startY = center.y - radius * 0.52f,
                    endY = center.y + radius * 0.52f
                ),
                radius = radius * 0.54f,
                center = center
            )
            drawCircle(
                color = animatedColor.copy(alpha = 0.45f),
                radius = radius * 0.54f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = animatedColor,
            modifier = Modifier.size(48.dp)
        )
    }
}

/**
 * Compact circular risk arc gauge for detail bottom sheets.
 */
@Composable
fun RiskArcIndicator(
    score: Int,
    severity: Severity,
    modifier: Modifier = Modifier.size(72.dp)
) {
    val accent = PgColors.forSeverity(severity)
    val animatedSweep by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "riskSweep"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = animatedSweep.coerceAtLeast(8f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = "RISK",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = PgColors.TextMuted,
                letterSpacing = 0.8.sp
            )
        }
    }
}

/**
 * Compact live status pill with a glowing dot.
 */
@Composable
fun StatusPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(accent, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Modern luminous gradient primary call-to-action button.
 */
@Composable
fun GradientActionButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean = true,
    brush: Brush = PgColors.PrismGradient,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(
                brush = if (enabled) brush else Brush.linearGradient(listOf(PgColors.SurfaceElevated, PgColors.SurfaceElevated))
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Color(0xFF02211A) else PgColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) Color(0xFF02211A) else PgColors.TextMuted
            )
        }
    }
}

@Composable
fun SeverityBadge(severity: Severity, modifier: Modifier = Modifier) {
    val fg = PgColors.forSeverity(severity)
    val bg = PgColors.softForSeverity(severity)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.40f))
    ) {
        Text(
            text = severity.label.uppercase(Locale.US),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RiskMeterBar(score: Int, severity: Severity, modifier: Modifier = Modifier) {
    val color = PgColors.forSeverity(severity)
    val animatedProgress by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "riskProgress"
    )
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Risk Score",
                style = MaterialTheme.typography.labelMedium,
                color = PgColors.TextSecondary
            )
            Text(
                text = "$score / 100",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(PgColors.Background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(listOf(color.copy(alpha = 0.75f), color))
                    )
            )
        }
    }
}

@Composable
fun ScanProgressCard(
    progress: ScanProgress,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColor = PgColors.Emerald.copy(alpha = 0.5f),
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = progress.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = progress.currentItem.ifBlank { "Working..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.textButtonColors(contentColor = PgColors.Coral)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stop", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(PgColors.Background)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (progress.totalCount > 0) progress.fraction.coerceAtLeast(0.04f) else 0.45f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(PgColors.PrismGradient)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (progress.totalCount > 0) {
                        "${progress.scannedCount} / ${progress.totalCount} items"
                    } else {
                        "Preparing scan..."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PgColors.TextSecondary
                )
                Text(
                    text = "${progress.threatsFound} threat(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (progress.threatsFound > 0) PgColors.Coral else PgColors.Emerald,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun FindingDetailCard(finding: Finding) {
    val fg = PgColors.forSeverity(finding.severity)
    val bg = PgColors.softForSeverity(finding.severity)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PgColors.BackgroundAlt,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(bg, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (finding.severity == Severity.CLEAN) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = finding.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PgColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = fg.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "+${finding.scoreImpact}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = finding.category.label.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = finding.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun BannerAlert(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PgColors.SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(PgColors.Emerald, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = PgColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = PgColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unitIdx = 0
    while (value >= 1024 && unitIdx < units.lastIndex) {
        value /= 1024
        unitIdx++
    }
    return if (unitIdx == 0) "$bytes B" else String.format(Locale.US, "%.1f %s", value, units[unitIdx])
}

fun formatTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0L) return "Never synced"
    val fmt = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault())
    return fmt.format(Date(millis))
}
