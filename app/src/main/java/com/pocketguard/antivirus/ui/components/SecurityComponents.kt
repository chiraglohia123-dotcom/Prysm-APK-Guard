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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketguard.antivirus.R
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
 * Void-obsidian backdrop with subtle holographic cyber grid and corner nebula glow.
 */
@Composable
fun FuturisticBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PgColors.Background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle cyan aura top-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PgColors.Sky.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.08f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.18f, size.height * 0.08f),
                radius = size.width * 0.72f
            )
            // Subtle violet aura right-middle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PgColors.Violet.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.42f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.92f, size.height * 0.42f),
                radius = size.width * 0.65f
            )
            // Subtle mint aura bottom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PgColors.Emerald.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(size.width * 0.35f, size.height * 0.96f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.35f, size.height * 0.96f),
                radius = size.width * 0.7f
            )
            // Faint cyber-grid overlay
            val step = 36.dp.toPx()
            val gridColor = Color(0xFF00F0FF).copy(alpha = 0.035f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }
        content()
    }
}

/**
 * Frosted glass card with holographic gradient border and optional HUD corner reticle brackets.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = PgColors.Border,
    cornerRadius: Dp = 20.dp,
    showHudCorners: Boolean = false,
    cornerAccent: Color = PgColors.Sky,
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
                        if (showHudCorners) cornerAccent.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.11f),
                        borderColor.copy(alpha = 0.50f)
                    )
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                if (showHudCorners) {
                    val len = 14.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val pad = 8.dp.toPx()
                    val c = cornerAccent.copy(alpha = 0.75f)
                    // Top-left bracket
                    drawLine(c, Offset(pad, pad), Offset(pad + len, pad), stroke, StrokeCap.Round)
                    drawLine(c, Offset(pad, pad), Offset(pad, pad + len), stroke, StrokeCap.Round)
                    // Top-right bracket
                    drawLine(c, Offset(size.width - pad - len, pad), Offset(size.width - pad, pad), stroke, StrokeCap.Round)
                    drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), stroke, StrokeCap.Round)
                    // Bottom-left bracket
                    drawLine(c, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), stroke, StrokeCap.Round)
                    drawLine(c, Offset(pad, size.height - pad - len), Offset(pad, size.height - pad), stroke, StrokeCap.Round)
                    // Bottom-right bracket
                    drawLine(c, Offset(size.width - pad - len, size.height - pad), Offset(size.width - pad, size.height - pad), stroke, StrokeCap.Round)
                    drawLine(c, Offset(size.width - pad, size.height - pad - len), Offset(size.width - pad, size.height - pad), stroke, StrokeCap.Round)
                }
            },
        content = content
    )
}

/**
 * High-resolution holographic prism-shield brand mark.
 */
@Composable
fun PrismLogoMark(modifier: Modifier = Modifier.size(38.dp)) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 1.2.dp,
                brush = PgColors.PrismTriGradient,
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_prysm_logo),
            contentDescription = "Prysm APK Guard Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}

/**
 * Dual counter-rotating futuristic gyroscope radar shield centerpiece.
 */
@Composable
fun PrismOrbGauge(
    statusColor: Color,
    isScanning: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier.size(172.dp)
) {
    val animatedColor by animateColorAsState(
        targetValue = statusColor,
        animationSpec = tween(500),
        label = "orbColor"
    )
    val transition = rememberInfiniteTransition(label = "prismHudOrb")
    val outerRot by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1900 else 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outerRot"
    )
    val innerRot by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1400 else 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "innerRot"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 800 else 2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Ambient plasma aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedColor.copy(alpha = 0.30f * pulse),
                        PgColors.Violet.copy(alpha = 0.08f * pulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Degree compass ticks
            val tickOuter = radius * 0.96f
            val tickInner = radius * 0.89f
            for (i in 0 until 48) {
                val angleRad = Math.toRadians((i * 7.5).toDouble())
                val major = i % 4 == 0
                val start = Offset(
                    center.x + (tickInner * cos(angleRad)).toFloat(),
                    center.y + (tickInner * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuter * cos(angleRad)).toFloat(),
                    center.y + (tickOuter * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = if (major) animatedColor.copy(alpha = 0.55f) else PgColors.Sky.copy(alpha = 0.16f),
                    start = start,
                    end = end,
                    strokeWidth = if (major) 2.2f else 1.1f,
                    cap = StrokeCap.Round
                )
            }

            // Outer segmented gyroscope ring
            val outerR = radius * 0.80f
            val outerSize = Size(outerR * 2f, outerR * 2f)
            val outerTL = Offset(center.x - outerR, center.y - outerR)
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = outerR,
                center = center,
                style = Stroke(width = 5.5.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, PgColors.Sky, animatedColor),
                    center = center
                ),
                startAngle = outerRot,
                sweepAngle = if (isScanning) 145f else 230f,
                useCenter = false,
                topLeft = outerTL,
                size = outerSize,
                style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Counter-rotating inner neon violet/cyan HUD arcs
            val innerR = radius * 0.65f
            val innerSize = Size(innerR * 2f, innerR * 2f)
            val innerTL = Offset(center.x - innerR, center.y - innerR)
            for (seg in listOf(0f, 120f, 240f)) {
                drawArc(
                    color = if (seg == 120f) PgColors.Violet.copy(alpha = 0.72f) else PgColors.Sky.copy(alpha = 0.52f),
                    startAngle = innerRot + seg,
                    sweepAngle = 62f,
                    useCenter = false,
                    topLeft = innerTL,
                    size = innerSize,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Core glass disc
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(
                        animatedColor.copy(alpha = 0.24f),
                        Color(0xFF070F20).copy(alpha = 0.94f)
                    ),
                    startY = center.y - radius * 0.50f,
                    endY = center.y + radius * 0.50f
                ),
                radius = radius * 0.50f,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(animatedColor.copy(alpha = 0.65f), PgColors.Violet.copy(alpha = 0.35f))
                ),
                radius = radius * 0.50f,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = animatedColor,
            modifier = Modifier.size(46.dp)
        )
    }
}

/**
 * Circular holographic telemetry gauge for RAM, Storage, or Device Security Score.
 */
@Composable
fun MiniTelemetryGauge(
    fraction: Float,
    valueText: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 74.dp
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (fraction.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "telemetrySweep"
    )
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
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
                    brush = Brush.linearGradient(listOf(accent, PgColors.Sky)),
                    startAngle = -90f,
                    sweepAngle = animatedSweep.coerceAtLeast(10f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = PgColors.TextPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = PgColors.TextSecondary
        )
    }
}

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

@Composable
fun StatusPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.13f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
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
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.28f) else PgColors.Border,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Color(0xFF011B19) else PgColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) Color(0xFF011B19) else PgColors.TextMuted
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
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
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
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)))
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
        borderColor = PgColors.Sky.copy(alpha = 0.55f),
        cornerRadius = 18.dp,
        showHudCorners = true,
        cornerAccent = PgColors.Sky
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
                        color = PgColors.Sky,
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
                        .background(PgColors.PrismTriGradient)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (progress.totalCount > 0) {
                        "${progress.scannedCount} / ${progress.totalCount} files"
                    } else {
                        "Indexing volumes..."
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
        border = BorderStroke(1.dp, fg.copy(alpha = 0.30f))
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
        border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.40f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(PgColors.Sky, CircleShape)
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
