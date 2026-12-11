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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlacialBlackSandDeep
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialSkyMid
import com.example.ui.theme.GlacialSkyTop
import com.example.ui.theme.LocalExpressivePalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-Screen Glacial Nordic Atmospheric Canvas.
 * Absorbs the soul of Icelandic overcast mist -> volcanic black basalt sand ->
 * ultra-delicate geometric frost triangulation wireframes, vertex angle arcs, and tiny △ markers
 * directly into the app's breathing atmospheric background (ZERO pasted poster boxes).
 */
@Composable
fun GlacialNordicBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pal = LocalExpressivePalette.current
    val infinite = rememberInfiniteTransition(label = "GlacialAtmosphere")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GlacialDrift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF56666F),   // Icelandic Overcast Mist Top
                        0.12f to Color(0xFF334048),   // Coastal Fog Transition
                        0.26f to Color(0xFF171F24),   // Wet Basalt Shoreline
                        0.52f to pal.bgVoid,          // Matte Volcanic Black Sand
                        1.00f to GlacialBlackSandDeep
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dx = sin(drift) * 10f
            val dy = cos(drift * 0.8f) * 6f

            // Soft upper drifting glacial mist cloud veil
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GlacialSkyTop.copy(alpha = 0.28f), GlacialSkyMid.copy(alpha = 0.09f), Color.Transparent),
                    center = Offset(w * 0.26f + dx, h * 0.04f + dy),
                    radius = w * 0.82f
                ),
                radius = w * 0.82f,
                center = Offset(w * 0.26f + dx, h * 0.04f + dy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GlacialSkyMid.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.84f - dx * 0.7f, h * 0.12f),
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = Offset(w * 0.84f - dx * 0.7f, h * 0.12f)
            )

            // Ultra-delicate upper-horizon triangulation constellation (breathing quietly behind header)
            val lineCol = GlacialFrostLine.copy(alpha = 0.18f)
            val dashCol = GlacialFrostLine.copy(alpha = 0.11f)
            val hairline = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val dashed = Stroke(
                width = 0.7.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                cap = StrokeCap.Round
            )

            val p0 = Offset(-12f, h * 0.115f)
            val p1 = Offset(w * 0.18f + dx * 0.35f, h * 0.068f + dy * 0.3f)
            val p2 = Offset(w * 0.44f + dx * 0.25f, h * 0.105f)
            val p3 = Offset(w * 0.71f + dx * 0.3f, h * 0.042f + dy * 0.3f)
            val p4 = Offset(w * 0.90f, h * 0.095f)
            val p5 = Offset(w + 14f, h * 0.055f)
            val p6 = Offset(w * 0.62f, h * 0.165f)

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

            // Subtle vertex angle arcs & tiny frost △ glyphs in upper mist
            drawGlacialVertexArc(p1, p0, p2, 11.dp.toPx(), lineCol)
            drawGlacialVertexArc(p3, p2, p4, 11.dp.toPx(), lineCol)
            drawGlacialTinyDelta(Offset(p3.x, p3.y - 8.dp.toPx()), 3.dp.toPx(), GlacialFrostLine.copy(alpha = 0.28f))
            drawGlacialTinyDelta(Offset(p1.x, p1.y - 8.dp.toPx()), 2.6.dp.toPx(), GlacialFrostLine.copy(alpha = 0.22f))
            listOf(p1, p3, p4).forEach { pt ->
                drawCircle(color = GlacialFrostLine.copy(alpha = 0.35f), radius = 1.4.dp.toPx(), center = pt)
            }

            // Quiet lower volcanic-sand diagonal hairline echo
            val lowerMesh = Path().apply {
                moveTo(w * 0.06f, h * 0.86f)
                lineTo(w * 0.38f - dx * 0.3f, h * 0.93f)
                lineTo(w * 0.78f, h * 0.84f)
                lineTo(w * 0.98f, h * 0.91f)
            }
            drawPath(lowerMesh, color = GlacialFrostLine.copy(alpha = 0.08f), style = dashed)
        }

        content()
    }
}

/**
 * Architectural Sharp-Edge Glacial Basalt Glass Card.
 * Translucent volcanic slate + razor-thin 0.75dp glacial frost hairline border.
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
