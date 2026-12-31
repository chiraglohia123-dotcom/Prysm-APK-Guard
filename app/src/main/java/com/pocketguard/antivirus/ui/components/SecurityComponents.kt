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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import kotlin.math.roundToInt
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
 * Animated high-resolution holographic Prysm shield logo mark framed inside a glossy
 * glass tile with a rotating iridescent border glow and sweeping prism sheen.
 */
@Composable
fun PrismLogoMark(modifier: Modifier = Modifier.size(40.dp)) {
    val shape = RoundedCornerShape(14.dp)
    val transition = rememberInfiniteTransition(label = "prismLogoMark")
    val rimAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logoRimAngle"
    )
    val sheen by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logoSheen"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoBreathe"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            }
            .clip(shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_prysm_logo),
            contentDescription = "Prysm APK Guard Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        // Diagonal crystal light sheen + rotating iridescent glass border
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val sx = w * sheen
            rotate(degrees = 24f, pivot = Offset(cx, cy)) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.28f),
                            PgColors.Sky.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        startX = sx - w * 0.28f,
                        endX = sx + w * 0.28f
                    ),
                    topLeft = Offset(sx - w * 0.28f, -h * 0.4f),
                    size = Size(w * 0.56f, h * 1.8f)
                )
            }
            val borderStroke = 1.6.dp.toPx()
            val cr = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            val rad = Math.toRadians(rimAngle.toDouble())
            val dx = cos(rad).toFloat() * w * 0.5f
            val dy = sin(rad).toFloat() * h * 0.5f
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(PgColors.Emerald, PgColors.Sky, PgColors.Violet, Color.White.copy(alpha = 0.78f)),
                    start = Offset(cx - dx, cy - dy),
                    end = Offset(cx + dx, cy + dy)
                ),
                topLeft = Offset(borderStroke / 2f, borderStroke / 2f),
                size = Size(w - borderStroke, h - borderStroke),
                cornerRadius = cr,
                style = Stroke(width = borderStroke)
            )
        }
    }
}

/**
 * Prysm Shield Logo Energy Core:
 * - Features the real high-res faceted Prysm shield & diamond crystal emblem
 *   floating above delicate counter-tilted orbital rings with glowing dots
 * - Displays scan progress DIRECTLY IN THE SHAPE OF THE LOGO:
 *   1) Rising iridescent liquid charge filling the clipped shield silhouette (0% -> 100%)
 *   2) Crisp neon perimeter trace sweeping clockwise around the exact shield contour (PathMeasure)
 *   3) Soft glowing lens dot riding the leading tip of the shield contour
 * - Shows a calm orbiting prism glint around the shield outline when idle
 */
@Composable
fun PrismOrbGauge(
    statusColor: Color,
    isScanning: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier.size(204.dp),
    progress: Float? = null,
    phaseLabel: String = "",
    onClick: (() -> Unit)? = null
) {
    val logoBitmap = ImageBitmap.imageResource(id = R.drawable.ic_prysm_logo)

    val isAlert = statusColor == PgColors.Coral || statusColor == PgColors.Crimson
    val isWarn = statusColor == PgColors.Amber

    val cPrimary = when {
        isAlert -> Color(0xFFFF5D8F)
        isWarn -> Color(0xFFFFC94A)
        else -> Color(0xFF38F2FF)
    }
    val cSecondary = when {
        isAlert -> Color(0xFFFF3864)
        isWarn -> Color(0xFFFB923C)
        else -> Color(0xFFA78BFA)
    }
    val cTertiary = when {
        isAlert -> Color(0xFFC084FC)
        isWarn -> Color(0xFF38F2FF)
        else -> Color(0xFF14F5B8)
    }

    val primaryAnim by animateColorAsState(targetValue = cPrimary, animationSpec = tween(500), label = "logoPrimary")
    val secondaryAnim by animateColorAsState(targetValue = cSecondary, animationSpec = tween(500), label = "logoSecondary")
    val tertiaryAnim by animateColorAsState(targetValue = cTertiary, animationSpec = tween(500), label = "logoTertiary")

    val clampedProgress = (progress ?: 0f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = if (isScanning) clampedProgress else 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "shieldProgress"
    )

    val transition = rememberInfiniteTransition(label = "prysmShieldCore")
    val tracePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1900 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shieldTracePhase"
    )
    val orbitPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 3200 else 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shieldOrbitPhase"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1600 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shieldWavePhase"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1400 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shieldBreathe"
    )

    val clickableModifier = if (onClick != null) {
        modifier.clip(RoundedCornerShape(42.dp)).clickable(onClick = onClick)
    } else {
        modifier
    }

    val logoScale = if (isScanning) 1.01f + (breathe - 1f) * 0.45f else 0.99f + (breathe - 1f) * 0.30f
    Box(
        modifier = clickableModifier.graphicsLayer {
            cameraDistance = 14f * density
            translationY = sin(wavePhase) * (if (isScanning) 4.5.dp.toPx() else 3.dp.toPx())
            rotationY = sin(orbitPhase) * (if (isScanning) 8.5f else 5.5f)
            rotationX = cos(wavePhase * 0.5f) * 2.5f
            scaleX = logoScale
            scaleY = logoScale
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)

            // Proportions matched directly to ic_prysm_logo.png (shield aspect ~0.80 W:H)
            val shieldH = h * 0.80f
            val shieldW = shieldH * 0.82f
            val outerH = shieldH * 1.10f
            val outerW = shieldW * 1.10f

            val innerShieldPath = buildPrysmShieldPath(center, shieldW, shieldH)
            val outerShieldPath = buildPrysmShieldPath(center, outerW, outerH)

            // 1. Soft breathing ambient aurora halo behind the Prysm shield
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryAnim.copy(alpha = (if (isScanning) 0.30f else 0.20f) * breathe),
                        secondaryAnim.copy(alpha = (if (isScanning) 0.16f else 0.10f)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = h * 0.50f
                ),
                radius = h * 0.50f,
                center = center
            )

            // 2. Delicate counter-tilted orbital rings with glowing dots (echoing the Prysm logo!)
            val rx = w * 0.47f
            val ry = h * 0.16f
            val tilts = floatArrayOf(18f, -22f)
            tilts.forEachIndexed { idx, deg ->
                val dir = if (idx == 0) 1f else -1f
                val theta = orbitPhase * dir + (if (idx == 1) 2.2f else 0f)
                val accent = if (idx == 0) primaryAnim else secondaryAnim
                rotate(degrees = deg, pivot = center) {
                    drawOval(
                        color = accent.copy(alpha = if (isScanning) 0.34f else 0.20f),
                        topLeft = Offset(center.x - rx, center.y - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    val px = center.x + rx * cos(theta)
                    val py = center.y + ry * sin(theta)
                    val frontScale = (sin(theta) + 1.5f) / 2.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, accent.copy(alpha = 0.7f), Color.Transparent),
                            center = Offset(px, py),
                            radius = 5.5.dp.toPx() * frontScale
                        ),
                        radius = 5.5.dp.toPx() * frontScale,
                        center = Offset(px, py)
                    )
                    drawCircle(color = Color.White, radius = 1.8.dp.toPx() * frontScale, center = Offset(px, py))
                }
            }

            // 3. Real Prysm faceted glass shield & diamond logo clipped inside shield contour
            val imgSide = (shieldH / 0.82f).roundToInt()
            val imgOffset = IntOffset(
                (center.x - imgSide / 2f).roundToInt(),
                (center.y - imgSide / 2f).roundToInt()
            )
            clipPath(innerShieldPath) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0B162C), Color(0xFF060E20)),
                        startY = center.y - shieldH / 2f,
                        endY = center.y + shieldH / 2f
                    )
                )
                drawImage(
                    image = logoBitmap,
                    dstOffset = imgOffset,
                    dstSize = IntSize(imgSide, imgSide),
                    alpha = if (isScanning) 0.62f else 0.96f
                )

                // Rising liquid energy charge filling the exact shield silhouette during scan!
                if (isScanning && progress != null) {
                    val shieldTop = center.y - shieldH / 2f
                    val shieldBottom = center.y + shieldH / 2f
                    val fillLevelY = shieldBottom - (shieldH * animatedProgress.coerceIn(0.04f, 1f))
                    val wavePath = Path().apply {
                        moveTo(center.x - shieldW * 0.6f, shieldBottom + 6f)
                        var x = center.x - shieldW * 0.6f
                        val endX = center.x + shieldW * 0.6f
                        val span = endX - x
                        while (x <= endX) {
                            val norm = (x - (center.x - shieldW * 0.6f)) / span
                            val y = fillLevelY + sin(norm * 2f * PI + wavePhase).toFloat() * 5.dp.toPx()
                            lineTo(x, y)
                            x += 5f
                        }
                        lineTo(endX, shieldBottom + 6f)
                        close()
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryAnim.copy(alpha = 0.44f),
                                secondaryAnim.copy(alpha = 0.28f),
                                tertiaryAnim.copy(alpha = 0.36f)
                            ),
                            startY = fillLevelY - 8.dp.toPx(),
                            endY = shieldBottom
                        )
                    )
                    // Crisp glowing meniscus crest line
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.72f), primaryAnim, Color.White.copy(alpha = 0.72f), Color.Transparent)
                        ),
                        start = Offset(center.x - shieldW * 0.55f, fillLevelY),
                        end = Offset(center.x + shieldW * 0.55f, fillLevelY),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }

                // Diagonal prismatic glass sheen sweeping smoothly across the faceted shield
                val sheenPos = (tracePhase * 2.2f) - 0.6f
                val sx = (center.x - shieldW * 0.65f) + (shieldW * 1.3f) * sheenPos
                rotate(degrees = 24f, pivot = center) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isScanning) 0.24f else 0.16f),
                                primaryAnim.copy(alpha = if (isScanning) 0.20f else 0.12f),
                                Color.Transparent
                            ),
                            startX = sx - shieldW * 0.22f,
                            endX = sx + shieldW * 0.22f
                        ),
                        topLeft = Offset(sx - shieldW * 0.22f, center.y - shieldH),
                        size = Size(shieldW * 0.44f, shieldH * 2f)
                    )
                }

                // Radiant breathing flare over the central diamond crystal
                val diamondCenter = Offset(center.x, center.y + shieldH * 0.04f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (isScanning) 0.30f else 0.20f) * breathe),
                            primaryAnim.copy(alpha = (if (isScanning) 0.24f else 0.14f) * breathe),
                            Color.Transparent
                        ),
                        center = diamondCenter,
                        radius = shieldW * 0.38f * breathe
                    ),
                    radius = shieldW * 0.38f * breathe,
                    center = diamondCenter
                )

                // Subtle threat/warning aura tint inside logo if alert active
                if (!isScanning && (isAlert || isWarn)) {
                    drawRect(
                        color = primaryAnim.copy(alpha = 0.16f),
                        topLeft = Offset(center.x - shieldW, center.y - shieldH),
                        size = Size(shieldW * 2f, shieldH * 2f)
                    )
                }
            }

            // 4. Frosted track outline along outer shield shape
            drawPath(
                path = outerShieldPath,
                color = Color.White.copy(alpha = 0.12f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 5. LIVE PROGRESS TRACE directly in the EXACT shape of the Prysm shield logo!
            val pm = PathMeasure()
            pm.setPath(outerShieldPath, forceClosed = true)
            val totalLen = pm.length
            val progressBrush = Brush.sweepGradient(
                colors = listOf(tertiaryAnim, primaryAnim, secondaryAnim, tertiaryAnim),
                center = center
            )

            if (isScanning && progress != null && totalLen > 0f) {
                val endDist = (totalLen * animatedProgress).coerceAtLeast(totalLen * 0.04f)
                val segPath = Path()
                pm.getSegment(0f, endDist, segPath, startWithMoveTo = true)

                // Soft glowing outer halo along completed shield contour
                drawPath(
                    path = segPath,
                    color = primaryAnim.copy(alpha = 0.30f),
                    style = Stroke(width = 9.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp luminous shield progress border
                drawPath(
                    path = segPath,
                    brush = progressBrush,
                    style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Glowing leading lens dot riding along the exact shield outline
                val tip = pm.getPosition(endDist.coerceIn(0f, totalLen))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, primaryAnim.copy(alpha = 0.85f), Color.Transparent),
                        center = tip,
                        radius = 9.dp.toPx()
                    ),
                    radius = 9.dp.toPx(),
                    center = tip
                )
                drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = tip)
            } else if (totalLen > 0f) {
                // Idle: smooth traveling prism light gliding continuously around the shield logo!
                val segLen = totalLen * 0.30f
                val startDist = tracePhase * totalLen
                val endDist = startDist + segLen
                val idleSeg = Path()
                if (endDist <= totalLen) {
                    pm.getSegment(startDist, endDist, idleSeg, startWithMoveTo = true)
                } else {
                    pm.getSegment(startDist, totalLen, idleSeg, startWithMoveTo = true)
                    pm.getSegment(0f, endDist - totalLen, idleSeg, startWithMoveTo = true)
                }
                drawPath(
                    path = idleSeg,
                    color = primaryAnim.copy(alpha = 0.24f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = idleSeg,
                    brush = progressBrush,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        // Center readout when scanning (floats cleanly over the faceted diamond crystal!)
        if (isScanning && progress != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xA6040A18))
                        .border(0.8.dp, primaryAnim.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 13.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = (-0.6).sp
                        )
                        if (phaseLabel.isNotBlank()) {
                            Text(
                                text = phaseLabel.uppercase(Locale.US),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAnim,
                                letterSpacing = 1.6.sp
                            )
                        }
                    }
                }
            }
        } else if (isAlert || isWarn) {
            // Subtle bottom-center status badge icon when threats/warnings need attention
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xDD060E20))
                    .border(1.2.dp, primaryAnim.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Status indicator",
                    tint = primaryAnim,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Builds the exact faceted shield contour matching ic_prysm_logo.png,
 * starting at the top peak and tracing clockwise so PathMeasure progress
 * draws symmetrically down the right side, around the bottom tip, and up the left.
 */
private fun buildPrysmShieldPath(center: Offset, width: Float, height: Float): Path {
    val hw = width / 2f
    val hh = height / 2f
    val cx = center.x
    val cy = center.y
    return Path().apply {
        // Start at top peak
        moveTo(cx, cy - hh)
        // Right upper shoulder curving outward
        cubicTo(
            cx + hw * 0.28f, cy - hh * 0.78f,
            cx + hw * 0.68f, cy - hh * 0.64f,
            cx + hw * 0.96f, cy - hh * 0.56f
        )
        // Right side sweeping down toward bottom tip
        cubicTo(
            cx + hw * 0.98f, cy - hh * 0.04f,
            cx + hw * 0.86f, cy + hh * 0.50f,
            cx, cy + hh
        )
        // Left side sweeping upward from bottom tip
        cubicTo(
            cx - hw * 0.86f, cy + hh * 0.50f,
            cx - hw * 0.98f, cy - hh * 0.04f,
            cx - hw * 0.96f, cy - hh * 0.56f
        )
        // Left upper shoulder returning to top peak
        cubicTo(
            cx - hw * 0.68f, cy - hh * 0.64f,
            cx - hw * 0.28f, cy - hh * 0.78f,
            cx, cy - hh
        )
        close()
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
    val transition = rememberInfiniteTransition(label = "shieldScanCard")
    val sheen by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shieldBarSheen"
    )
    val miniTrace by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "miniShieldTrace"
    )

    val targetFraction = if (progress.totalCount > 0 || progress.overallFraction != null) {
        progress.fraction.coerceIn(0.03f, 1f)
    } else {
        0.38f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "shieldBarFraction"
    )

    GlassCard(
        modifier = modifier,
        borderColor = PgColors.Sky.copy(alpha = 0.36f),
        cornerRadius = 24.dp,
        showHudCorners = false
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    // Mini Prysm Shield Logo progress indicator (shield contour + diamond center)
                    Canvas(modifier = Modifier.size(32.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val sh = size.height * 0.90f
                        val sw = sh * 0.82f
                        val path = buildPrysmShieldPath(c, sw, sh)
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.14f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val pm = PathMeasure()
                        pm.setPath(path, forceClosed = true)
                        val len = pm.length
                        if (len > 0f) {
                            val seg = Path()
                            val startD = miniTrace * len
                            val endD = startD + len * 0.42f
                            if (endD <= len) {
                                pm.getSegment(startD, endD, seg, startWithMoveTo = true)
                            } else {
                                pm.getSegment(startD, len, seg, startWithMoveTo = true)
                                pm.getSegment(0f, endD - len, seg, startWithMoveTo = true)
                            }
                            drawPath(
                                path = seg,
                                brush = Brush.sweepGradient(
                                    listOf(PgColors.Emerald, PgColors.Sky, PgColors.Violet, PgColors.Emerald),
                                    center = c
                                ),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        // Tiny central faceted diamond crystal matching ic_prysm_logo
                        val diamond = Path().apply {
                            moveTo(c.x, c.y - sh * 0.22f)
                            lineTo(c.x + sw * 0.18f, c.y)
                            lineTo(c.x, c.y + sh * 0.22f)
                            lineTo(c.x - sw * 0.18f, c.y)
                            close()
                        }
                        drawPath(
                            path = diamond,
                            brush = Brush.verticalGradient(listOf(Color.White, PgColors.Sky.copy(alpha = 0.8f)))
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = progress.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (progress.phase.isNotBlank()) {
                                Spacer(Modifier.width(7.dp))
                                Surface(
                                    color = PgColors.SkySoft,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(0.8.dp, PgColors.Sky.copy(alpha = 0.42f))
                                ) {
                                    Text(
                                        text = progress.phase.uppercase(Locale.US),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PgColors.Sky,
                                        letterSpacing = 0.8.sp,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = progress.currentItem.ifBlank { "Preparing scan..." },
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCancel),
                    color = PgColors.CoralSoft,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.8.dp, PgColors.Coral.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = PgColors.Coral, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Stop", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = PgColors.Coral)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sleek 7dp frosted-glass progress pill with silky aurora sheen wave
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
            ) {
                val barH = 7.dp.toPx()
                val barTop = (size.height - barH) / 2f
                val corner = CornerRadius(barH / 2f, barH / 2f)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.09f),
                    topLeft = Offset(0f, barTop),
                    size = Size(size.width, barH),
                    cornerRadius = corner
                )

                val fillW = (size.width * animatedFraction).coerceAtLeast(barH)
                val barPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = 0f,
                            top = barTop,
                            right = fillW,
                            bottom = barTop + barH,
                            cornerRadius = corner
                        )
                    )
                }

                drawRoundRect(
                    color = PgColors.Sky.copy(alpha = 0.22f),
                    topLeft = Offset(0f, barTop - 2.dp.toPx()),
                    size = Size(fillW, barH + 4.dp.toPx()),
                    cornerRadius = CornerRadius(barH, barH)
                )

                clipPath(barPath) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(PgColors.Emerald, PgColors.Sky, PgColors.Violet),
                            startX = 0f,
                            endX = fillW
                        ),
                        topLeft = Offset(0f, barTop),
                        size = Size(fillW, barH)
                    )
                    val sheenX = fillW * sheen
                    val sheenW = (fillW * 0.42f).coerceAtLeast(44.dp.toPx())
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                            startX = sheenX - sheenW / 2f,
                            endX = sheenX + sheenW / 2f
                        ),
                        topLeft = Offset(sheenX - sheenW / 2f, barTop),
                        size = Size(sheenW, barH)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (progress.totalCount > 0) {
                        "${progress.scannedCount} / ${progress.totalCount} items • ${(animatedFraction * 100).toInt()}%"
                    } else {
                        "Indexing volumes... • ${(animatedFraction * 100).toInt()}%"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PgColors.TextSecondary
                )
                val hasThreats = progress.threatsFound > 0
                val dotColor = if (hasThreats) PgColors.Coral else PgColors.Emerald
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(dotColor.copy(alpha = 0.14f))
                        .border(0.8.dp, dotColor.copy(alpha = 0.38f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(5.dp).background(dotColor, CircleShape))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (hasThreats) "${progress.threatsFound} threat(s)" else "Clean so far",
                        style = MaterialTheme.typography.labelSmall,
                        color = dotColor,
                        fontWeight = FontWeight.Bold
                    )
                }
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
