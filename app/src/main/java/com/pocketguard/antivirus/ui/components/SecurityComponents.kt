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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated Liquid Flow aurora backdrop with slowly drifting bioluminescent blobs
 * beneath translucent frosted glass cards.
 */
@Composable
fun FuturisticBackdrop(content: @Composable BoxScope.() -> Unit) {
    val flow = rememberInfiniteTransition(label = "liquidFlowBg")
    val drift by flow.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraDrift"
    )
    val breathe by flow.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(7500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auroraBreathe"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF050A18), Color(0xFF040916), Color(0xFF061124))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Liquid Blob 1: Aqua-Cyan drifting upper-left
            val c1 = Offset(w * (0.20f + 0.14f * cos(drift)), h * (0.14f + 0.06f * sin(drift)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PgColors.Sky.copy(alpha = 0.24f), Color.Transparent),
                    center = c1,
                    radius = w * 0.72f * breathe
                ),
                center = c1,
                radius = w * 0.72f * breathe
            )

            // Liquid Blob 2: Prism Lavender drifting mid-right
            val c2 = Offset(w * (0.84f + 0.12f * sin(drift * 0.8f)), h * (0.44f + 0.08f * cos(drift)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PgColors.Violet.copy(alpha = 0.22f), Color.Transparent),
                    center = c2,
                    radius = w * 0.68f
                ),
                center = c2,
                radius = w * 0.68f
            )

            // Liquid Blob 3: Bio-Mint drifting lower-center
            val c3 = Offset(w * (0.42f + 0.18f * cos(drift + 2.1f)), h * (0.82f + 0.07f * sin(drift + 1.2f)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PgColors.Emerald.copy(alpha = 0.20f), Color.Transparent),
                    center = c3,
                    radius = w * 0.76f * (2f - breathe * 0.9f)
                ),
                center = c3,
                radius = w * 0.76f * (2f - breathe * 0.9f)
            )

            // Subtle flowing ribbon wave across upper backdrop
            val wavePath = Path().apply {
                moveTo(0f, h * 0.28f)
                var x = 0f
                while (x <= w) {
                    val y = h * 0.28f + sin((x / w) * 2.5f * PI + drift).toFloat() * 34f
                    lineTo(x, y)
                    x += 20f
                }
            }
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        PgColors.Sky.copy(alpha = 0.12f),
                        PgColors.Violet.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        content()
    }
}

/**
 * Translucent Liquid Glass card with soft curved specular rim highlight.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = PgColors.Border,
    cornerRadius: Dp = 26.dp,
    showHudCorners: Boolean = false,
    cornerAccent: Color = PgColors.Sky,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x2AFFFFFF),
                        Color(0x161E355E),
                        Color(0x66081124)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (showHudCorners) cornerAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.30f),
                        borderColor.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * High-resolution holographic prism-shield logo mark framed inside a glossy rounded glass tile.
 */
@Composable
fun PrismLogoMark(modifier: Modifier = Modifier.size(40.dp)) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 1.3.dp,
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
 * Animated Liquid Flow Energy Sphere with dual sloshing sine waves,
 * translucent glass specular highlight, and breathing aura ring.
 */
@Composable
fun PrismOrbGauge(
    statusColor: Color,
    isScanning: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier.size(174.dp)
) {
    val animatedColor by animateColorAsState(
        targetValue = statusColor,
        animationSpec = tween(550),
        label = "liquidOrbColor"
    )
    val transition = rememberInfiniteTransition(label = "liquidOrb")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1600 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 2600 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 900 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Soft glowing liquid aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedColor.copy(alpha = 0.34f * pulse),
                        PgColors.Violet.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Fluid glowing outer halo arc
            val ringR = radius * 0.80f
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = ringR,
                center = center,
                style = Stroke(width = 4.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, PgColors.Violet, PgColors.Sky, animatedColor),
                    center = center
                ),
                startAngle = orbit,
                sweepAngle = if (isScanning) 190f else 260f,
                useCenter = false,
                topLeft = Offset(center.x - ringR, center.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Glass sphere with animated dual sine-wave liquid fill
            val sphereR = radius * 0.64f
            val spherePath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = center.x - sphereR,
                        top = center.y - sphereR,
                        right = center.x + sphereR,
                        bottom = center.y + sphereR
                    )
                )
            }
            clipPath(spherePath) {
                // Deep glass core base
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0A162E).copy(alpha = 0.85f), Color(0xFF060E20).copy(alpha = 0.96f)),
                        startY = center.y - sphereR,
                        endY = center.y + sphereR
                    )
                )

                val fillLevelY = center.y + (if (isScanning) -sphereR * 0.08f else sphereR * 0.06f)

                // Back liquid wave (lavender/cyan shimmer)
                val backWave = Path().apply {
                    moveTo(center.x - sphereR, center.y + sphereR)
                    var x = center.x - sphereR
                    while (x <= center.x + sphereR + 4f) {
                        val norm = (x - (center.x - sphereR)) / (sphereR * 2f)
                        val y = fillLevelY + sin(norm * 2f * PI + wavePhase + 1.8f).toFloat() * (if (isScanning) 11f else 7f)
                        lineTo(x, y)
                        x += 6f
                    }
                    lineTo(center.x + sphereR, center.y + sphereR)
                    close()
                }
                drawPath(
                    path = backWave,
                    brush = Brush.verticalGradient(
                        listOf(PgColors.Violet.copy(alpha = 0.42f), animatedColor.copy(alpha = 0.18f)),
                        startY = fillLevelY - 12f,
                        endY = center.y + sphereR
                    )
                )

                // Front liquid wave (primary glowing meniscus)
                val frontWave = Path().apply {
                    moveTo(center.x - sphereR, center.y + sphereR)
                    var x = center.x - sphereR
                    while (x <= center.x + sphereR + 4f) {
                        val norm = (x - (center.x - sphereR)) / (sphereR * 2f)
                        val y = fillLevelY + 5f + sin(norm * 2f * PI - wavePhase).toFloat() * (if (isScanning) 10f else 6f)
                        lineTo(x, y)
                        x += 6f
                    }
                    lineTo(center.x + sphereR, center.y + sphereR)
                    close()
                }
                drawPath(
                    path = frontWave,
                    brush = Brush.verticalGradient(
                        listOf(animatedColor.copy(alpha = 0.65f), PgColors.Sky.copy(alpha = 0.25f)),
                        startY = fillLevelY - 8f,
                        endY = center.y + sphereR
                    )
                )

                // Glossy top-glass reflection crescent
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.36f), Color.Transparent),
                        startY = center.y - sphereR,
                        endY = center.y - sphereR * 0.1f
                    ),
                    topLeft = Offset(center.x - sphereR * 0.66f, center.y - sphereR * 0.90f),
                    size = Size(sphereR * 1.32f, sphereR * 0.62f)
                )
            }

            // Crisp refractive glass rim
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.55f), animatedColor.copy(alpha = 0.35f), PgColors.Violet.copy(alpha = 0.35f))
                ),
                radius = sphereR,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(44.dp)
        )
    }
}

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
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "telemetrySweep"
    )
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 6.5.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = Color.White.copy(alpha = 0.10f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.linearGradient(listOf(accent, PgColors.Sky, PgColors.Violet)),
                    startAngle = -90f,
                    sweepAngle = animatedSweep.coerceAtLeast(12f),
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
                color = Color.White.copy(alpha = 0.10f),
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
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.30f), accent.copy(alpha = 0.55f))))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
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
 * Full-pill glossy Liquid Glass primary action button with upper specular sheen.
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
    val shape = RoundedCornerShape(999.dp)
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
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (enabled) {
            // Subtle glossy top-half liquid sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent))
                    )
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Color(0xFF021622) else PgColors.TextMuted,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) Color(0xFF021622) else PgColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            Text(text = "Risk Score", style = MaterialTheme.typography.labelMedium, color = PgColors.TextSecondary)
            Text(text = "$score / 100", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(9.dp)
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
        borderColor = PgColors.Sky.copy(alpha = 0.50f),
        cornerRadius = 24.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(progress.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = progress.currentItem.ifBlank { "Working..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.Sky,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onCancel, colors = ButtonDefaults.textButtonColors(contentColor = PgColors.Coral)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stop", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (progress.totalCount > 0) progress.fraction.coerceAtLeast(0.05f) else 0.45f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(PgColors.PrismTriGradient)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (progress.totalCount > 0) "${progress.scannedCount} / ${progress.totalCount} files" else "Indexing volumes...",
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
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.30f))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(bg, RoundedCornerShape(12.dp)),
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
                    Text(finding.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = PgColors.TextPrimary, modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(color = fg.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                        Text("+${finding.scoreImpact}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(finding.category.label.uppercase(Locale.US), style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.9f))
                Spacer(modifier = Modifier.height(4.dp))
                Text(finding.description, style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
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
        color = PgColors.SurfaceGlass,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.30f), PgColors.Sky.copy(alpha = 0.45f))))
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(7.dp).background(PgColors.Emerald, CircleShape))
            Spacer(Modifier.width(10.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = PgColors.TextPrimary, modifier = Modifier.weight(1f))
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = PgColors.TextSecondary, modifier = Modifier.size(16.dp))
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
