package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ElliottWaveResult
import com.example.model.RuleType
import com.example.model.WavePhase
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClayOuterShadow
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.IndicatorBollinger
import com.example.ui.theme.IndicatorMA20
import com.example.ui.theme.IndicatorMA5
import com.example.ui.theme.IndicatorMA60
import com.example.ui.theme.IndicatorRSI
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.StockBlue
import com.example.ui.theme.StockRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.getNotoSansKrTypeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 1. Drawing UX: Portfolio Asset Trajectory & Donut Ring for MarketWatch Bento Header
 */
@Composable
fun PortfolioPulseDrawingCanvas(
    isPnlUp: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isPnlUp) NeonGreen else NeonRed
    val context = LocalContext.current
    val customTypeface = getNotoSansKrTypeface(context)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left: Smooth Bezier Portfolio Growth Curve
        val curveWidth = w * 0.68f
        val pts = listOf(
            Offset(0f, h * 0.78f),
            Offset(curveWidth * 0.22f, h * 0.62f),
            Offset(curveWidth * 0.42f, h * 0.70f),
            Offset(curveWidth * 0.68f, h * 0.34f),
            Offset(curveWidth * 0.85f, h * 0.42f),
            Offset(curveWidth, h * 0.16f)
        )

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.lastIndex) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(curveWidth, h)
            lineTo(0f, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.26f), Color.Transparent),
                startY = 0f,
                endY = h
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Glowing Clay Endpoint Bead
        val tip = pts.last()
        drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = tip)
        drawCircle(color = ClaySurfaceBright, radius = 5.5.dp.toPx(), center = tip)
        drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = tip)

        // Right: Mini Clay Allocation Ring (국내 58% / 미국 30% / 현금 12%)
        val ringDiameter = (minOf(h * 0.86f, w * 0.26f)).coerceAtLeast(24f)
        val ringCenter = Offset(w - ringDiameter / 2f - 4.dp.toPx(), h / 2f)
        val topLeft = Offset(ringCenter.x - ringDiameter / 2f, ringCenter.y - ringDiameter / 2f)
        val arcSize = Size(ringDiameter, ringDiameter)
        val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)

        drawArc(
            color = ClaySurfaceRecessed,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawArc(
            color = NeonCyan,
            startAngle = -90f,
            sweepAngle = 205f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawArc(
            color = NeonPurple,
            startAngle = 125f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawArc(
            color = NeonGreen,
            startAngle = 240f,
            sweepAngle = 22f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )

        val labelPaint = android.graphics.Paint().apply {
            color = TextPrimary.toArgb()
            textSize = 9.5.sp.toPx()
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            typeface = customTypeface
        }
        drawContext.canvas.nativeCanvas.drawText(
            "분산",
            ringCenter.x,
            ringCenter.y + 3.5.dp.toPx(),
            labelPaint
        )
    }
}

/**
 * 2. Drawing UX: Mini Bezier Sparkline inside Market Heatmap Index Tiles
 */
@Composable
fun IndexMiniSparklineCanvas(
    isUp: Boolean,
    prices: List<Double> = emptyList(),
    modifier: Modifier = Modifier
) {
    val strokeColor = if (isUp) NeonGreen else NeonRed
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pts = if (prices.size >= 2) {
            val minP = prices.minOrNull() ?: 0.0
            val maxP = prices.maxOrNull() ?: 1.0
            val range = (maxP - minP).takeIf { it > 0.0 } ?: 1.0
            val stepX = (w - 6f) / (prices.size - 1).coerceAtLeast(1)
            prices.mapIndexed { idx, p ->
                val norm = ((p - minP) / range).toFloat().coerceIn(0f, 1f)
                val y = h * 0.84f - norm * (h * 0.64f)
                Offset(3f + idx * stepX, y)
            }
        } else if (isUp) {
            listOf(
                Offset(2f, h * 0.80f),
                Offset(w * 0.30f, h * 0.58f),
                Offset(w * 0.62f, h * 0.68f),
                Offset(w - 4f, h * 0.22f)
            )
        } else {
            listOf(
                Offset(2f, h * 0.24f),
                Offset(w * 0.32f, h * 0.45f),
                Offset(w * 0.64f, h * 0.32f),
                Offset(w - 4f, h * 0.80f)
            )
        }
        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.lastIndex) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val mx = (p0.x + p1.x) / 2f
                cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
            }
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(color = strokeColor, radius = 2.5.dp.toPx(), center = pts.last())
    }
}

/**
 * 3. Drawing UX: Sculpted 3D Clay Day Price Range Tube (Low -> Open -> Current -> High)
 */
@Composable
fun PriceRangeTubeCanvas(
    open: Double,
    high: Double,
    low: Double,
    current: Double,
    isRising: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isRising) StockRed else StockBlue
    val range = (high - low).takeIf { it > 0 } ?: 1.0
    val openRatio = ((open - low) / range).toFloat().coerceIn(0.02f, 0.98f)
    val currRatio = ((current - low) / range).toFloat().coerceIn(0.04f, 0.96f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("일중 저가 → 고가 포지션", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
            Text(
                text = "현재 위치 ${(currRatio * 100).toInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val w = size.width
            val h = size.height
            val trackH = 10.dp.toPx()
            val trackTop = (h - trackH) / 2f

            // Recessed clay tube
            drawRoundRect(
                color = ClaySurfaceRecessed,
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
            // Active fill from open to current
            val startX = minOf(openRatio, currRatio) * w
            val endX = maxOf(openRatio, currRatio) * w
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(accent.copy(alpha = 0.5f), accent)
                ),
                topLeft = Offset(startX, trackTop),
                size = Size((endX - startX).coerceAtLeast(trackH), trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )

            // Open price vertical tick
            val ox = openRatio * w
            drawLine(
                color = TextMuted,
                start = Offset(ox, 2.dp.toPx()),
                end = Offset(ox, h - 2.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Glowing clay bead at current price
            val cx = currRatio * w
            val cy = h / 2f
            drawCircle(color = accent.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = ClaySurfaceBright, radius = 7.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = accent, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

/**
 * 4. Drawing UX: Semi-circular Clay Speedometer Gauge for RSI(14)
 */
@Composable
fun RsiSpeedometerGaugeCanvas(
    rsi: Double,
    modifier: Modifier = Modifier
) {
    val clamped = rsi.coerceIn(0.0, 100.0).toFloat()
    val statusColor = when {
        clamped >= 70f -> NeonRed
        clamped <= 30f -> NeonGreen
        else -> BrandPrimary
    }

    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 11.dp.toPx()
            val arcDiameter = minOf(size.width - strokeW, (size.height - strokeW) * 1.9f)
            val left = (size.width - arcDiameter) / 2f
            val top = size.height - arcDiameter / 2f - strokeW * 0.4f
            val arcSize = Size(arcDiameter, arcDiameter)
            val arcStroke = Stroke(width = strokeW, cap = StrokeCap.Round)

            // Base recessed clay arc
            drawArc(
                color = ClaySurfaceRecessed,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = arcStroke
            )
            // Oversold zone (0..30 => 180..234)
            drawArc(
                color = NeonGreen.copy(alpha = 0.45f),
                startAngle = 182f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = arcStroke
            )
            // Neutral zone (30..70)
            drawArc(
                color = BrandPrimary.copy(alpha = 0.28f),
                startAngle = 236f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = arcStroke
            )
            // Overbought zone (70..100)
            drawArc(
                color = NeonRed.copy(alpha = 0.45f),
                startAngle = 308f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = arcStroke
            )

            // Needle angle (-180 deg to 0 deg)
            val angleDeg = 180.0 + (clamped / 100.0) * 180.0
            val rad = angleDeg * PI / 180.0
            val center = Offset(size.width / 2f, top + arcDiameter / 2f)
            val needleLen = arcDiameter / 2f - strokeW * 0.6f
            val tip = Offset(
                center.x + (needleLen * cos(rad)).toFloat(),
                center.y + (needleLen * sin(rad)).toFloat()
            )

            drawLine(
                color = statusColor,
                start = center,
                end = tip,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = ClaySurfaceBright, radius = 6.dp.toPx(), center = center)
            drawCircle(color = statusColor, radius = 3.5.dp.toPx(), center = center)
        }
    }
}

/**
 * 5. Drawing UX: Moving Average Ribbon Alignment Diagram
 */
@Composable
fun MaAlignmentDiagramCanvas(
    ma5: Double?,
    ma20: Double?,
    ma60: Double?,
    modifier: Modifier = Modifier
) {
    val isGolden = (ma5 != null && ma20 != null && ma5 > ma20)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Draw 3 smooth Bezier ribbons reflecting trend alignment
        fun drawRibbon(startY: Float, midY: Float, endY: Float, color: Color) {
            val path = Path().apply {
                moveTo(4f, startY)
                cubicTo(w * 0.35f, midY, w * 0.65f, endY * 0.9f, w - 4f, endY)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        if (isGolden) {
            drawRibbon(h * 0.78f, h * 0.72f, h * 0.64f, IndicatorMA60)
            drawRibbon(h * 0.70f, h * 0.56f, h * 0.42f, IndicatorMA20)
            drawRibbon(h * 0.84f, h * 0.45f, h * 0.16f, IndicatorMA5)
            drawCircle(color = IndicatorMA5, radius = 4.dp.toPx(), center = Offset(w - 4f, h * 0.16f))
        } else {
            drawRibbon(h * 0.28f, h * 0.32f, h * 0.38f, IndicatorMA60)
            drawRibbon(h * 0.38f, h * 0.48f, h * 0.58f, IndicatorMA20)
            drawRibbon(h * 0.22f, h * 0.58f, h * 0.84f, IndicatorMA5)
            drawCircle(color = IndicatorMA5, radius = 4.dp.toPx(), center = Offset(w - 4f, h * 0.84f))
        }
    }
}

/**
 * 6. Drawing UX: Elliott Wave Blueprint Schematic + Active Phase Highlight
 */
@Composable
fun ElliottWaveBlueprintCanvas(
    result: ElliottWaveResult,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTypeface = getNotoSansKrTypeface(context)
    val activeIdx = when (result.currentPhase) {
        WavePhase.WAVE_1_START -> 1
        WavePhase.WAVE_2_PULLBACK -> 2
        WavePhase.WAVE_3_IMPULSE -> 3
        WavePhase.WAVE_4_CONSOLIDATION -> 4
        WavePhase.WAVE_5_CLIMAX -> 5
        WavePhase.WAVE_A_CORRECTION -> 6
        WavePhase.WAVE_B_REBOUND -> 7
        WavePhase.WAVE_C_COMPLETION -> 8
        WavePhase.CONSOLIDATION -> 3
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = 16.dp.toPx()
        val padY = 16.dp.toPx()
        val uw = w - padX * 2
        val uh = h - padY * 2

        val schematicPts = listOf(
            Offset(padX + uw * 0.00f, padY + uh * 0.88f) to "0",
            Offset(padX + uw * 0.12f, padY + uh * 0.58f) to "1",
            Offset(padX + uw * 0.22f, padY + uh * 0.74f) to "2",
            Offset(padX + uw * 0.44f, padY + uh * 0.14f) to "3",
            Offset(padX + uw * 0.56f, padY + uh * 0.36f) to "4",
            Offset(padX + uw * 0.70f, padY + uh * 0.06f) to "5",
            Offset(padX + uw * 0.80f, padY + uh * 0.44f) to "A",
            Offset(padX + uw * 0.89f, padY + uh * 0.26f) to "B",
            Offset(padX + uw * 1.00f, padY + uh * 0.60f) to "C"
        )

        // Horizontal Wave 1 peak guide (Inviolable overlap reference)
        val wave1Y = schematicPts[1].first.y
        drawLine(
            color = NeonCyan.copy(alpha = 0.28f),
            start = Offset(padX, wave1Y),
            end = Offset(w - padX, wave1Y),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )

        // Impulse path (0..5)
        val impulsePath = Path().apply {
            moveTo(schematicPts[0].first.x, schematicPts[0].first.y)
            for (i in 1..5) lineTo(schematicPts[i].first.x, schematicPts[i].first.y)
        }
        drawPath(
            path = impulsePath,
            color = NeonCyan.copy(alpha = 0.25f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = impulsePath,
            color = NeonCyan,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Correction path (5..C)
        val corrPath = Path().apply {
            moveTo(schematicPts[5].first.x, schematicPts[5].first.y)
            for (i in 6..8) lineTo(schematicPts[i].first.x, schematicPts[i].first.y)
        }
        drawPath(
            path = corrPath,
            color = NeonAmber.copy(alpha = 0.85f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val labelPaint = android.graphics.Paint().apply {
            textSize = 9.sp.toPx()
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            typeface = customTypeface
        }

        schematicPts.forEachIndexed { idx, (pt, label) ->
            val isActive = idx == activeIdx
            val dotColor = when {
                idx <= 5 -> if (idx % 2 == 1) NeonGreen else NeonCyan
                else -> NeonRed
            }
            if (isActive) {
                drawCircle(color = dotColor.copy(alpha = 0.28f), radius = 12.dp.toPx(), center = pt)
                drawCircle(color = ClaySurfaceBright, radius = 8.dp.toPx(), center = pt)
                drawCircle(color = dotColor, radius = 6.dp.toPx(), center = pt)
            } else {
                drawCircle(color = ClaySurfaceBright, radius = 6.dp.toPx(), center = pt)
                drawCircle(color = dotColor.copy(alpha = 0.85f), radius = 4.dp.toPx(), center = pt)
            }
            labelPaint.color = (if (isActive) Color.White else TextPrimary).toArgb()
            drawContext.canvas.nativeCanvas.drawText(label, pt.x, pt.y + 3.dp.toPx(), labelPaint)
        }
    }
}

/**
 * 7. Drawing UX: Geometric Mini Schematic for each of the 3 Elliott Wave Inviolable Rules
 *    index 0 = Rule 1 (Wave 2 > Wave 0)
 *    index 1 = Rule 2 (Wave 3 not shortest)
 *    index 2 = Rule 3 (Wave 4 > Wave 1 high)
 */
@Composable
fun InviolableRuleMiniDiagramCanvas(
    ruleIndex: Int,
    isSatisfied: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isSatisfied) NeonGreen else NeonRed
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 4.dp.toPx()

        drawRoundRect(
            color = ClaySurfaceRecessed.copy(alpha = 0.7f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )

        when (ruleIndex) {
            0 -> {
                // Rule 1: Wave 2 low stays above Wave 0 floor
                val floorY = h - pad - 4.dp.toPx()
                drawLine(
                    color = TextMuted.copy(alpha = 0.6f),
                    start = Offset(pad, floorY),
                    end = Offset(w - pad, floorY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                )
                val p0 = Offset(pad + 2f, floorY)
                val p1 = Offset(w * 0.45f, pad + 5.dp.toPx())
                val p2 = Offset(w - pad - 3f, if (isSatisfied) floorY - 7.dp.toPx() else h - 2.dp.toPx())
                val path = Path().apply {
                    moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y)
                }
                drawPath(path, color = activeColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color = activeColor, radius = 3.dp.toPx(), center = p2)
            }
            1 -> {
                // Rule 2: 3 vertical wave length comparison bars (W1, W3, W5)
                val barW = (w - pad * 4) / 3f
                val h1 = (h - pad * 2) * 0.55f
                val h3 = if (isSatisfied) (h - pad * 2) * 0.92f else (h - pad * 2) * 0.30f
                val h5 = (h - pad * 2) * 0.62f

                drawRoundRect(
                    color = NeonCyan.copy(alpha = 0.6f),
                    topLeft = Offset(pad, h - pad - h1),
                    size = Size(barW, h1),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(pad * 2 + barW, h - pad - h3),
                    size = Size(barW, h3),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = NeonCyan.copy(alpha = 0.6f),
                    topLeft = Offset(pad * 3 + barW * 2, h - pad - h5),
                    size = Size(barW, h5),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
            else -> {
                // Rule 3: Wave 4 low stays above Wave 1 high ceiling
                val w1HighY = h * 0.56f
                drawLine(
                    color = NeonCyan.copy(alpha = 0.6f),
                    start = Offset(pad, w1HighY),
                    end = Offset(w - pad, w1HighY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                )
                val p0 = Offset(pad, h - pad)
                val p1 = Offset(w * 0.25f, w1HighY)
                val p2 = Offset(w * 0.42f, h - pad - 4.dp.toPx())
                val p3 = Offset(w * 0.68f, pad + 3.dp.toPx())
                val p4 = Offset(w - pad, if (isSatisfied) w1HighY - 7.dp.toPx() else h - pad - 2.dp.toPx())
                val path = Path().apply {
                    moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y)
                }
                drawPath(path, color = activeColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color = activeColor, radius = 3.dp.toPx(), center = p4)
            }
        }
    }
}

/**
 * 8. Drawing UX: Live Reactive Condition Blueprint for RuleBuilderScreen & BacktestScreen
 */
@Composable
fun RuleConditionBlueprintCanvas(
    ruleType: RuleType,
    thresholdValue: Double,
    param1: Int = 5,
    param2: Int = 20,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTypeface = getNotoSansKrTypeface(context)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = 14.dp.toPx()
        val padY = 14.dp.toPx()
        val uw = w - padX * 2
        val uh = h - padY * 2

        // Soft recessed clay blueprint background
        drawRoundRect(
            color = ClaySurfaceRecessed.copy(alpha = 0.72f),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )

        // Subtle blueprint grid
        val gridPaintColor = ClayOuterShadow.copy(alpha = 0.28f)
        for (i in 1..3) {
            val gy = padY + uh * (i / 4f)
            drawLine(gridPaintColor, Offset(padX, gy), Offset(w - padX, gy), strokeWidth = 1f)
        }

        val labelPaint = android.graphics.Paint().apply {
            color = TextPrimary.toArgb()
            textSize = 10.sp.toPx()
            isFakeBoldText = true
            isAntiAlias = true
            typeface = customTypeface
        }

        when (ruleType) {
            RuleType.MA_GOLDEN_CROSS, RuleType.MA_DEAD_CROSS -> {
                val isGolden = ruleType == RuleType.MA_GOLDEN_CROSS
                val fastSlope = (1f - (param1.coerceIn(2, 30) / 35f)) * 0.25f
                val slowCurve = Path().apply {
                    moveTo(padX, padY + uh * (if (isGolden) 0.56f else 0.44f))
                    cubicTo(
                        padX + uw * 0.35f, padY + uh * 0.52f,
                        padX + uw * 0.65f, padY + uh * 0.48f,
                        w - padX, padY + uh * (if (isGolden) 0.42f else 0.58f)
                    )
                }
                val fastCurve = Path().apply {
                    moveTo(padX, padY + uh * (if (isGolden) 0.82f else 0.20f))
                    cubicTo(
                        padX + uw * 0.35f, padY + uh * (if (isGolden) 0.72f - fastSlope else 0.28f + fastSlope),
                        padX + uw * 0.65f, padY + uh * (if (isGolden) 0.30f else 0.70f),
                        w - padX, padY + uh * (if (isGolden) 0.16f else 0.84f)
                    )
                }
                drawPath(slowCurve, color = IndicatorMA20, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                drawPath(fastCurve, color = IndicatorMA5, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))

                val crossPt = Offset(padX + uw * 0.52f, padY + uh * 0.49f)
                val burstColor = if (isGolden) NeonGreen else NeonRed
                drawCircle(color = burstColor.copy(alpha = 0.25f), radius = 13.dp.toPx(), center = crossPt)
                drawCircle(color = ClaySurfaceBright, radius = 6.dp.toPx(), center = crossPt)
                drawCircle(color = burstColor, radius = 4.dp.toPx(), center = crossPt)

                drawContext.canvas.nativeCanvas.drawText(
                    "${param1}일선 × ${param2}일선 ${if (isGolden) "상향 돌파" else "하향 이탈"}",
                    padX + 4f,
                    padY + 12.dp.toPx(),
                    labelPaint
                )
            }

            RuleType.RSI_OVERSOLD, RuleType.RSI_OVERBOUGHT -> {
                val isOversold = ruleType == RuleType.RSI_OVERSOLD
                val normY = 1f - (thresholdValue.toFloat().coerceIn(10f, 90f) / 100f)
                val lineY = padY + uh * normY
                val accent = if (isOversold) NeonGreen else NeonRed

                drawLine(
                    color = accent,
                    start = Offset(padX, lineY),
                    end = Offset(w - padX, lineY),
                    strokeWidth = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )

                val rsiPath = Path().apply {
                    if (isOversold) {
                        moveTo(padX, padY + uh * 0.30f)
                        cubicTo(padX + uw * 0.3f, padY + uh * 0.45f, padX + uw * 0.55f, lineY + 18.dp.toPx(), padX + uw * 0.72f, lineY + 10.dp.toPx())
                        lineTo(w - padX, padY + uh * 0.46f)
                    } else {
                        moveTo(padX, padY + uh * 0.72f)
                        cubicTo(padX + uw * 0.3f, padY + uh * 0.55f, padX + uw * 0.55f, lineY - 18.dp.toPx(), padX + uw * 0.72f, lineY - 10.dp.toPx())
                        lineTo(w - padX, padY + uh * 0.52f)
                    }
                }
                drawPath(rsiPath, color = IndicatorRSI, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
                val triggerPt = Offset(padX + uw * 0.65f, lineY)
                drawCircle(color = accent.copy(alpha = 0.25f), radius = 11.dp.toPx(), center = triggerPt)
                drawCircle(color = accent, radius = 4.5.dp.toPx(), center = triggerPt)

                drawContext.canvas.nativeCanvas.drawText(
                    "임계선 RSI ${thresholdValue.toInt()}",
                    padX + 4f,
                    (lineY - 6.dp.toPx()).coerceAtLeast(padY + 10.dp.toPx()),
                    labelPaint
                )
            }

            RuleType.BOLLINGER_LOWER_TOUCH, RuleType.BOLLINGER_UPPER_BREAK -> {
                val isLower = ruleType == RuleType.BOLLINGER_LOWER_TOUCH
                val upper = Path().apply {
                    moveTo(padX, padY + uh * 0.20f)
                    cubicTo(padX + uw * 0.4f, padY + uh * 0.14f, padX + uw * 0.7f, padY + uh * 0.24f, w - padX, padY + uh * 0.18f)
                }
                val lower = Path().apply {
                    moveTo(padX, padY + uh * 0.80f)
                    cubicTo(padX + uw * 0.4f, padY + uh * 0.86f, padX + uw * 0.7f, padY + uh * 0.76f, w - padX, padY + uh * 0.82f)
                }
                drawPath(upper, color = IndicatorBollinger.copy(alpha = 0.7f), style = Stroke(width = 2.dp.toPx()))
                drawPath(lower, color = IndicatorBollinger.copy(alpha = 0.7f), style = Stroke(width = 2.dp.toPx()))

                val pricePath = Path().apply {
                    moveTo(padX, padY + uh * 0.50f)
                    if (isLower) {
                        cubicTo(padX + uw * 0.3f, padY + uh * 0.60f, padX + uw * 0.52f, padY + uh * 0.84f, padX + uw * 0.68f, padY + uh * 0.82f)
                        lineTo(w - padX, padY + uh * 0.46f)
                    } else {
                        cubicTo(padX + uw * 0.3f, padY + uh * 0.40f, padX + uw * 0.52f, padY + uh * 0.18f, padX + uw * 0.68f, padY + uh * 0.15f)
                        lineTo(w - padX, padY + uh * 0.12f)
                    }
                }
                val accent = if (isLower) NeonGreen else NeonRed
                drawPath(pricePath, color = accent, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
                val touchPt = Offset(padX + uw * 0.66f, padY + uh * (if (isLower) 0.81f else 0.17f))
                drawCircle(color = accent.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = touchPt)
                drawCircle(color = accent, radius = 4.5.dp.toPx(), center = touchPt)
            }

            RuleType.VOLUME_SURGE -> {
                val bars = 7
                val barGap = 8.dp.toPx()
                val barW = (uw - barGap * (bars - 1)) / bars
                val mult = thresholdValue.toFloat().coerceIn(1.2f, 10f)
                val surgeRatio = (0.35f + (mult / 10f) * 0.60f).coerceIn(0.45f, 0.96f)
                for (i in 0 until bars) {
                    val isLast = i == bars - 1
                    val ratio = if (isLast) surgeRatio else listOf(0.26f, 0.34f, 0.22f, 0.38f, 0.29f, 0.31f)[i]
                    val bh = uh * ratio
                    val x = padX + i * (barW + barGap)
                    drawRoundRect(
                        color = if (isLast) NeonCyan else ClayOuterShadow.copy(alpha = 0.55f),
                        topLeft = Offset(x, padY + uh - bh),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                }
                val avgY = padY + uh * 0.68f
                drawLine(
                    color = NeonAmber,
                    start = Offset(padX, avgY),
                    end = Offset(w - padX, avgY),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
                drawContext.canvas.nativeCanvas.drawText(
                    "평균 거래량 × %.1f배 돌파".format(thresholdValue),
                    padX + 4f,
                    padY + 12.dp.toPx(),
                    labelPaint
                )
            }

            RuleType.ELLIOTT_WAVE_3_IMPULSE, RuleType.ELLIOTT_WAVE_4_PULLBACK, RuleType.ELLIOTT_WAVE_5_TOP -> {
                val pts = listOf(
                    Offset(padX, padY + uh * 0.88f),
                    Offset(padX + uw * 0.18f, padY + uh * 0.58f),
                    Offset(padX + uw * 0.30f, padY + uh * 0.72f),
                    Offset(padX + uw * 0.60f, padY + uh * 0.16f),
                    Offset(padX + uw * 0.74f, padY + uh * 0.36f),
                    Offset(w - padX, padY + uh * 0.08f)
                )
                val wavePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(wavePath, color = NeonCyan, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val targetIdx = when (ruleType) {
                    RuleType.ELLIOTT_WAVE_3_IMPULSE -> 3
                    RuleType.ELLIOTT_WAVE_4_PULLBACK -> 4
                    else -> 5
                }
                val focus = pts[targetIdx]
                val focusColor = when (ruleType) {
                    RuleType.ELLIOTT_WAVE_3_IMPULSE -> NeonGreen
                    RuleType.ELLIOTT_WAVE_4_PULLBACK -> NeonCyan
                    else -> NeonRed
                }
                drawCircle(color = focusColor.copy(alpha = 0.25f), radius = 14.dp.toPx(), center = focus)
                drawCircle(color = ClaySurfaceBright, radius = 7.dp.toPx(), center = focus)
                drawCircle(color = focusColor, radius = 5.dp.toPx(), center = focus)
                drawContext.canvas.nativeCanvas.drawText(
                    ruleType.title,
                    padX + 4f,
                    padY + 12.dp.toPx(),
                    labelPaint
                )
            }

            RuleType.CUSTOM_EXPRESSION -> {
                // Multi-clause AST node schematic for Agent-built custom expressions
                val node1 = Offset(padX + uw * 0.14f, padY + uh * 0.48f)
                val node2 = Offset(padX + uw * 0.14f, padY + uh * 0.84f)
                val gateNode = Offset(padX + uw * 0.54f, padY + uh * 0.66f)
                val triggerNode = Offset(w - padX - uw * 0.08f, padY + uh * 0.66f)

                val p1 = Path().apply {
                    moveTo(node1.x, node1.y)
                    cubicTo(padX + uw * 0.34f, node1.y, padX + uw * 0.34f, gateNode.y, gateNode.x, gateNode.y)
                }
                val p2 = Path().apply {
                    moveTo(node2.x, node2.y)
                    cubicTo(padX + uw * 0.34f, node2.y, padX + uw * 0.34f, gateNode.y, gateNode.x, gateNode.y)
                }
                drawPath(p1, color = NeonCyan.copy(alpha = 0.85f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                drawPath(p2, color = NeonGreen.copy(alpha = 0.85f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                drawLine(
                    color = NeonGreen,
                    start = gateNode,
                    end = triggerNode,
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                listOf(node1 to NeonCyan, node2 to NeonGreen, gateNode to NeonAmber, triggerNode to NeonGreen).forEach { (pt, col) ->
                    drawCircle(color = col.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = pt)
                    drawCircle(color = ClaySurfaceBright, radius = 5.5.dp.toPx(), center = pt)
                    drawCircle(color = col, radius = 3.8.dp.toPx(), center = pt)
                }
                drawContext.canvas.nativeCanvas.drawText(
                    "AGENT AST · COMPOSITE EXPRESSION",
                    padX + 4f,
                    padY + 12.dp.toPx(),
                    labelPaint
                )
            }

            else -> {
                // Price or Change-Rate Breakout Preview
                val isUpRule = ruleType == RuleType.PRICE_ABOVE || ruleType == RuleType.CHANGE_RATE_SURGE
                val accent = if (isUpRule) NeonGreen else NeonRed
                val targetY = padY + uh * (if (isUpRule) 0.34f else 0.66f)
                drawLine(
                    color = accent,
                    start = Offset(padX, targetY),
                    end = Offset(w - padX, targetY),
                    strokeWidth = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
                val pricePath = Path().apply {
                    if (isUpRule) {
                        moveTo(padX, padY + uh * 0.78f)
                        cubicTo(padX + uw * 0.32f, padY + uh * 0.65f, padX + uw * 0.55f, padY + uh * 0.45f, w - padX, padY + uh * 0.16f)
                    } else {
                        moveTo(padX, padY + uh * 0.22f)
                        cubicTo(padX + uw * 0.32f, padY + uh * 0.35f, padX + uw * 0.55f, padY + uh * 0.55f, w - padX, padY + uh * 0.84f)
                    }
                }
                drawPath(pricePath, color = accent, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))
                val crossPt = Offset(padX + uw * 0.64f, targetY)
                drawCircle(color = accent.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = crossPt)
                drawCircle(color = accent, radius = 4.5.dp.toPx(), center = crossPt)
                drawContext.canvas.nativeCanvas.drawText(
                    ruleType.title,
                    padX + 4f,
                    padY + 12.dp.toPx(),
                    labelPaint
                )
            }
        }
    }
}

/**
 * 9. Drawing UX: Visual Cooldown Timeline Indicator
 */
@Composable
fun CooldownTimelineCanvas(
    cooldownMinutes: Int,
    modifier: Modifier = Modifier
) {
    val ratio = when (cooldownMinutes) {
        5 -> 0.18f
        15 -> 0.34f
        30 -> 0.52f
        60 -> 0.74f
        else -> 0.94f
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val y = h * 0.55f
        val barW = w - 24.dp.toPx()
        val startX = 12.dp.toPx()

        drawRoundRect(
            color = ClaySurfaceRecessed,
            topLeft = Offset(startX, y - 4.dp.toPx()),
            size = Size(barW, 8.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(NeonCyan, NeonPurple)),
            topLeft = Offset(startX, y - 4.dp.toPx()),
            size = Size(barW * ratio, 8.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        // Trigger dot
        drawCircle(color = NeonGreen, radius = 6.dp.toPx(), center = Offset(startX, y))
        // Ready dot
        val readyX = startX + barW * ratio
        drawCircle(color = ClaySurfaceBright, radius = 7.dp.toPx(), center = Offset(readyX, y))
        drawCircle(color = NeonCyan, radius = 4.5.dp.toPx(), center = Offset(readyX, y))
    }
}

/**
 * 10. Drawing UX: Circular Clay Donut Gauge for Win Rate in BacktestScreen
 */
@Composable
fun WinRateDonutGaugeCanvas(
    winRatePct: Double,
    modifier: Modifier = Modifier
) {
    val ratio = (winRatePct / 100.0).toFloat().coerceIn(0f, 1f)
    val color = if (winRatePct >= 50.0) NeonGreen else StockBlue
    Canvas(modifier = modifier) {
        val stroke = 7.dp.toPx()
        val d = minOf(size.width, size.height) - stroke
        val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        drawArc(
            color = ClaySurfaceRecessed,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = tl,
            size = Size(d, d),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * ratio,
            useCenter = false,
            topLeft = tl,
            size = Size(d, d),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * 11. Drawing UX: Visual System Architecture Node-and-Pipeline Blueprint for ArchitectureDocsDialog
 */
@Composable
fun SystemArchitectureDiagramCanvas(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTypeface = getNotoSansKrTypeface(context)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 12.dp.toPx()

        drawRoundRect(
            color = ClaySurfaceRecessed.copy(alpha = 0.72f),
            cornerRadius = CornerRadius(18.dp.toPx())
        )

        val nodes = listOf(
            Triple(Offset(w * 0.18f, h * 0.30f), "시세 스트림", NeonCyan),
            Triple(Offset(w * 0.50f, h * 0.30f), "지표/파동 엔진", NeonPurple),
            Triple(Offset(w * 0.82f, h * 0.30f), "조건 평가기", NeonGreen),
            Triple(Offset(w * 0.34f, h * 0.74f), "Room 로컬DB", NeonAmber),
            Triple(Offset(w * 0.68f, h * 0.74f), "알림/백테스트", NeonRed)
        )

        val edges = listOf(0 to 1, 1 to 2, 1 to 3, 2 to 4, 3 to 4)
        edges.forEach { (fromIdx, toIdx) ->
            val a = nodes[fromIdx].first
            val b = nodes[toIdx].first
            drawLine(
                color = ClayOuterShadow.copy(alpha = 0.85f),
                start = a,
                end = b,
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
            )
        }

        val textPaint = android.graphics.Paint().apply {
            color = TextPrimary.toArgb()
            textSize = 9.5.sp.toPx()
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            typeface = customTypeface
        }

        val boxW = 74.dp.toPx()
        val boxH = 34.dp.toPx()
        nodes.forEach { (center, title, accent) ->
            val tl = Offset(center.x - boxW / 2f, center.y - boxH / 2f)
            drawRoundRect(
                color = ClayOuterShadow.copy(alpha = 0.3f),
                topLeft = Offset(tl.x + 2.dp.toPx(), tl.y + 3.dp.toPx()),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
            drawRoundRect(
                color = ClaySurfaceBright,
                topLeft = tl,
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.75f),
                topLeft = tl,
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawContext.canvas.nativeCanvas.drawText(
                title,
                center.x,
                center.y + 3.5.dp.toPx(),
                textPaint
            )
        }
    }
}
