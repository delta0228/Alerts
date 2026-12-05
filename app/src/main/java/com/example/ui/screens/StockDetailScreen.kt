package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.LongShortAgentState
import com.example.ai.LongShortRecommendation
import com.example.ai.RecommendedPosition
import com.example.ai.StrategyContextOption
import com.example.data.StockDataManager
import com.example.engine.TradeSide
import com.example.model.AlertRule
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.Stock
import com.example.model.formatAssetDelta
import com.example.model.formatAssetPrice
import com.example.ui.components.CandlestickChart
import com.example.ui.components.DrawingRevealBottomSheet
import com.example.ui.components.GrowwAiLongShortSheetContent
import com.example.ui.components.GrowwTechnicalsOverviewTab
import com.example.ui.components.QuickOrderBottomSheet
import com.example.ui.components.clayRecessed
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCanvasDeep
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.DeskMicroLabel
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularPriceHeader
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private enum class DetailDrawerSheet {
    NONE,
    TECHNICALS,
    AI_LONG_SHORT,
    ALERTS
}

/**
 * STOCKY x Orderflow — Chart-First Execution Desk (Stock Detail)
 * - Asymmetric 65:35 Price & Derivatives/Spec Header
 * - Orderflow-inspired 3-column inline Condition Strip (BIAS | KEY LEVEL | VOLATILITY) directly above chart
 * - Dominant Candlestick + Elliott Wave Chart as visual centerpiece
 * - Sharp Architectural Bottom Execution Dock opening Drawing-Animated Sheets
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailScreen(
    stock: Stock,
    dataManager: StockDataManager,
    activeRulesForStock: List<AlertRule>,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onAddAlert: () -> Unit,
    onOpenBacktest: (Stock, TradeSide) -> Unit = { _, _ -> },
    longShortAgentState: LongShortAgentState = LongShortAgentState.Idle,
    onRecommendLongShort: (Stock, ChartTimeframe, List<CalculatedCandle>, Set<StrategyContextOption>) -> Unit = { _, _, _, _ -> },
    onApplyLongShortToBacktest: (LongShortRecommendation) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTimeframe by remember { mutableStateOf(ChartTimeframe.DAILY) }
    var customDays by remember { mutableIntStateOf(3) }
    var activeSheet by remember { mutableStateOf(DetailDrawerSheet.NONE) }
    var showQuickOrderSheet by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val candleVersion by dataManager.candleVersion.collectAsStateWithLifecycle()
    val isCandleLoading by dataManager.isCandleLoading.collectAsStateWithLifecycle()
    val candleError by dataManager.candleError.collectAsStateWithLifecycle()

    LaunchedEffect(stock.symbol, selectedTimeframe, customDays) {
        dataManager.ensureCandlesLoaded(stock.symbol, selectedTimeframe, customDays)
    }

    val candles = remember(stock, selectedTimeframe, customDays, candleVersion) {
        dataManager.getCandles(stock.symbol, selectedTimeframe, customDays)
    }

    val activeRec = (longShortAgentState as? LongShortAgentState.Success)
        ?.recommendation
        ?.takeIf { it.symbol == stock.symbol }

    val latestInd = candles.lastOrNull()?.indicators
    val rsiVal = latestInd?.rsi14
    val ma5 = latestInd?.ma5
    val ma20 = latestInd?.ma20

    val (biasLabel, biasColor) = when {
        activeRec != null -> when (activeRec.position) {
            RecommendedPosition.LONG -> "LONG" to NeonGreen
            RecommendedPosition.SHORT -> "SHORT" to NeonRed
            RecommendedPosition.NEUTRAL -> "NEUTRAL" to NeonAmber
        }
        ma5 != null && ma20 != null && ma5 > ma20 -> "Bullish" to NeonGreen
        ma5 != null && ma20 != null && ma5 < ma20 -> "Bearish" to NeonRed
        else -> "Neutral" to TextSecondary
    }

    val keyLevelText = remember(candles, stock) {
        val slice = candles.takeLast(20)
        val hi = slice.maxOfOrNull { it.candle.high } ?: stock.highPrice
        val lo = slice.minOfOrNull { it.candle.low } ?: stock.lowPrice
        val cl = slice.lastOrNull()?.candle?.close ?: stock.currentPrice
        val pivot = (hi + lo + cl) / 3.0
        val s1 = 2 * pivot - hi
        if (s1 > 0.0) formatAssetPrice(s1, stock.market, includeUnit = stock.market.isUsdPriced) else "--"
    }

    val regimeText = when {
        rsiVal == null -> "Scanning"
        rsiVal <= 30.0 -> "Oversold (${"%.1f".format(rsiVal)})"
        rsiVal >= 70.0 -> "Overbought (${"%.1f".format(rsiVal)})"
        else -> "RSI ${"%.1f".format(rsiVal)}"
    }

    val priceStr = formatAssetPrice(stock.currentPrice, stock.market)
    val deltaStr = if (stock.currentPrice <= 0.0) "" else formatAssetDelta(stock.changePrice, stock.changeRate, stock.market)
    val deltaColor = if (stock.isRising) NeonGreen else if (stock.isFalling) NeonRed else TextSecondary

    Box(modifier = Modifier.fillMaxSize().background(ClayCanvas)) {
        Scaffold(
            containerColor = ClayCanvas,
            topBar = {
                Column(modifier = Modifier.background(ClayCanvas)) {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stock.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stock.symbol,
                                    style = DeskMicroLabel,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier.testTag("detail_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "뒤로가기",
                                    tint = TextPrimary
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.testTag("detail_fav_btn")
                            ) {
                                Icon(
                                    imageVector = if (stock.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "관심종목",
                                    tint = if (stock.isFavorite) AccentGold else TextMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = ClayCanvas,
                            titleContentColor = TextPrimary
                        )
                    )
                    HorizontalDivider(thickness = 1.dp, color = ClayBorder)
                }
            },
            bottomBar = {
                // Sharp Architectural 4-Action Execution Footer Dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ClayCanvasDeep)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    HorizontalDivider(thickness = 1.dp, color = ClayBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExecutionDockButton(
                            label = if (activeRulesForStock.isNotEmpty()) "알림·${activeRulesForStock.size}" else "알림",
                            icon = Icons.Filled.Notifications,
                            selected = activeSheet == DetailDrawerSheet.ALERTS,
                            onClick = { activeSheet = DetailDrawerSheet.ALERTS },
                            modifier = Modifier.testTag("cta_add_alert_btn")
                        )

                        ExecutionDockButton(
                            label = "지표",
                            icon = Icons.Filled.Analytics,
                            selected = activeSheet == DetailDrawerSheet.TECHNICALS,
                            onClick = { activeSheet = DetailDrawerSheet.TECHNICALS },
                            modifier = Modifier.testTag("cta_open_technicals_btn")
                        )

                        // Primary Surgical Order Teal Execution Trigger
                        Surface(
                            onClick = { activeSheet = DetailDrawerSheet.AI_LONG_SHORT },
                            shape = RoundedCornerShape(4.dp),
                            color = BrandPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .height(39.dp)
                                .testTag("cta_open_ai_sheet_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = Color(0xFF041210),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "롱/숏 전략",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF041210),
                                    maxLines = 1
                                )
                            }
                        }

                        ExecutionDockButton(
                            label = "백테스트",
                            icon = Icons.Filled.AutoGraph,
                            selected = false,
                            accentTint = NeonCyan,
                            onClick = {
                                if (activeRec != null) {
                                    onApplyLongShortToBacktest(activeRec)
                                } else {
                                    onOpenBacktest(stock, TradeSide.LONG)
                                }
                            },
                            modifier = Modifier.testTag("cta_long_backtest_btn")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(ClayCanvas)
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .testTag("stock_detail_screen")
            ) {
                // 1. Asymmetric 65:35 Execution Price & Live Telemetry Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(ClayCanvas)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.85f)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "${stock.market.name} DESK",
                            style = DeskMicroLabel,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = priceStr,
                            style = TabularPriceHeader,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        if (deltaStr.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = deltaStr,
                                style = TabularRateBadge.copy(fontSize = 12.5.sp),
                                color = deltaColor
                            )
                        }
                    }

                    VerticalDivider(thickness = 1.dp, color = ClayBorder)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(text = "24H HIGH", style = DeskMicroLabel)
                            Text(
                                text = if (stock.highPrice > 0.0) formatAssetPrice(stock.highPrice, stock.market, includeUnit = stock.market.isUsdPriced) else "--",
                                style = TabularRateBadge.copy(fontSize = 11.5.sp),
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = ClayBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(text = "24H LOW", style = DeskMicroLabel)
                            Text(
                                text = if (stock.lowPrice > 0.0) formatAssetPrice(stock.lowPrice, stock.market, includeUnit = stock.market.isUsdPriced) else "--",
                                style = TabularRateBadge.copy(fontSize = 11.5.sp),
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = ClayBorder)

                // 2. Orderflow-Style 3-Column Inline Condition Strip directly above Chart (tap to unfold Technicals)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(ClaySurface)
                        .clickable { activeSheet = DetailDrawerSheet.TECHNICALS }
                        .testTag("condensed_signal_bar")
                ) {
                    ConditionDeskCell(
                        label = "BIAS",
                        value = biasLabel,
                        valueColor = biasColor,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(thickness = 1.dp, color = ClayBorder)
                    ConditionDeskCell(
                        label = "SUPPORT S1",
                        value = keyLevelText,
                        valueColor = TextPrimary,
                        modifier = Modifier.weight(1.15f)
                    )
                    VerticalDivider(thickness = 1.dp, color = ClayBorder)
                    ConditionDeskCell(
                        label = "REGIME ›",
                        value = regimeText,
                        valueColor = if (rsiVal != null && rsiVal <= 30.0) BrandPrimary else TextSecondary,
                        modifier = Modifier.weight(1.15f)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = ClayBorder)

                // 3. Dominant Candlestick + Elliott Wave Chart (Centerpiece of Design)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    CandlestickChart(
                        stock = stock,
                        candles = candles,
                        selectedTimeframe = selectedTimeframe,
                        onTimeframeSelected = { selectedTimeframe = it },
                        customDays = customDays,
                        onCustomDaysChanged = { customDays = it },
                        isLoading = isCandleLoading,
                        errorMessage = candleError,
                        onRetryLoad = {
                            coroutineScope.launch {
                                dataManager.ensureCandlesLoaded(stock.symbol, selectedTimeframe, customDays, forceRefresh = true)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Drawing-Animated Sheet 1: Full Technicals Desk (25-bar Drawing Gauge + Indicators + Pivot S&R + Last 5 Bars)
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.TECHNICALS,
            title = "${stock.name} · TECHNICAL DESK",
            subtitle = "${selectedTimeframe.label} · 지표 · 피벗 지지/저항 · 최근 5봉 거래량",
            accentColor = BrandPrimary,
            onDismiss = { activeSheet = DetailDrawerSheet.NONE },
            testTag = "sheet_technicals"
        ) {
            GrowwTechnicalsOverviewTab(
                stock = stock,
                candles = candles,
                selectedTimeframe = selectedTimeframe,
                onTimeframeSelected = { selectedTimeframe = it },
                agentState = longShortAgentState,
                onRunRecommendation = { options ->
                    onRecommendLongShort(stock, selectedTimeframe, candles, options)
                },
                onApplyToBacktest = { rec ->
                    activeSheet = DetailDrawerSheet.NONE
                    onApplyLongShortToBacktest(rec)
                }
            )
        }

        // Drawing-Animated Sheet 2: Long/Short Strategy Desk (Vanilla + Optional Indicators + Inline Result)
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.AI_LONG_SHORT,
            title = "LONG / SHORT STRATEGY",
            subtitle = "${stock.name} (${stock.symbol}) · Vanilla 기본 + 선택형 지표",
            accentColor = BrandPrimary,
            onDismiss = { activeSheet = DetailDrawerSheet.NONE },
            testTag = "sheet_ai_long_short"
        ) {
            GrowwAiLongShortSheetContent(
                stock = stock,
                candles = candles,
                selectedTimeframe = selectedTimeframe,
                agentState = longShortAgentState,
                onRunRecommendation = { options ->
                    onRecommendLongShort(stock, selectedTimeframe, candles, options)
                },
                onApplyToBacktest = { rec ->
                    activeSheet = DetailDrawerSheet.NONE
                    onApplyLongShortToBacktest(rec)
                }
            )
        }

        // Drawing-Animated Sheet 3: Stock Active Alert Rules
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.ALERTS,
            title = "ALERTS · ${stock.symbol} (${activeRulesForStock.size})",
            subtitle = "온디바이스 조건 감시 규칙 관리",
            accentColor = NeonCyan,
            onDismiss = { activeSheet = DetailDrawerSheet.NONE },
            testTag = "sheet_stock_alerts"
        ) {
            Surface(
                onClick = {
                    activeSheet = DetailDrawerSheet.NONE
                    onAddAlert()
                },
                shape = RoundedCornerShape(4.dp),
                color = BrandPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .testTag("add_rule_for_stock_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+ 새 감시 규칙 추가",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF041210)
                    )
                }
            }

            if (activeRulesForStock.isEmpty()) {
                Text(
                    text = "등록된 감시 규칙이 없습니다.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                activeRulesForStock.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clayRecessed(cornerRadius = 6.dp, baseColor = ClaySurfaceRecessed)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.name,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = if (rule.isEnabled) TextPrimary else TextMuted
                            )
                            Text(
                                text = "${rule.timeframe.label} · ${rule.formattedSummary()}",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = rule.isEnabled,
                                onCheckedChange = { onToggleRule(rule.id, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF041210),
                                    checkedTrackColor = BrandPrimary,
                                    uncheckedThumbColor = TextMuted,
                                    uncheckedTrackColor = ClaySurfaceBright
                                )
                            )
                            IconButton(
                                onClick = { onDeleteRule(rule.id) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("delete_rule_btn_${rule.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "규칙 삭제",
                                    tint = NeonRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickOrderSheet) {
        QuickOrderBottomSheet(
            stock = stock,
            onDismiss = { showQuickOrderSheet = false },
            onExecuteOrder = { _, _, _, _ -> }
        )
    }
}

@Composable
private fun ConditionDeskCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = label, style = DeskMicroLabel, maxLines = 1)
        Text(
            text = value,
            style = TabularRateBadge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExecutionDockButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    accentTint: Color? = null,
    modifier: Modifier = Modifier
) {
    val fg = when {
        selected -> BrandPrimary
        accentTint != null -> accentTint
        else -> TextPrimary
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        color = if (selected) BrandPrimary.copy(alpha = 0.14f) else ClaySurface,
        border = BorderStroke(1.dp, if (selected) BrandPrimary else ClayBorder),
        modifier = modifier.height(39.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}
