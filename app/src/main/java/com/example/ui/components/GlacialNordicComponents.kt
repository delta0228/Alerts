package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlacialBlackSandDeep
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialSkyMid
import com.example.ui.theme.GlacialSkyTop
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.LocalExpressivePalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class GlacialSnowParticle(
    val seedX: Float,
    val seedY: Float,
    val speedY: Float,
    val driftAmp: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val phaseOffset: Float
)

/**
 * Full-Screen Living Glacial Nordic Atmospheric Background Animation.
 * - Multi-layered flowing Icelandic mist currents + subtle Ice-Blue northern sheen
 * - Living Lissajous-orbiting geometric triangulation constellation with animated angle arcs & rotating △ glyphs
 * - 32-particle 3-layer parallax glacial ice-crystal / snow drift across the volcanic basalt depth
 */
@Composable
fun GlacialNordicBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pal = LocalExpressivePalette.current
    val tokens = LocalAppTokens.current
    val motionPolicy = rememberMotionPerformanceState()

    val snowParticles = remember(motionPolicy.particleBudget) {
        List(motionPolicy.particleBudget) { i ->
            val layer = i % 3
            GlacialSnowParticle(
                seedX = ((i * 37 + 13) % 100) / 100f,
                seedY = ((i * 61 + 7) % 100) / 100f,
                speedY = when (layer) {
                    0 -> 0.35f
                    1 -> 0.62f
                    else -> 0.95f
                },
                driftAmp = 10f + layer * 8f,
                radiusDp = 0.7f + layer * 0.45f,
                baseAlpha = 0.14f + layer * 0.11f,
                phaseOffset = i * 0.73f
            )
        }
    }

    val orbitPhase: Float
    val snowCycle: Float
    val auroraSweep: Float
    if (motionPolicy.shouldAnimateBackground) {
        val infinite = rememberInfiniteTransition(label = "GlacialLivingBg")
        orbitPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ConstellationOrbit"
        ).value
        snowCycle = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "SnowFallCycle"
        ).value
        auroraSweep = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "AuroraSweep"
        ).value
    } else {
        orbitPhase = 0.6f
        snowCycle = 0.25f
        auroraSweep = 1.1f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF56666F),
                        0.12f to Color(0xFF334048),
                        0.26f to Color(0xFF171F24),
                        0.52f to pal.bgVoid,
                        1.00f to GlacialBlackSandDeep
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dx = sin(orbitPhase) * 20f
            val dy = cos(orbitPhase * 0.85f) * 10f

            // 1. Flowing Multi-Layer Northern Mist & Quiet Glacial Ice Sheen
            val mist1 = Offset(w * 0.25f + dx * 1.4f, h * 0.05f + dy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GlacialSkyTop.copy(alpha = 0.30f), GlacialSkyMid.copy(alpha = 0.08f), Color.Transparent),
                    center = mist1,
                    radius = w * 0.86f
                ),
                radius = w * 0.86f,
                center = mist1
            )
            val mist2 = Offset(w * 0.80f - sin(auroraSweep) * w * 0.16f, h * 0.13f + cos(auroraSweep) * 14f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.signalUp.copy(alpha = 0.13f), GlacialSkyMid.copy(alpha = 0.06f), Color.Transparent),
                    center = mist2,
                    radius = w * 0.64f
                ),
                radius = w * 0.64f,
                center = mist2
            )

            // Subtle sweeping glacial horizon light band
            val sweepCenterX = w * (0.5f + 0.38f * sin(auroraSweep))
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        tokens.signalUp.copy(alpha = 0.06f),
                        GlacialFrostLine.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    startX = sweepCenterX - w * 0.45f,
                    endX = sweepCenterX + w * 0.45f
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, h * 0.28f)
            )

            // 2. Living Lissajous Kinetic Triangulation Constellation
            val lineCol = GlacialFrostLine.copy(alpha = 0.22f)
            val dashCol = tokens.signalUp.copy(alpha = 0.16f)
            val hairline = Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val dashed = Stroke(
                width = 0.7.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), orbitPhase * 12f),
                cap = StrokeCap.Round
            )

            val p0 = Offset(-12f, h * 0.115f + sin(orbitPhase) * 6f)
            val p1 = Offset(w * 0.18f + sin(orbitPhase + 0.5f) * 14f, h * 0.068f + cos(orbitPhase + 0.8f) * 8f)
            val p2 = Offset(w * 0.44f + cos(orbitPhase + 1.1f) * 12f, h * 0.108f + sin(orbitPhase * 1.2f) * 7f)
            val p3 = Offset(w * 0.71f + sin(orbitPhase + 2.0f) * 14f, h * 0.045f + cos(orbitPhase + 0.4f) * 8f)
            val p4 = Offset(w * 0.90f + cos(orbitPhase + 2.6f) * 10f, h * 0.098f + sin(orbitPhase) * 7f)
            val p5 = Offset(w + 14f, h * 0.055f + cos(orbitPhase) * 6f)
            val p6 = Offset(w * 0.60f + sin(orbitPhase + 3.4f) * 16f, h * 0.168f + cos(orbitPhase + 1.5f) * 9f)

            val upperMesh = Path().apply {
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                lineTo(p5.x, p5.y)
                moveTo(p2.x, p2.y)
                lineTo(p6.x, p6.y)
                lineTo(p4.x, p4.y)
            }
            drawPath(upperMesh, color = lineCol, style = hairline)

            val upperDashed = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p6.x, p6.y)
                moveTo(p3.x, p3.y)
                lineTo(p6.x, p6.y)
            }
            drawPath(upperDashed, color = dashCol, style = dashed)

            // Animated Vertex Angle Arcs & Slowly Rotating △ Kinetic Nodes
            drawGlacialVertexArc(p1, p0, p2, 11.dp.toPx(), lineCol)
            drawGlacialVertexArc(p3, p2, p4, 11.dp.toPx(), lineCol)
            val triSpinDeg = (orbitPhase / (2.0 * PI).toFloat()) * 360f
            rotate(degrees = triSpinDeg * 0.25f, pivot = Offset(p3.x, p3.y - 9.dp.toPx())) {
                drawGlacialTinyDelta(
                    Offset(p3.x, p3.y - 9.dp.toPx()),
                    3.2.dp.toPx(),
                    tokens.signalUp.copy(alpha = 0.44f)
                )
            }
            rotate(degrees = -triSpinDeg * 0.2f, pivot = Offset(p1.x, p1.y - 8.dp.toPx())) {
                drawGlacialTinyDelta(
                    Offset(p1.x, p1.y - 8.dp.toPx()),
                    2.7.dp.toPx(),
                    GlacialFrostLine.copy(alpha = 0.34f)
                )
            }
            listOf(p1, p2, p3, p4, p6).forEachIndexed { idx, pt ->
                val pulse = 0.55f + 0.45f * sin(orbitPhase * 2f + idx * 1.3f)
                drawCircle(
                    color = tokens.signalUp.copy(alpha = 0.22f * pulse),
                    radius = 4.2.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = GlacialFrostLine.copy(alpha = 0.50f * pulse),
                    radius = 1.5.dp.toPx(),
                    center = pt
                )
            }

            // Quiet Lower Volcanic-Basalt Kinetic Constellation
            val b1 = Offset(w * 0.06f, h * 0.85f + sin(orbitPhase) * 8f)
            val b2 = Offset(w * 0.38f - dx * 0.5f, h * 0.92f + cos(orbitPhase) * 6f)
            val b3 = Offset(w * 0.76f + dx * 0.4f, h * 0.83f - sin(orbitPhase) * 7f)
            val b4 = Offset(w * 0.98f, h * 0.90f)
            val lowerMesh = Path().apply {
                moveTo(b1.x, b1.y)
                lineTo(b2.x, b2.y)
                lineTo(b3.x, b3.y)
                lineTo(b4.x, b4.y)
            }
            drawPath(lowerMesh, color = GlacialFrostLine.copy(alpha = 0.11f), style = dashed)

            // 3. Parallax Glacial Ice-Crystal / Snow Drift (32 subtle floating particles)
            snowParticles.forEach { sp ->
                val yNorm = (sp.seedY + snowCycle * sp.speedY) % 1f
                val xPx = ((sp.seedX * w + sin(orbitPhase + sp.phaseOffset) * sp.driftAmp + snowCycle * 28f * sp.speedY) % w + w) % w
                val yPx = yNorm * h
                val twinkle = 0.65f + 0.35f * sin(orbitPhase * 2f + sp.phaseOffset)
                drawCircle(
                    color = GlacialFrostLine.copy(alpha = (sp.baseAlpha * twinkle).coerceIn(0.04f, 0.42f)),
                    radius = sp.radiusDp.dp.toPx(),
                    center = Offset(xPx, yPx)
                )
            }
        }

        content()
    }
}

/**
 * Architectural Sharp-Edge Glacial Basalt Glass Card.
 */
fun Modifier.glacialCard(
    cornerRadius: Dp = 8.dp,
    highlighted: Boolean = false
): Modifier = composed {
    val shape = RoundedCornerShape(cornerRadius)
    this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xD9161E24),
                    Color(0xE80E1317)
                )
            ),
            shape = shape
        )
        .border(
            width = if (highlighted) 1.dp else 0.75.dp,
            color = if (highlighted) GlacialFrostLine.copy(alpha = 0.48f) else GlacialFrostLine.copy(alpha = 0.17f),
            shape = shape
        )
}

internal fun DrawScope.drawGlacialTinyDelta(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.9f, center.y + radius * 0.75f)
        lineTo(center.x - radius * 0.9f, center.y + radius * 0.75f)
        close()
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 0.75.dp.toPx(), join = StrokeJoin.Miter)
    )
}

internal fun DrawScope.drawGlacialVertexArc(
    vertex: Offset,
    p1: Offset,
    p2: Offset,
    radius: Float,
    color: Color
) {
    val a1 = Math.toDegrees(atan2((p1.y - vertex.y).toDouble(), (p1.x - vertex.x).toDouble())).toFloat()
    val a2 = Math.toDegrees(atan2((p2.y - vertex.y).toDouble(), (p2.x - vertex.x).toDouble())).toFloat()
    var sweep = a2 - a1
    while (sweep > 180f) sweep -= 360f
    while (sweep < -180f) sweep += 360f
    drawArc(
        color = color,
        startAngle = a1,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(vertex.x - radius, vertex.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 0.7.dp.toPx())
    )
}
