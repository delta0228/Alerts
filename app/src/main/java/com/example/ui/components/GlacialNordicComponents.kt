package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlacialBlackSand
import com.example.ui.theme.GlacialBlackSandDeep
import com.example.ui.theme.GlacialFoam
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.GlacialOcean
import com.example.ui.theme.GlacialSeaStack
import com.example.ui.theme.GlacialSkyMid
import com.example.ui.theme.GlacialSkyMist
import com.example.ui.theme.GlacialSkyTop
import com.example.ui.theme.GlacialWideSubtitle
import com.example.ui.theme.GlacialWideTitle
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.TabularRateBadge
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen Glacial Nordic Atmospheric Backdrop.
 * Smooth overcast glacial mist fading into deep volcanic black basalt sand,
 * overlaid with ultra-fine subtle geometric frost triangulation lines.
 */
@Composable
fun GlacialNordicBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pal = LocalExpressivePalette.current
    val infinite = rememberInfiniteTransition(label = "GlacialDrift")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "MistDrift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF39464E),
                        0.16f to Color(0xFF1F282E),
                        0.38f to Color(0xFF101518),
                        0.72f to pal.bgVoid,
                        1.00f to GlacialBlackSandDeep
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dx = sin(drift) * 14f
            val dy = cos(drift * 0.7f) * 8f

            // Soft upper Icelandic mist cloud veil
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GlacialSkyTop.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.28f + dx, h * 0.06f + dy),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.28f + dx, h * 0.06f + dy)
            )

            // Subtle ambient background triangulation hairline geometry
            val lineCol = GlacialFrostLine.copy(alpha = 0.09f)
            val stroke = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val bgMesh = Path().apply {
                moveTo(-10f, h * 0.14f)
                lineTo(w * 0.24f + dx * 0.4f, h * 0.09f)
                lineTo(w * 0.68f, h * 0.17f + dy * 0.5f)
                lineTo(w + 12f, h * 0.07f)
                moveTo(w * 0.24f + dx * 0.4f, h * 0.09f)
                lineTo(w * 0.42f, h * 0.26f)
                lineTo(w * 0.68f, h * 0.17f + dy * 0.5f)
            }
            drawPath(bgMesh, color = lineCol, style = stroke)

            // Lower basalt subtle geometric constellation
            val lowerMesh = Path().apply {
                moveTo(w * 0.08f, h * 0.82f)
                lineTo(w * 0.46f - dx * 0.3f, h * 0.91f)
                lineTo(w * 0.88f, h * 0.79f)
                lineTo(w * 0.96f, h * 0.94f)
            }
            drawPath(
                lowerMesh,
                color = GlacialFrostLine.copy(alpha = 0.07f),
                style = Stroke(
                    width = 0.7.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            )
        }

        content()
    }
}

/**
 * Architectural Sharp-Edge Glacial Slate Surface Card.
 * Translucent dark basalt glass + ultra-thin 0.8dp glacial frost hairline border.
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
                    Color(0xE0182026),
                    Color(0xEB101519)
                )
            ),
            shape = shape
        )
        .border(
            width = if (highlighted) 1.dp else 0.8.dp,
            color = if (highlighted) GlacialFrostLine.copy(alpha = 0.52f) else GlacialFrostLine.copy(alpha = 0.18f),
            shape = shape
        )
}

/**
 * Direct Visual Clone of the Uploaded "GLACIAL NORDIC // 01" Poster Hero Card!
 * Features:
 * - Icelandic overcast mist sky -> distant Reynisfjara basalt sea stacks ->
 *   diagonal foaming ocean surf -> matte black volcanic sand beach
 * - Animated Drawing Geometric Triangulation Constellation Mesh (solid & dashed hairlines,
 *   vertex angle arcs, tiny open △ delta glyphs, frost dots)
 * - Centered wide-tracked minimalist typography (△ / GLACIAL / NORDIC // 04)
 * - Bottom-left '빙하' label & bottom-right live portfolio return telemetry
 */
@Composable
fun GlacialPosterHeroCard(
    title: String = "GLACIAL",
    subtitle: String = "NORDIC // 04",
    bottomLeftTag: String = "빙하",
    portfolioSummaryText: String,
    portfolioPositive: Boolean,
    stockCount: Int,
    onRedrawPulse: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    var animKey by remember { mutableIntStateOf(0) }
    var dragParallax by remember { mutableFloatStateOf(0f) }

    val drawProgress = remember(animKey) { Animatable(0f) }
    LaunchedEffect(animKey) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
        )
    }

    val infinite = rememberInfiniteTransition(label = "PosterMistBreathe")
    val mistPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "PosterMistPhase"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(312.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(0.9.dp, GlacialFrostLine.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragParallax = 0f },
                    onDragCancel = { dragParallax = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragParallax = (dragParallax + dragAmount * 0.16f).coerceIn(-24f, 24f)
                    }
                )
            }
            .testTag("glacial_poster_hero_card")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.565f
            val px = dragParallax
            val mistShift = sin(mistPhase) * 14f

            // 1. Overcast Icelandic Mist Sky Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to GlacialSkyTop,
                        0.30f to GlacialSkyMid,
                        0.55f to GlacialSkyMist,
                        0.62f to Color(0xFF3E4B52),
                        1.00f to GlacialBlackSandDeep
                    )
                )
            )

            // Soft drifting mist banks in upper sky
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x45D5E2E8), Color.Transparent),
                    center = Offset(w * 0.26f + mistShift + px * 0.3f, h * 0.24f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.26f + mistShift + px * 0.3f, h * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x30C7D6DD), Color.Transparent),
                    center = Offset(w * 0.78f - mistShift * 0.7f, h * 0.38f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.78f - mistShift * 0.7f, h * 0.38f)
            )

            // 2. Distant Hazy Basalt Sea Stacks & Headland Silhouette (Reynisfjara Horizon)
            val seaStacks = Path().apply {
                moveTo(w * 0.22f + px * 0.15f, horizonY)
                lineTo(w * 0.24f + px * 0.15f, horizonY - h * 0.018f)
                lineTo(w * 0.27f + px * 0.15f, horizonY - h * 0.014f)
                lineTo(w * 0.29f + px * 0.15f, horizonY)
                // Iconic central stack
                moveTo(w * 0.34f + px * 0.15f, horizonY)
                lineTo(w * 0.355f + px * 0.15f, horizonY - h * 0.028f)
                lineTo(w * 0.385f + px * 0.15f, horizonY - h * 0.030f)
                lineTo(w * 0.398f + px * 0.15f, horizonY)
                // Misty right headland cliff fading into fog
                moveTo(w * 0.47f + px * 0.15f, horizonY)
                lineTo(w * 0.49f + px * 0.15f, horizonY - h * 0.036f)
                lineTo(w * 0.72f + px * 0.15f, horizonY - h * 0.042f)
                lineTo(w * 0.84f + px * 0.15f, horizonY - h * 0.024f)
                lineTo(w * 0.92f + px * 0.15f, horizonY)
                close()
            }
            drawPath(
                path = seaStacks,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlacialSeaStack.copy(alpha = 0.55f),
                        GlacialSeaStack.copy(alpha = 0.82f)
                    ),
                    startY = horizonY - h * 0.045f,
                    endY = horizonY
                )
            )

            // 3. Misty Dark Ocean Plane
            val oceanRectPath = Path().apply {
                moveTo(0f, horizonY)
                lineTo(w, horizonY)
                lineTo(w, horizonY + h * 0.10f)
                lineTo(0f, horizonY + h * 0.16f)
                close()
            }
            drawPath(
                path = oceanRectPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF45545C), GlacialOcean),
                    startY = horizonY,
                    endY = horizonY + h * 0.15f
                )
            )

            // 4. Volcanic Black Sand Beach sweeping diagonally (exact composition from uploaded image!)
            val beachPath = Path().apply {
                moveTo(0f, h * 0.675f)
                quadraticTo(w * 0.42f, h * 0.615f, w * 0.78f, h * 0.585f)
                lineTo(w, h * 0.578f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = beachPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF1F272B),
                        0.14f to GlacialBlackSand,
                        0.60f to Color(0xFF0B0E10),
                        1.00f to GlacialBlackSandDeep
                    ),
                    startY = h * 0.58f,
                    endY = h
                )
            )

            // Diagonal Foaming White Shoreline Surf Line
            val surfLine1 = Path().apply {
                moveTo(0f, h * 0.670f)
                quadraticTo(w * 0.40f, h * 0.612f, w * 0.76f, h * 0.585f)
            }
            drawPath(
                path = surfLine1,
                color = GlacialFoam.copy(alpha = 0.68f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            val surfLine2 = Path().apply {
                moveTo(0f, h * 0.646f)
                quadraticTo(w * 0.34f, h * 0.602f, w * 0.64f, h * 0.583f)
            }
            drawPath(
                path = surfLine2,
                color = GlacialFoam.copy(alpha = 0.34f),
                style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Fine subtle volcanic black sand grain speckles
            val grainColor = Color.White.copy(alpha = 0.045f)
            for (g in 0 until 65) {
                val gx = ((g * 173 + 29) % 100) / 100f * w
                val gy = h * 0.67f + (((g * 89 + 11) % 100) / 100f) * (h * 0.32f)
                drawCircle(color = grainColor, radius = 0.85.dp.toPx(), center = Offset(gx, gy))
            }

            // 5. Signature GLACIAL NORDIC Geometric Triangulation Constellation Mesh (Drawing-Animated)
            val p = drawProgress.value
            val lineColor = GlacialFrostLine.copy(alpha = 0.72f)
            val softLineColor = GlacialFrostLine.copy(alpha = 0.36f)
            val thinStroke = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val dashedStroke = Stroke(
                width = 0.75.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                cap = StrokeCap.Round
            )

            // Upper Sky Triangulation Constellation (left wing -> top crown -> right wing)
            val vL0 = Offset(-w * 0.02f + px * 0.5f, h * 0.27f)
            val vL1 = Offset(w * 0.14f + px * 0.5f, h * 0.36f)
            val vL2 = Offset(w * 0.02f + px * 0.5f, h * 0.51f)
            val vL3 = Offset(w * 0.23f + px * 0.5f, h * 0.50f)
            val vMid1 = Offset(w * 0.20f + px * 0.5f, h * 0.32f)
            val vMid2 = Offset(w * 0.34f + px * 0.5f, h * 0.26f)
            val vMid3 = Offset(w * 0.42f + px * 0.5f, h * 0.28f)
            val vTopPeak = Offset(w * 0.53f + px * 0.5f, h * 0.21f)
            val vHighPeak = Offset(w * 0.78f + px * 0.5f, h * 0.05f)
            val vCrown = Offset(w * 0.70f + px * 0.5f, h * 0.15f)
            val vR1 = Offset(w * 0.86f + px * 0.5f, h * 0.20f)
            val vR2 = Offset(w * 0.81f + px * 0.5f, h * 0.28f)
            val vR3 = Offset(w * 1.02f + px * 0.5f, h * 0.32f)
            val vR4 = Offset(w * 0.90f + px * 0.5f, h * 0.50f)

            val upperMain = Path().apply {
                moveTo(vL0.x, vL0.y)
                lineTo(vL1.x, vL1.y)
                lineTo(vL2.x, vL2.y)
                lineTo(vL3.x, vL3.y)
                lineTo(vL1.x, vL1.y)
                lineTo(vMid1.x, vMid1.y)
                lineTo(vMid2.x, vMid2.y)
                lineTo(vMid3.x, vMid3.y)
                lineTo(vTopPeak.x, vTopPeak.y)
                lineTo(vCrown.x, vCrown.y)
                lineTo(vHighPeak.x, vHighPeak.y)
                lineTo(vCrown.x, vCrown.y)
                lineTo(vR1.x, vR1.y)
                lineTo(vR2.x, vR2.y)
                lineTo(vTopPeak.x, vTopPeak.y)
                moveTo(vCrown.x, vCrown.y)
                lineTo(vR2.x, vR2.y)
                lineTo(vR3.x, vR3.y)
                lineTo(vR4.x, vR4.y)
                lineTo(vR2.x, vR2.y)
            }
            drawAnimatedPath(upperMain, p, lineColor, thinStroke)

            // Lower Black Sand Triangulation Mesh (matches lower geometric lines on black beach!)
            val b1 = Offset(w * 0.32f - px * 0.4f, h * 0.69f)
            val b2 = Offset(w * 0.42f - px * 0.4f, h * 0.72f)
            val b3 = Offset(w * 0.52f - px * 0.4f, h * 0.87f)
            val b4 = Offset(w * 0.65f - px * 0.4f, h * 0.68f)
            val b5 = Offset(w * 0.84f - px * 0.4f, h * 0.73f)
            val b6 = Offset(w * 0.81f - px * 0.4f, h * 0.64f)
            val b7 = Offset(w * 0.96f - px * 0.4f, h * 0.67f)

            val lowerMain = Path().apply {
                moveTo(b1.x, b1.y)
                lineTo(b2.x, b2.y)
                lineTo(b3.x, b3.y)
                lineTo(b4.x, b4.y)
                lineTo(b5.x, b5.y)
                lineTo(b6.x, b6.y)
                lineTo(b7.x, b7.y)
                lineTo(vR4.x, vR4.y)
            }
            drawAnimatedPath(lowerMain, p, lineColor.copy(alpha = 0.66f), thinStroke)

            // Dashed cross-measurement lines inside lower sand mesh
            val lowerDashed = Path().apply {
                moveTo(b2.x, b2.y)
                lineTo(b6.x, b6.y)
                moveTo(b4.x, b4.y)
                lineTo(b3.x, b3.y)
            }
            drawAnimatedPath(lowerDashed, p, softLineColor, dashedStroke)

            // Vertex Angle Arcs + Tiny Open Delta Triangles (△) + Vertex Frost Dots
            if (p > 0.55f) {
                val detailAlpha = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
                val arcCol = GlacialFrostLine.copy(alpha = 0.62f * detailAlpha)
                drawVertexAngleArc(vMid2, vMid1, vMid3, 12.dp.toPx(), arcCol)
                drawVertexAngleArc(vTopPeak, vMid3, vCrown, 11.dp.toPx(), arcCol)
                drawVertexAngleArc(b2, b1, b3, 10.dp.toPx(), arcCol)

                // Tiny open delta △ glyphs scattered delicately at geometric landmarks
                drawTinyDelta(Offset(w * 0.50f, h * 0.355f), 5.5.dp.toPx(), GlacialFrostLine.copy(alpha = 0.82f * detailAlpha))
                drawTinyDelta(Offset(vMid2.x, vMid2.y - 9.dp.toPx()), 3.2.dp.toPx(), arcCol)
                drawTinyDelta(Offset(vR1.x + 2.dp.toPx(), vR1.y - 8.dp.toPx()), 3.0.dp.toPx(), arcCol)
                drawTinyDelta(Offset(w * 0.52f - px * 0.4f, h * 0.78f), 3.0.dp.toPx(), arcCol)
                drawTinyDelta(Offset(w * 0.67f - px * 0.4f, h * 0.785f), 3.0.dp.toPx(), arcCol)

                // Crisp vertex dots
                listOf(vHighPeak, vL1, vR2, b3, Offset(w * 0.93f, h * 0.70f)).forEach { pt ->
                    drawCircle(
                        color = GlacialFrostLine.copy(alpha = 0.88f * detailAlpha),
                        radius = 1.6.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        // Centered Wide-Tracked Minimalist Typography (GLACIAL / NORDIC // 04)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = GlacialWideTitle,
                color = GlacialFrostLine,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = GlacialWideSubtitle,
                color = GlacialFrostLine.copy(alpha = 0.90f),
                textAlign = TextAlign.Center
            )
        }

        // Top-Right Subtle Geometric Redraw / Pulse Trigger
        Surface(
            onClick = {
                animKey++
                onRedrawPulse()
            },
            shape = RoundedCornerShape(4.dp),
            color = Color.Black.copy(alpha = 0.24f),
            border = androidx.compose.foundation.BorderStroke(0.7.dp, GlacialFrostLine.copy(alpha = 0.36f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .testTag("glacial_redraw_btn")
        ) {
            Text(
                text = "△ MESH",
                style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                color = GlacialFrostLine.copy(alpha = 0.92f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Bottom Poster Bar: Left "빙하" (cloned directly from uploaded poster) + Right Live Portfolio Readout
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = bottomLeftTag,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.5.sp,
                    color = GlacialFrostLine
                )
                Text(
                    text = "STOCKY V4 · ${stockCount} ASSETS",
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = GlacialFrostLine.copy(alpha = 0.56f)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "PORTFOLIO DELTA",
                    style = GlacialMicroMono.copy(fontSize = 8.sp),
                    color = GlacialFrostLine.copy(alpha = 0.54f)
                )
                Text(
                    text = portfolioSummaryText,
                    style = TabularRateBadge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = if (portfolioPositive) pal.positive else pal.negative
                )
            }
        }
    }
}

/**
 * Glacial Nordic Triangulation Strategy Card (used in Screen 3 Rules & Backtest Hub).
 */
@Composable
fun GlacialTriangulationPassCard(
    topTag: String,
    serialText: String,
    mainTitle: String,
    subTitle: String,
    leftFoot: String,
    rightFoot: String,
    modifier: Modifier = Modifier
) {
    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        drawProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(0.9.dp, GlacialFrostLine.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            .testTag("glacial_strategy_pass_card")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF5D6E77),
                        0.45f to Color(0xFF28333A),
                        0.68f to Color(0xFF12171B),
                        1.00f to Color(0xFF080B0D)
                    )
                )
            )
            // Subtle horizon surf hairline
            drawLine(
                color = GlacialFoam.copy(alpha = 0.32f),
                start = Offset(0f, h * 0.62f),
                end = Offset(w, h * 0.56f),
                strokeWidth = 1.dp.toPx()
            )
            // Delicate geometric triangulation wireframe
            val mesh = Path().apply {
                moveTo(w * 0.04f, h * 0.25f)
                lineTo(w * 0.22f, h * 0.14f)
                lineTo(w * 0.44f, h * 0.34f)
                lineTo(w * 0.74f, h * 0.12f)
                lineTo(w * 0.96f, h * 0.38f)
                moveTo(w * 0.44f, h * 0.34f)
                lineTo(w * 0.64f, h * 0.78f)
                lineTo(w * 0.96f, h * 0.38f)
            }
            drawAnimatedPath(
                mesh,
                drawProgress.value,
                GlacialFrostLine.copy(alpha = 0.38f),
                Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawTinyDelta(Offset(w * 0.74f, h * 0.12f - 8.dp.toPx()), 3.5.dp.toPx(), GlacialFrostLine.copy(alpha = 0.7f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "△  $topTag",
                    style = GlacialMicroMono.copy(fontSize = 9.sp),
                    color = GlacialFrostLine.copy(alpha = 0.90f)
                )
                Text(
                    text = serialText,
                    style = GlacialMicroMono.copy(fontSize = 9.5.sp),
                    color = GlacialFrostLine.copy(alpha = 0.78f)
                )
            }

            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = mainTitle,
                    style = GlacialWideTitle.copy(fontSize = 19.sp, letterSpacing = 4.5.sp),
                    color = GlacialFrostLine
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subTitle,
                    style = GlacialMicroMono.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                    color = GlacialFrostLine.copy(alpha = 0.72f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = leftFoot,
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = GlacialFrostLine.copy(alpha = 0.68f)
                )
                Text(
                    text = rightFoot,
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = GlacialFrostLine.copy(alpha = 0.92f)
                )
            }
        }
    }
}

private fun DrawScope.drawAnimatedPath(
    fullPath: Path,
    progress: Float,
    color: Color,
    style: Stroke
) {
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0.001f) return
    val pm = android.graphics.PathMeasure(fullPath.asAndroidPath(), false)
    val segAndroid = android.graphics.Path()
    do {
        segAndroid.reset()
        pm.getSegment(0f, pm.length * p, segAndroid, true)
        drawPath(path = segAndroid.asComposePath(), color = color, style = style)
    } while (pm.nextContour())
}

private fun DrawScope.drawTinyDelta(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.9f, center.y + radius * 0.75f)
        lineTo(center.x - radius * 0.9f, center.y + radius * 0.75f)
        close()
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Miter)
    )
}

private fun DrawScope.drawVertexAngleArc(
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
        style = Stroke(width = 0.75.dp.toPx())
    )
}
