package com.example.ui.components

import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ElliottWaveEngine
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.ElliottWaveResult
import com.example.model.MarketType
import com.example.model.Stock
import com.example.model.WavePhase
import com.example.model.WavePoint
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayButter
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayLavender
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
import com.example.ui.theme.IndicatorMACD
import com.example.ui.theme.IndicatorRSI
import com.example.ui.theme.IndicatorSignal
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.AppDesignTokens
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.themedSurfaceCard
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.StockBlue
import com.example.ui.theme.StockRed
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.getNotoSansKrTypeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class SubIndicatorType(val label: String) {
    VOLUME("거래량"),
    RSI("RSI"),
    MACD("MACD")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CandlestickChart(
    stock: Stock,
    candles: List<CalculatedCandle>,
    selectedTimeframe: ChartTimeframe,
    onTimeframeSelected: (ChartTimeframe) -> Unit,
    customDays: Int = 3,
    onCustomDaysChanged: (Int) -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryLoad: (() -> Unit)? = null,
    avgBuyPrice: Double? = null,
    alertTargetPrices: List<Pair<String, Double>> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val customTypeface = remember(context) { getNotoSansKrTypeface(context) }
    val tokens = LocalAppTokens.current

    var showMA by remember { mutableStateOf(false) }
    var showBollinger by remember { mutableStateOf(false) }
    var showElliottWave by remember { mutableStateOf(true) }
    var selectedSubIndicator by remember { mutableStateOf(SubIndicatorType.VOLUME) }
    var scrubIndex by remember { mutableStateOf<Int?>(null) }
    var isCrosshairMode by remember { mutableStateOf(false) }
    var visibleBarCount by remember(stock.symbol, selectedTimeframe) {
        mutableIntStateOf(ChartViewportMath.DEFAULT_VISIBLE_BARS)
    }
    var panOffsetFromEnd by remember(stock.symbol, selectedTimeframe) {
        mutableIntStateOf(0)
    }
    var isElliottDetailsExpanded by remember { mutableStateOf(false) }
    var showCustomDaysDialog by remember { mutableStateOf(false) }

    val visibleRange = remember(candles.size, visibleBarCount, panOffsetFromEnd) {
        ChartViewportMath.computeVisibleWindow(
            totalBars = candles.size,
            visibleBars = visibleBarCount,
            offsetFromEnd = panOffsetFromEnd
        )
    }
    val visibleCandles = remember(candles, visibleRange) {
        if (visibleRange.isEmpty()) emptyList() else candles.subList(visibleRange.first, visibleRange.last + 1)
    }
    val elliottWaveResult = remember(visibleCandles) {
        ElliottWaveEngine.analyzeElliottWaves(visibleCandles)
    }

    if (showCustomDaysDialog) {
        CustomDaysIntervalDialog(
            currentDays = customDays,
            onDismiss = { showCustomDaysDialog = false },
            onApply = { newDays ->
                onCustomDaysChanged(newDays)
                onTimeframeSelected(ChartTimeframe.CUSTOM_DAYS)
                showCustomDaysDialog = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurfaceCard()
            .padding(14.dp)
            .testTag("candlestick_chart_container")
    ) {
        // 1. Timeframe Pills & Sub-Indicator Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartTimeframe.values().forEach { tf ->
                    val isSelected = tf == selectedTimeframe
                    val isCustom = tf == ChartTimeframe.CUSTOM_DAYS
                    val label = if (isCustom) "${customDays}일" else tf.label

                    ClayChip(
                        selected = isSelected,
                        onClick = {
                            if (isCustom) {
                                if (isSelected) showCustomDaysDialog = true else onTimeframeSelected(tf)
                            } else {
                                onTimeframeSelected(tf)
                            }
                        },
                        selectedColor = BrandPrimary,
                        unselectedColor = ClaySurfaceBright,
                        selectedContentColor = Color(0xFF041210),
                        unselectedContentColor = if (isCustom) BrandPrimary else TextSecondary,
                        cornerRadius = 4.dp,
                        contentPadding = PaddingValues(horizontal = if (isCustom) 8.dp else 9.dp, vertical = 5.dp),
                        modifier = Modifier.testTag("tf_button_${tf.name}")
                    ) {
                        if (isCustom) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "설정",
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected || isCustom) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                modifier = Modifier
                    .clayRecessed(cornerRadius = 12.dp, baseColor = ClaySurfaceRecessed)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SubIndicatorType.values().forEach { sub ->
                    val isSelected = sub == selectedSubIndicator
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isSelected) ClaySurfaceBright else Color.Transparent)
                            .clickable { selectedSubIndicator = sub }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                            .testTag("sub_indicator_${sub.name}")
                    ) {
                        Text(
                            text = sub.label,
                            color = if (isSelected) BrandPrimary else TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Technical Overlay Indicator Clay Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayChip(
                selected = showElliottWave,
                onClick = { showElliottWave = !showElliottWave },
                selectedColor = ClaySky,
                unselectedColor = ClaySurfaceBright,
                selectedContentColor = BrandPrimary,
                unselectedContentColor = TextSecondary,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                modifier = Modifier.testTag("toggle_elliott_pill")
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (showElliottWave) BrandPrimary else TextMuted))
                Spacer(modifier = Modifier.width(5.dp))
                Text(text = "엘리엇 파동 (1-5/ABC)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            ClayChip(
                selected = showMA,
                onClick = { showMA = !showMA },
                selectedColor = ClayButter,
                unselectedColor = ClaySurfaceBright,
                selectedContentColor = IndicatorMA5,
                unselectedContentColor = TextMuted,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                modifier = Modifier.testTag("toggle_ma_pill")
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (showMA) IndicatorMA5 else TextMuted))
                Spacer(modifier = Modifier.width(4.dp))
                Text("MA (5/20/60)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            ClayChip(
                selected = showBollinger,
                onClick = { showBollinger = !showBollinger },
                selectedColor = ClayLavender,
                unselectedColor = ClaySurfaceBright,
                selectedContentColor = IndicatorBollinger,
                unselectedContentColor = TextMuted,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                modifier = Modifier.testTag("toggle_bb_pill")
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (showBollinger) IndicatorBollinger else TextMuted))
                Spacer(modifier = Modifier.width(4.dp))
                Text("볼린저밴드", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2.5 Interactive Zoom / Pan / Crosshair HUD Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        visibleBarCount = ChartViewportMath.applyZoom(visibleBarCount, 1.35f, candles.size)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceRecessed,
                    border = androidx.compose.foundation.BorderStroke(tokens.borderWidth, tokens.border),
                    modifier = Modifier.testTag("chart_zoom_in_btn")
                ) {
                    Text(
                        text = "+",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${visibleCandles.size}봉" + if (panOffsetFromEnd > 0) " · -${panOffsetFromEnd}" else "",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textSecondary
                )
                Surface(
                    onClick = {
                        visibleBarCount = ChartViewportMath.applyZoom(visibleBarCount, 0.72f, candles.size)
                        panOffsetFromEnd = ChartViewportMath.applyPan(panOffsetFromEnd, 0, candles.size, visibleBarCount)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceRecessed,
                    border = androidx.compose.foundation.BorderStroke(tokens.borderWidth, tokens.border),
                    modifier = Modifier.testTag("chart_zoom_out_btn")
                ) {
                    Text(
                        text = "−",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (visibleBarCount != ChartViewportMath.DEFAULT_VISIBLE_BARS || panOffsetFromEnd != 0) {
                    Surface(
                        onClick = {
                            visibleBarCount = ChartViewportMath.DEFAULT_VISIBLE_BARS
                            panOffsetFromEnd = 0
                            scrubIndex = null
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = tokens.surfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(tokens.borderWidth, tokens.borderHighlight)
                    ) {
                        Text(
                            text = "초기화",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = {
                    isCrosshairMode = !isCrosshairMode
                    if (!isCrosshairMode) scrubIndex = null
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                shape = RoundedCornerShape(tokens.controlRadius),
                color = if (isCrosshairMode) tokens.accent else tokens.surfaceRecessed,
                border = androidx.compose.foundation.BorderStroke(
                    tokens.borderWidth,
                    if (isCrosshairMode) tokens.accent else tokens.border
                ),
                modifier = Modifier.testTag("chart_crosshair_mode_btn")
            ) {
                Text(
                    text = if (isCrosshairMode) "십자선 ON" else "패닝/줌 · 십자선",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCrosshairMode) tokens.accentInk else tokens.textSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3. Scrub Info Tooltip Badge (OHLCV + RSI + MA, fully theme-token driven)
        if (scrubIndex != null && scrubIndex!! in visibleCandles.indices) {
            val scrubbed = visibleCandles[scrubIndex!!]
            val datePattern = when (selectedTimeframe) {
                ChartTimeframe.YEARLY -> "yyyy년"
                ChartTimeframe.MONTHLY -> "yyyy.MM"
                ChartTimeframe.WEEKLY, ChartTimeframe.DAILY, ChartTimeframe.D2, ChartTimeframe.D3, ChartTimeframe.D5, ChartTimeframe.D10 -> "yy.MM.dd"
                ChartTimeframe.CUSTOM_DAYS -> "yy.MM.dd (${customDays}일)"
                else -> "MM.dd HH:mm"
            }
            val dateStr = SimpleDateFormat(datePattern, Locale.KOREA).format(Date(scrubbed.candle.timestamp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(tokens.controlRadius + 2.dp))
                    .background(tokens.surfaceRecessed)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val fmtPrice: (Double) -> String = { p ->
                    if (stock.market.isUsdPriced) {
                        when {
                            p < 1.0 -> "$%,.4f".format(p)
                            p < 10.0 -> "$%,.3f".format(p)
                            else -> "$%,.2f".format(p)
                        }
                    } else {
                        "%,.0f".format(p)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(dateStr, color = tokens.textSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("시 ${fmtPrice(scrubbed.candle.open)}", color = tokens.textPrimary, fontSize = 10.5.sp)
                    Text("고 ${fmtPrice(scrubbed.candle.high)}", color = tokens.signalUp, fontSize = 10.5.sp)
                    Text("저 ${fmtPrice(scrubbed.candle.low)}", color = tokens.signalDown, fontSize = 10.5.sp)
                    Text(
                        "종 ${fmtPrice(scrubbed.candle.close)}",
                        color = if (scrubbed.candle.isBullish) tokens.signalUp else tokens.signalDown,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val rsiTxt = scrubbed.indicators.rsi14?.let { "RSI %.1f".format(it) } ?: "RSI --"
                    val ma5Txt = scrubbed.indicators.ma5?.let { "MA5 ${fmtPrice(it)}" } ?: ""
                    val ma20Txt = scrubbed.indicators.ma20?.let { "MA20 ${fmtPrice(it)}" } ?: ""
                    Text(rsiTxt, color = tokens.accentSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    if (ma5Txt.isNotEmpty()) Text(ma5Txt, color = tokens.indicatorMa5, fontSize = 9.5.sp)
                    if (ma20Txt.isNotEmpty()) Text(ma20Txt, color = tokens.indicatorMa20, fontSize = 9.5.sp)
                    Text("VOL %,d".format(scrubbed.candle.volume), color = tokens.textMuted, fontSize = 9.5.sp)
                }
            }
        }

        // 4. Precision Interactive Chart Well (Pinch-to-Zoom + Pan + Long-Press Crosshair)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(345.dp)
                .clayRecessed(cornerRadius = 6.dp, baseColor = tokens.surfaceRecessed)
                .padding(8.dp)
                .pointerInput(visibleCandles, isCrosshairMode) {
                    detectTapGestures(
                        onTap = { offset ->
                            if (visibleCandles.isEmpty()) return@detectTapGestures
                            val candleWidth = size.width.toFloat() / visibleCandles.size
                            val idx = (offset.x / candleWidth).toInt().coerceIn(0, visibleCandles.lastIndex)
                            scrubIndex = if (scrubIndex == idx) null else idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onLongPress = { offset ->
                            if (visibleCandles.isEmpty()) return@detectTapGestures
                            isCrosshairMode = true
                            val candleWidth = size.width.toFloat() / visibleCandles.size
                            val idx = (offset.x / candleWidth).toInt().coerceIn(0, visibleCandles.lastIndex)
                            scrubIndex = idx
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }
                .pointerInput(candles.size, visibleBarCount, isCrosshairMode) {
                    if (isCrosshairMode) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (visibleCandles.isEmpty()) return@detectDragGestures
                                val candleWidth = size.width.toFloat() / visibleCandles.size
                                scrubIndex = (offset.x / candleWidth).toInt().coerceIn(0, visibleCandles.lastIndex)
                            },
                            onDrag = { change, _ ->
                                if (visibleCandles.isEmpty()) return@detectDragGestures
                                val candleWidth = size.width.toFloat() / visibleCandles.size
                                val nextIdx = (change.position.x / candleWidth).toInt().coerceIn(0, visibleCandles.lastIndex)
                                if (nextIdx != scrubIndex) {
                                    scrubIndex = nextIdx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    } else {
                        var panResidualPx = 0f
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (candles.isEmpty()) return@detectTransformGestures
                            if (zoom != 1f) {
                                visibleBarCount = ChartViewportMath.applyZoom(visibleBarCount, zoom, candles.size)
                            }
                            if (pan.x != 0f) {
                                panResidualPx += pan.x
                                val barPx = (size.width.toFloat() / visibleBarCount.coerceAtLeast(1)).coerceAtLeast(4f)
                                val deltaBars = (panResidualPx / barPx).toInt()
                                if (deltaBars != 0) {
                                    panOffsetFromEnd = ChartViewportMath.applyPan(
                                        currentOffsetFromEnd = panOffsetFromEnd,
                                        deltaBars = deltaBars,
                                        totalBars = candles.size,
                                        visibleBars = visibleBarCount
                                    )
                                    panResidualPx -= deltaBars * barPx
                                    scrubIndex = null
                                }
                            }
                        }
                    }
                }
        ) {
            if (visibleCandles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = BrandPrimary, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                            Text("실제 차트 데이터를 불러오는 중...", fontSize = 12.sp, color = TextSecondary)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = errorMessage ?: "실제 차트 데이터가 아직 없습니다.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                            if (onRetryLoad != null) {
                                ClayPillButton(
                                    onClick = onRetryLoad,
                                    containerColor = BrandPrimary,
                                    contentColor = Color.White,
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("다시 불러오기", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (visibleCandles.isEmpty()) return@Canvas

                val mainHeight = size.height * 0.70f
                val subHeight = size.height * 0.28f
                val subTop = size.height * 0.72f

                drawMainCandlestickChart(
                    candles = visibleCandles,
                    width = size.width,
                    height = mainHeight,
                    showMA = showMA,
                    showBollinger = showBollinger,
                    showElliottWave = showElliottWave,
                    elliottResult = elliottWaveResult,
                    scrubIndex = scrubIndex,
                    customTypeface = customTypeface,
                    tokens = tokens,
                    avgBuyPrice = avgBuyPrice,
                    alertTargetPrices = alertTargetPrices,
                    isUsdPriced = stock.market.isUsdPriced
                )

                when (selectedSubIndicator) {
                    SubIndicatorType.VOLUME -> {
                        drawVolumeSubChart(
                            candles = visibleCandles,
                            width = size.width,
                            top = subTop,
                            height = subHeight
                        )
                    }
                    SubIndicatorType.RSI -> {
                        drawRsiSubChart(
                            candles = visibleCandles,
                            width = size.width,
                            top = subTop,
                            height = subHeight
                        )
                    }
                    SubIndicatorType.MACD -> {
                        drawMacdSubChart(
                            candles = visibleCandles,
                            width = size.width,
                            top = subTop,
                            height = subHeight
                        )
                    }
                }
            }
        }

        // 5. Elliott Wave Live Analysis & Drawing UX Blueprint Card
        if (showElliottWave && elliottWaveResult.points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            ElliottWaveAnalysisCard(
                result = elliottWaveResult,
                market = stock.market,
                isExpanded = isElliottDetailsExpanded,
                onToggleExpand = { isElliottDetailsExpanded = !isElliottDetailsExpanded }
            )
        }
    }
}

@Composable
private fun ElliottWaveAnalysisCard(
    result: ElliottWaveResult,
    market: MarketType,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    ClayCard(
        cornerRadius = 20.dp,
        baseColor = ClaySurfaceBright,
        elevation = 5.dp,
        accentBorder = if (result.isStrictlyValid) BrandPrimary else NeonRed,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("elliott_analysis_card")
    ) {
        // Header Row: Phase Badge, Validity & Confidence
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                val (phaseBg, phaseFg) = when (result.currentPhase) {
                    WavePhase.WAVE_3_IMPULSE -> ClayMint to NeonGreen
                    WavePhase.WAVE_5_CLIMAX -> ClayButter to NeonAmber
                    WavePhase.WAVE_A_CORRECTION, WavePhase.WAVE_C_COMPLETION -> ClayCoral to NeonRed
                    else -> ClaySky to BrandPrimary
                }
                Surface(shape = RoundedCornerShape(10.dp), color = phaseBg) {
                    Text(
                        text = result.currentPhase.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = phaseFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (result.isStrictlyValid) ClayMint else ClayCoral
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (result.isStrictlyValid) Icons.Filled.Verified else Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = if (result.isStrictlyValid) NeonGreen else NeonRed,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (result.isStrictlyValid) "3대원칙 준수" else "원칙 위배",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (result.isStrictlyValid) NeonGreen else NeonRed
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${result.confidenceScore}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (result.confidenceScore >= 80) NeonGreen else if (result.confidenceScore >= 60) BrandPrimary else NeonRed
                )
            }

            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier
                    .size(32.dp)
                    .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = "파동 상세",
                    tint = BrandPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Drawing UX: Visual Wave Schematic Blueprint highlighting current phase
        ElliottWaveBlueprintCanvas(
            result = result,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.65f))
                .padding(4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = result.summary,
            fontSize = 12.sp,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Filled.TrendingUp,
                contentDescription = null,
                tint = NeonAmber,
                modifier = Modifier.size(14.dp).padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "전략 가이드: ${result.strategyTip}",
                fontSize = 11.sp,
                color = NeonAmber,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Target, Support & Resistance Key Level Clay Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LevelBadge(label = "예상 목표가", price = result.targetPrice, market = market, color = NeonGreen, bg = ClayMint, modifier = Modifier.weight(1f))
            LevelBadge(label = "핵심 지지선", price = result.supportPrice, market = market, color = BrandPrimary, bg = ClaySky, modifier = Modifier.weight(1f))
            LevelBadge(label = "상단 저항선", price = result.resistancePrice, market = market, color = NeonRed, bg = ClayCoral, modifier = Modifier.weight(1f))
        }

        // Expandable 3 Absolute Rules (with Drawing UX mini schematics) & Guidelines
        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                HorizontalDivider(color = ClayBorder)
                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = if (result.isStrictlyValid) NeonGreen else NeonRed,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "엘리엇 충격파 3대 절대 불가변 법칙 (도해 검증)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (result.isStrictlyValid) NeonGreen else NeonRed
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                result.inviolableRules.forEachIndexed { idx, rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clayRecessed(
                                cornerRadius = 14.dp,
                                baseColor = if (rule.isSatisfied) ClaySurfaceRecessed.copy(alpha = 0.7f) else ClayCoral.copy(alpha = 0.7f)
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Drawing UX: Visual geometric schematic for each inviolable rule
                        InviolableRuleMiniDiagramCanvas(
                            ruleIndex = idx,
                            isSatisfied = rule.isSatisfied,
                            modifier = Modifier.width(56.dp).height(38.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rule.ruleName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rule.isSatisfied) TextPrimary else NeonRed
                                )
                                Icon(
                                    imageVector = if (rule.isSatisfied) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                    contentDescription = null,
                                    tint = if (rule.isSatisfied) NeonGreen else NeonRed,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (rule.metricValueText.isNotBlank()) {
                                Text(
                                    text = rule.metricValueText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (rule.isSatisfied) BrandPrimary else NeonRed
                                )
                            }
                            Text(
                                text = rule.reason,
                                fontSize = 10.sp,
                                color = TextSecondary,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(imageVector = Icons.Filled.Rule, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "파동 신뢰도 보조 지침 (충분조건 분석)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandPrimary
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))

                result.reliabilityGuidelines.forEach { guide ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (guide.isSatisfied) Icons.Filled.CheckCircleOutline else Icons.Filled.Info,
                            contentDescription = null,
                            tint = if (guide.isSatisfied) NeonGreen else TextMuted,
                            modifier = Modifier.size(13.dp).padding(top = 1.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = guide.guidelineName,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (guide.isSatisfied) TextPrimary else TextSecondary
                                )
                                Text(
                                    text = guide.scoreImpactText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (guide.isSatisfied) NeonGreen else TextDim
                                )
                            }
                            Text(
                                text = guide.description,
                                fontSize = 10.sp,
                                color = TextSecondary,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = ClayBorder)
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "각 파동별 구간 분석 및 피보나치 비율",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                result.waveDetails.forEach { detail ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = detail.waveName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandPrimary,
                            modifier = Modifier.width(78.dp)
                        )
                        Text(
                            text = "%,.0f → %,.0f".format(detail.startPrice, detail.endPrice),
                            fontSize = 10.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = detail.fibRatioText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (detail.changePercent >= 0) NeonGreen else NeonRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelBadge(
    label: String,
    price: Double,
    market: MarketType,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(bg, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(text = label, fontSize = 10.sp, color = TextSecondary)
        Text(
            text = com.example.model.formatAssetPrice(price, market),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

private fun DrawScope.drawMainCandlestickChart(
    candles: List<CalculatedCandle>,
    width: Float,
    height: Float,
    showMA: Boolean,
    showBollinger: Boolean,
    showElliottWave: Boolean,
    elliottResult: ElliottWaveResult,
    scrubIndex: Int?,
    customTypeface: Typeface?,
    tokens: AppDesignTokens,
    avgBuyPrice: Double? = null,
    alertTargetPrices: List<Pair<String, Double>> = emptyList(),
    isUsdPriced: Boolean = false
) {
    var minPrice = candles.minOf { it.candle.low }
    var maxPrice = candles.maxOf { it.candle.high }

    // Gently include avg buy price & nearby alert target lines inside the visible Y-axis scale
    val currentClose = candles.last().candle.close
    if (avgBuyPrice != null && avgBuyPrice > 0.0) {
        val ratio = avgBuyPrice / currentClose.coerceAtLeast(0.01)
        if (ratio in 0.55..1.65) {
            minPrice = min(minPrice, avgBuyPrice * 0.99)
            maxPrice = max(maxPrice, avgBuyPrice * 1.01)
        }
    }
    alertTargetPrices.forEach { (_, target) ->
        if (target > 0.0) {
            val ratio = target / currentClose.coerceAtLeast(0.01)
            if (ratio in 0.65..1.45) {
                minPrice = min(minPrice, target * 0.99)
                maxPrice = max(maxPrice, target * 1.01)
            }
        }
    }

    if (showBollinger) {
        candles.forEach { c ->
            c.indicators.bollingerLower?.let { minPrice = min(minPrice, it) }
            c.indicators.bollingerUpper?.let { maxPrice = max(maxPrice, it) }
        }
    }

    if (showElliottWave && elliottResult.points.isNotEmpty()) {
        elliottResult.points.forEach { p ->
            minPrice = min(minPrice, p.price * 0.98)
            maxPrice = max(maxPrice, p.price * 1.02)
        }
        elliottResult.projectedNextPoint?.let { p ->
            minPrice = min(minPrice, p.price * 0.98)
            maxPrice = max(maxPrice, p.price * 1.02)
        }
    }

    val priceRange = if (maxPrice - minPrice > 0) maxPrice - minPrice else 1.0
    val candleWidth = width / candles.size
    val bodyWidth = candleWidth * 0.65f

    fun priceToY(price: Double): Float {
        return (height - ((price - minPrice) / priceRange * (height - 30f)) - 15f).toFloat()
    }

    // Crisp Orthogonal Orderflow Gridlines (Horizontal + Vertical)
    for (i in 0..4) {
        val y = height * (i.toFloat() / 4)
        drawLine(
            color = ClayBorder.copy(alpha = 0.6f),
            start = Offset(0f, y),
            end = Offset(width, y),
            strokeWidth = 1f
        )
    }
    for (i in 1..3) {
        val gx = width * (i.toFloat() / 4)
        drawLine(
            color = ClayBorder.copy(alpha = 0.4f),
            start = Offset(gx, 0f),
            end = Offset(gx, height),
            strokeWidth = 1f
        )
    }

    // Bollinger Bands
    if (showBollinger) {
        val upperPath = Path()
        val lowerPath = Path()
        val fillPath = Path()
        var firstValid = true
        val upperPoints = mutableListOf<Offset>()
        val lowerPoints = mutableListOf<Offset>()

        candles.forEachIndexed { i, c ->
            val x = i * candleWidth + candleWidth / 2f
            val upper = c.indicators.bollingerUpper
            val lower = c.indicators.bollingerLower
            if (upper != null && lower != null) {
                val uy = priceToY(upper)
                val ly = priceToY(lower)
                upperPoints.add(Offset(x, uy))
                lowerPoints.add(Offset(x, ly))

                if (firstValid) {
                    upperPath.moveTo(x, uy)
                    lowerPath.moveTo(x, ly)
                    firstValid = false
                } else {
                    upperPath.lineTo(x, uy)
                    lowerPath.lineTo(x, ly)
                }
            }
        }

        if (upperPoints.isNotEmpty() && lowerPoints.isNotEmpty()) {
            fillPath.moveTo(upperPoints.first().x, upperPoints.first().y)
            upperPoints.forEach { fillPath.lineTo(it.x, it.y) }
            lowerPoints.reversed().forEach { fillPath.lineTo(it.x, it.y) }
            fillPath.close()

            drawPath(path = fillPath, color = IndicatorBollinger.copy(alpha = 0.10f))
            drawPath(path = upperPath, color = IndicatorBollinger.copy(alpha = 0.65f), style = Stroke(width = 1.6f))
            drawPath(path = lowerPath, color = IndicatorBollinger.copy(alpha = 0.65f), style = Stroke(width = 1.6f))
        }
    }

    // Candlesticks (100% AppDesignTokens semantic candle colors)
    candles.forEachIndexed { i, c ->
        val candle = c.candle
        val x = i * candleWidth + candleWidth / 2f
        val candleColor = if (candle.isBullish) tokens.candleUp else tokens.candleDown

        val openY = priceToY(candle.open)
        val closeY = priceToY(candle.close)
        val highY = priceToY(candle.high)
        val lowY = priceToY(candle.low)

        drawLine(
            color = candleColor,
            start = Offset(x, highY),
            end = Offset(x, lowY),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )

        val topY = min(openY, closeY)
        val bodyHeight = max(kotlin.math.abs(openY - closeY), 2.5f)
        drawRect(
            color = candleColor,
            topLeft = Offset(x - bodyWidth / 2f, topY),
            size = Size(bodyWidth, bodyHeight)
        )
    }

    // Moving Averages (Token-driven)
    if (showMA) {
        drawIndicatorLine(candles, candleWidth, { it.indicators.ma5 }, tokens.indicatorMa5, 2.0f) { priceToY(it) }
        drawIndicatorLine(candles, candleWidth, { it.indicators.ma20 }, tokens.indicatorMa20, 2.2f) { priceToY(it) }
        drawIndicatorLine(candles, candleWidth, { it.indicators.ma60 }, tokens.indicatorMa60, 2.2f) { priceToY(it) }
    }

    // Automatic Elliott Wave Overlay
    if (showElliottWave && elliottResult.points.isNotEmpty()) {
        drawElliottWaveOverlay(
            result = elliottResult,
            candleWidth = candleWidth,
            priceToY = { priceToY(it) },
            customTypeface = customTypeface
        )
    }

    // Horizontal Average Buy Price Line & Alert Target Price Lines
    fun fmtLinePrice(p: Double): String = if (isUsdPriced) "$%,.2f".format(p) else "%,.0f".format(p)
    val labelPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = 24f
        typeface = customTypeface ?: Typeface.DEFAULT_BOLD
        textAlign = android.graphics.Paint.Align.RIGHT
    }

    if (avgBuyPrice != null && avgBuyPrice > 0.0) {
        val y = priceToY(avgBuyPrice)
        if (y in 8f..(height - 8f)) {
            drawLine(
                color = tokens.accent.copy(alpha = 0.88f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 2.0f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
            )
            val pnlPct = ((currentClose - avgBuyPrice) / avgBuyPrice) * 100.0
            labelPaint.color = tokens.accent.toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                "평단 ${fmtLinePrice(avgBuyPrice)} (%+.1f%%)".format(pnlPct),
                width - 6f,
                (y - 6f).coerceAtLeast(24f),
                labelPaint
            )
        }
    }

    alertTargetPrices.take(3).forEach { (tag, target) ->
        if (target > 0.0) {
            val y = priceToY(target)
            if (y in 8f..(height - 8f)) {
                drawLine(
                    color = tokens.accentSecondary.copy(alpha = 0.82f),
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                )
                val distPct = ((target - currentClose) / currentClose.coerceAtLeast(0.01)) * 100.0
                labelPaint.color = tokens.accentSecondary.toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    "$tag ${fmtLinePrice(target)} (%+.1f%%)".format(distPct),
                    width - 6f,
                    (y - 6f).coerceAtLeast(24f),
                    labelPaint
                )
            }
        }
    }

    // Crosshair scrub (High-contrast slate ink on light clay well)
    if (scrubIndex != null && scrubIndex in candles.indices) {
        val scrubX = scrubIndex * candleWidth + candleWidth / 2f
        val candle = candles[scrubIndex].candle
        val closeY = priceToY(candle.close)

        drawLine(
            color = TextPrimary.copy(alpha = 0.55f),
            start = Offset(scrubX, 0f),
            end = Offset(scrubX, height),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        )
        drawLine(
            color = TextPrimary.copy(alpha = 0.55f),
            start = Offset(0f, closeY),
            end = Offset(width, closeY),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        )
        drawCircle(color = ClaySurfaceBright, radius = 6f, center = Offset(scrubX, closeY))
        drawCircle(
            color = if (candle.isBullish) StockRed else StockBlue,
            radius = 4f,
            center = Offset(scrubX, closeY)
        )
    }
}

private fun DrawScope.drawElliottWaveOverlay(
    result: ElliottWaveResult,
    candleWidth: Float,
    priceToY: (Double) -> Float,
    customTypeface: Typeface?
) {
    val points = result.points
    if (points.isEmpty()) return

    val pathImpulse = Path()
    val pathCorrection = Path()
    var impulseStarted = false
    var correctionStarted = false

    val nodeOffsets = mutableListOf<Triple<Offset, WavePoint, Color>>()

    points.forEachIndexed { i, p ->
        val x = p.index * candleWidth + candleWidth / 2f
        val y = priceToY(p.price)
        val offset = Offset(x, y)

        val isCorrection = p.label in listOf("A", "B", "C")
        val nodeColor = when (p.label) {
            "1", "3", "5" -> NeonGreen
            "2", "4" -> NeonCyan
            "A", "C" -> NeonRed
            "B" -> NeonAmber
            else -> NeonPurple
        }
        nodeOffsets.add(Triple(offset, p, nodeColor))

        if (!isCorrection && i <= 5) {
            if (!impulseStarted) {
                pathImpulse.moveTo(x, y)
                impulseStarted = true
            } else {
                pathImpulse.lineTo(x, y)
            }
        } else {
            if (!correctionStarted) {
                val lastImpulse = nodeOffsets.getOrNull(5)?.first ?: offset
                pathCorrection.moveTo(lastImpulse.x, lastImpulse.y)
                pathCorrection.lineTo(x, y)
                correctionStarted = true
            } else {
                pathCorrection.lineTo(x, y)
            }
        }
    }

    if (impulseStarted) {
        drawPath(path = pathImpulse, color = NeonCyan.copy(alpha = 0.22f), style = Stroke(width = 7f, cap = StrokeCap.Round))
        drawPath(path = pathImpulse, color = NeonCyan, style = Stroke(width = 2.8f, cap = StrokeCap.Round))
    }

    if (correctionStarted) {
        drawPath(path = pathCorrection, color = NeonAmber.copy(alpha = 0.22f), style = Stroke(width = 7f, cap = StrokeCap.Round))
        drawPath(path = pathCorrection, color = NeonAmber, style = Stroke(width = 2.8f, cap = StrokeCap.Round))
    }

    result.projectedNextPoint?.let { nextP ->
        val lastNode = nodeOffsets.lastOrNull()?.first
        if (lastNode != null) {
            val nextX = (nextP.index * candleWidth + candleWidth / 2f).coerceIn(28f, (size.width - 42f).coerceAtLeast(28f))
            val nextY = priceToY(nextP.price).coerceIn(28f, (size.height - 20f).coerceAtLeast(28f))
            val nextOffset = Offset(nextX, nextY)

            drawLine(
                color = NeonPurple,
                start = lastNode,
                end = nextOffset,
                strokeWidth = 2.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )

            drawCircle(color = NeonPurple.copy(alpha = 0.22f), radius = 16f, center = nextOffset)
            drawCircle(color = ClaySurfaceBright, radius = 10f, center = nextOffset)
            drawCircle(color = NeonPurple, radius = 10f, center = nextOffset, style = Stroke(width = 2.2f))

            val targetPaint = android.graphics.Paint().apply {
                color = NeonPurple.toArgb()
                textSize = 24f
                isFakeBoldText = true
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                typeface = customTypeface
            }
            drawContext.canvas.nativeCanvas.drawText(
                nextP.label,
                nextOffset.x,
                nextOffset.y - 16f,
                targetPaint
            )
        }
    }

    val textPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 24f
        isFakeBoldText = true
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
        typeface = customTypeface
    }

    val ratioPaint = android.graphics.Paint().apply {
        color = TextPrimary.toArgb()
        textSize = 21f
        isFakeBoldText = true
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
        typeface = customTypeface
    }

    nodeOffsets.forEach { (offset, wavePoint, color) ->
        drawCircle(color = color.copy(alpha = 0.26f), radius = 18f, center = offset)
        drawCircle(color = color, radius = 12f, center = offset)
        drawCircle(color = ClaySurfaceBright, radius = 12f, center = offset, style = Stroke(width = 1.8f))

        drawContext.canvas.nativeCanvas.drawText(
            wavePoint.label,
            offset.x,
            offset.y + 8.5f,
            textPaint
        )

        if (wavePoint.fibRatioText.isNotBlank()) {
            val labelY = if (wavePoint.isHigh) offset.y - 20f else offset.y + 32f
            drawContext.canvas.nativeCanvas.drawText(
                wavePoint.fibRatioText,
                offset.x,
                labelY,
                ratioPaint
            )
        }
    }
}

private fun DrawScope.drawIndicatorLine(
    candles: List<CalculatedCandle>,
    candleWidth: Float,
    extractor: (CalculatedCandle) -> Double?,
    color: Color,
    strokeWidth: Float,
    yCalculator: (Double) -> Float
) {
    val path = Path()
    var isStarted = false
    candles.forEachIndexed { i, c ->
        val value = extractor(c)
        if (value != null) {
            val x = i * candleWidth + candleWidth / 2f
            val y = yCalculator(value)
            if (!isStarted) {
                path.moveTo(x, y)
                isStarted = true
            } else {
                path.lineTo(x, y)
            }
        }
    }
    if (isStarted) {
        drawPath(path = path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawVolumeSubChart(
    candles: List<CalculatedCandle>,
    width: Float,
    top: Float,
    height: Float
) {
    val maxVol = candles.maxOfOrNull { it.candle.volume }?.toDouble() ?: 1.0
    val candleWidth = width / candles.size
    val bodyWidth = candleWidth * 0.65f

    drawLine(color = ClayBorder.copy(alpha = 0.7f), start = Offset(0f, top), end = Offset(width, top), strokeWidth = 1f)

    candles.forEachIndexed { i, c ->
        val x = i * candleWidth + candleWidth / 2f
        val v = c.candle.volume.toDouble()
        val vHeight = ((v / maxVol) * (height - 10f)).toFloat()
        val vTop = top + height - vHeight
        val col = if (c.candle.isBullish) NeonGreen.copy(alpha = 0.55f) else NeonRed.copy(alpha = 0.50f)
        drawRect(color = col, topLeft = Offset(x - bodyWidth / 2f, vTop), size = Size(bodyWidth, vHeight))
    }

    drawIndicatorLine(
        candles = candles,
        candleWidth = candleWidth,
        extractor = { it.indicators.volumeMa20 },
        color = NeonAmber,
        strokeWidth = 1.6f,
        yCalculator = { v -> (top + height - ((v / maxVol) * (height - 10f))).toFloat() }
    )
}

private fun DrawScope.drawRsiSubChart(
    candles: List<CalculatedCandle>,
    width: Float,
    top: Float,
    height: Float
) {
    val candleWidth = width / candles.size
    drawLine(color = ClayOuterShadow.copy(alpha = 0.45f), start = Offset(0f, top), end = Offset(width, top), strokeWidth = 1f)

    fun rsiToY(rsi: Double): Float = (top + height - (rsi / 100.0 * height)).toFloat()

    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
    val y70 = rsiToY(70.0)
    val y30 = rsiToY(30.0)

    drawLine(color = StockRed.copy(alpha = 0.55f), start = Offset(0f, y70), end = Offset(width, y70), strokeWidth = 1f, pathEffect = dashEffect)
    drawLine(color = StockBlue.copy(alpha = 0.55f), start = Offset(0f, y30), end = Offset(width, y30), strokeWidth = 1f, pathEffect = dashEffect)
    drawRect(color = BrandPrimary.copy(alpha = 0.06f), topLeft = Offset(0f, y70), size = Size(width, y30 - y70))

    drawIndicatorLine(candles, candleWidth, { it.indicators.rsi14 }, IndicatorRSI, 2.2f) { rsiToY(it) }
}

private fun DrawScope.drawMacdSubChart(
    candles: List<CalculatedCandle>,
    width: Float,
    top: Float,
    height: Float
) {
    val candleWidth = width / candles.size
    val bodyWidth = candleWidth * 0.5f
    drawLine(color = ClayOuterShadow.copy(alpha = 0.45f), start = Offset(0f, top), end = Offset(width, top), strokeWidth = 1f)

    var maxAbs = 1.0
    candles.forEach { c ->
        c.indicators.macd?.let { maxAbs = max(maxAbs, kotlin.math.abs(it)) }
        c.indicators.macdSignal?.let { maxAbs = max(maxAbs, kotlin.math.abs(it)) }
        c.indicators.macdHist?.let { maxAbs = max(maxAbs, kotlin.math.abs(it)) }
    }

    val midY = top + height / 2f
    drawLine(color = ClayOuterShadow.copy(alpha = 0.55f), start = Offset(0f, midY), end = Offset(width, midY), strokeWidth = 1f)

    fun macdToY(v: Double): Float = (midY - (v / maxAbs * (height / 2f - 4f))).toFloat()

    candles.forEachIndexed { i, c ->
        val hist = c.indicators.macdHist
        if (hist != null) {
            val x = i * candleWidth + candleWidth / 2f
            val hY = macdToY(hist)
            val hColor = if (hist >= 0) StockRed.copy(alpha = 0.8f) else StockBlue.copy(alpha = 0.8f)
            drawRect(
                color = hColor,
                topLeft = Offset(x - bodyWidth / 2f, min(midY, hY)),
                size = Size(bodyWidth, max(kotlin.math.abs(midY - hY), 1f))
            )
        }
    }

    drawIndicatorLine(candles, candleWidth, { it.indicators.macd }, IndicatorMACD, 1.8f) { macdToY(it) }
    drawIndicatorLine(candles, candleWidth, { it.indicators.macdSignal }, IndicatorSignal, 1.8f) { macdToY(it) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomDaysIntervalDialog(
    currentDays: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var tempDays by remember { mutableIntStateOf(currentDays.coerceIn(1, 365)) }
    val presetDays = listOf(2, 3, 4, 5, 7, 10, 14, 20, 30, 60, 120)

    val strategyDescription = when {
        tempDays == 1 -> "1일(단일 거래일) 표준 일봉"
        tempDays in 2..3 -> "${tempDays}일봉: 단기 변곡점 및 급등주 단타/스윙 타이밍 포착"
        tempDays in 4..7 -> "${tempDays}일봉: 1주일 단위 단기 스윙 및 눌림목 지지선 분석"
        tempDays in 8..15 -> "${tempDays}일봉: 2주 단위 중기 추세 및 기관/외인 수급 사이클 추종"
        tempDays in 16..30 -> "${tempDays}일봉: 1개월 단위 월간 모멘텀 및 골든크로스 검증"
        tempDays in 31..60 -> "${tempDays}일봉: 분기(Quarter) 단위 실적 발표 및 대세 상승장 파동"
        else -> "${tempDays}일봉: 반기/연간 장기 메가트렌드 및 밸류에이션 추세"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClaySurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClayIconSphere(color = BrandPrimary, size = 34.dp) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "원하는 Days(일) 간격 설정",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "원하는 일봉 간격을 직접 조절하거나 프리셋을 선택하여 멀티 데이 캔들 차트를 구성합니다.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySurfaceRecessed)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (tempDays > 1) tempDays-- },
                        modifier = Modifier
                            .size(38.dp)
                            .claySurface(cornerRadius = 19.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                            .testTag("custom_days_minus_btn")
                    ) {
                        Icon(imageVector = Icons.Filled.Remove, contentDescription = "감소", tint = TextPrimary)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$tempDays",
                            color = BrandPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "일봉 간격",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = { if (tempDays < 365) tempDays++ },
                        modifier = Modifier
                            .size(38.dp)
                            .claySurface(cornerRadius = 19.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                            .testTag("custom_days_plus_btn")
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "증가", tint = TextPrimary)
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1일", color = TextMuted, fontSize = 11.sp)
                        Text("60일", color = TextMuted, fontSize = 11.sp)
                        Text("120일", color = TextMuted, fontSize = 11.sp)
                    }
                    Slider(
                        value = tempDays.toFloat().coerceIn(1f, 120f),
                        onValueChange = { tempDays = it.toInt().coerceIn(1, 365) },
                        valueRange = 1f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = BrandPrimary,
                            activeTrackColor = BrandPrimary,
                            inactiveTrackColor = ClaySurfaceRecessed
                        )
                    )
                }

                Column {
                    Text(
                        text = "빠른 일(Days)수 프리셋",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetDays.forEach { days ->
                            val isCurrent = tempDays == days
                            ClayChip(
                                selected = isCurrent,
                                onClick = { tempDays = days },
                                selectedColor = BrandPrimary,
                                unselectedColor = ClaySurfaceBright,
                                selectedContentColor = Color.White,
                                unselectedContentColor = TextPrimary,
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("preset_day_${days}_btn")
                            ) {
                                Text(
                                    text = "${days}일",
                                    fontSize = 12.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayRecessed(cornerRadius = 14.dp, baseColor = ClaySky.copy(alpha = 0.65f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "💡 $strategyDescription",
                        color = BrandPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 16.sp
                    )
                }
            }
        },
        confirmButton = {
            ClayPillButton(
                onClick = { onApply(tempDays) },
                containerColor = BrandPrimary,
                contentColor = Color.White,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("apply_custom_days_btn")
            ) {
                Text("${tempDays}일봉 적용", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        },
        dismissButton = {
            ClayPillButton(
                onClick = onDismiss,
                containerColor = ClaySurfaceBright,
                contentColor = TextSecondary,
                cornerRadius = 14.dp,
                elevation = 3.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("취소", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    )
}
