package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StockDataManager
import com.example.model.AlertRule
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.Stock
import com.example.ui.components.CandlestickChart
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayPillButton
import com.example.ui.components.MaAlignmentDiagramCanvas
import com.example.ui.components.PriceRangeTubeCanvas
import com.example.ui.components.QuickOrderBottomSheet
import com.example.ui.components.RsiSpeedometerGaugeCanvas
import com.example.ui.components.clayRecessed
import com.example.ui.components.claySurface
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularPriceHeader
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailScreen(
    stock: Stock,
    dataManager: StockDataManager,
    activeRulesForStock: List<AlertRule>,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onAddAlert: () -> Unit,
    onOpenBacktest: (Stock) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTimeframe by remember { mutableStateOf(ChartTimeframe.M5) }
    var customDays by remember { mutableIntStateOf(3) }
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

    val latestCandle = candles.lastOrNull()
    val rsiVal = latestCandle?.indicators?.rsi14 ?: 50.0
    val ma5Val = latestCandle?.indicators?.ma5
    val ma20Val = latestCandle?.indicators?.ma20
    val ma60Val = latestCandle?.indicators?.ma60

    Scaffold(
        containerColor = ClayCanvas,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stock.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stock.symbol,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .claySurface(cornerRadius = 18.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                            .testTag("stock_detail_back_btn")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .claySurface(cornerRadius = 18.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                            .testTag("detail_fav_btn")
                    ) {
                        Icon(
                            imageVector = if (stock.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "관심",
                            tint = if (stock.isFavorite) NeonAmber else TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onAddAlert,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .claySurface(cornerRadius = 18.dp, baseColor = ClaySky, elevation = 4.dp)
                            .testTag("detail_add_alert_action_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddAlert,
                            contentDescription = "알림 생성",
                            tint = BrandPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ClayCanvas)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ClayCanvas)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live Price & Drawing UX Day Price Range Tube Card
            ClayCard(
                modifier = Modifier.fillMaxWidth().testTag("stock_price_header_card"),
                cornerRadius = 24.dp,
                baseColor = ClaySurfaceBright,
                elevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val priceStr = if (stock.market == MarketType.US) "$%,.2f".format(stock.currentPrice) else "%,.0f원".format(stock.currentPrice)
                        Text(
                            text = priceStr,
                            style = TabularPriceHeader,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val changePriceStr = if (stock.market == MarketType.US) "%+,.2f".format(stock.changePrice) else "%+,.0f".format(stock.changePrice)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (stock.isRising) ClayMint else if (stock.isFalling) ClayCoral else ClaySurfaceRecessed
                        ) {
                            Text(
                                text = "$changePriceStr (%+,.2f%%)".format(stock.changeRate),
                                style = TabularRateBadge,
                                color = if (stock.isRising) NeonGreen else if (stock.isFalling) NeonRed else TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val (mktBg, mktFg) = when (stock.market) {
                        MarketType.KOSPI -> ClaySky to BrandPrimary
                        MarketType.KOSDAQ -> ClayMint to NeonGreen
                        MarketType.US -> ClayLavender to NeonPurple
                        else -> ClaySurfaceRecessed to TextSecondary
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = mktBg) {
                        Text(
                            text = stock.market.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = mktFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Drawing UX: Visual Day Low -> High Range Tube
                PriceRangeTubeCanvas(
                    open = stock.openPrice,
                    high = stock.highPrice,
                    low = stock.lowPrice,
                    current = stock.currentPrice,
                    isRising = stock.isRising
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val fmtStat: (Double) -> String = { p ->
                        if (stock.market == MarketType.US) "$%,.2f".format(p) else "%,.0f".format(p)
                    }
                    StatColumn(label = "시가", value = fmtStat(stock.openPrice))
                    StatColumn(label = "고가", value = fmtStat(stock.highPrice), color = NeonGreen)
                    StatColumn(label = "저가", value = fmtStat(stock.lowPrice), color = NeonRed)
                    StatColumn(label = "거래량", value = "%,d".format(stock.volume))
                }
            }

            // 2. Interactive Candlestick Chart (with Claymorphism & Elliott Wave Drawing)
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

            // 3. Technical Indicator Diagnostic Card with Drawing UX Speedometer & MA Ribbons
            ClayCard(
                modifier = Modifier.fillMaxWidth().testTag("indicator_diagnostic_card"),
                cornerRadius = 24.dp,
                baseColor = ClaySurface,
                elevation = 7.dp
            ) {
                Text(
                    text = "온디바이스 지표 진단 요약",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // RSI Speedometer Clay Tile
                    val rsiStatus = when {
                        rsiVal >= 70 -> "과열 (과매수)" to NeonRed
                        rsiVal <= 30 -> "침체 (과매도)" to NeonGreen
                        else -> "중립 구간" to BrandPrimary
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.7f))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "RSI(14)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        RsiSpeedometerGaugeCanvas(
                            rsi = rsiVal,
                            modifier = Modifier.fillMaxWidth().height(54.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "%.1f".format(rsiVal), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(text = rsiStatus.first, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = rsiStatus.second)
                    }

                    // MA Ribbon Diagram Clay Tile
                    val trendStatus = if (ma5Val != null && ma20Val != null) {
                        if (ma5Val > ma20Val) "상승세 (정배열)" to NeonGreen else "조정세 (역배열)" to NeonRed
                    } else {
                        "분석 중" to TextSecondary
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.7f))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "5/20/60 이평 배열", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        MaAlignmentDiagramCanvas(
                            ma5 = ma5Val,
                            ma20 = ma20Val,
                            ma60 = ma60Val,
                            modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 6.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (ma5Val != null) {
                                if (stock.market == MarketType.US) "$%,.2f / $%,.2f".format(ma5Val, ma20Val ?: 0.0)
                                else "%,.0f / %,.0f".format(ma5Val, ma20Val ?: 0.0)
                            } else "-",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(text = trendStatus.first, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = trendStatus.second)
                    }
                }
            }

            // 4. Active Alert Rules for this Stock
            ClayCard(
                modifier = Modifier.fillMaxWidth().testTag("stock_active_rules_card"),
                cornerRadius = 24.dp,
                baseColor = ClaySurface,
                elevation = 7.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "설정된 감시 알림 (${activeRulesForStock.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimary
                    )

                    IconButton(
                        onClick = onAddAlert,
                        modifier = Modifier
                            .size(36.dp)
                            .claySurface(cornerRadius = 18.dp, baseColor = ClaySky, elevation = 3.dp)
                            .testTag("add_rule_for_stock_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddAlert,
                            contentDescription = "추가",
                            tint = BrandPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeRulesForStock.isEmpty()) {
                    Text(
                        text = "이 종목에 등록된 감시 알림이 없습니다. 목표가나 이평선 돌파 알림을 등록해보세요.",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeRulesForStock.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.8f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${rule.timeframe.label} | ${rule.formattedSummary()}",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = rule.isEnabled,
                                        onCheckedChange = { onToggleRule(rule.id, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = BrandPrimary,
                                            uncheckedThumbColor = TextMuted,
                                            uncheckedTrackColor = ClaySurface
                                        ),
                                        modifier = Modifier.testTag("rule_switch_${rule.id}")
                                    )

                                    IconButton(
                                        onClick = { onDeleteRule(rule.id) },
                                        modifier = Modifier.size(34.dp).testTag("delete_rule_btn_${rule.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "삭제",
                                            tint = TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Puffy Clay Quick Actions CTA Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayPillButton(
                    onClick = { showQuickOrderSheet = true },
                    containerColor = NeonGreen,
                    contentColor = Color.White,
                    cornerRadius = 18.dp,
                    elevation = 6.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp),
                    modifier = Modifier.weight(1.3f).testTag("cta_quick_trade_btn")
                ) {
                    Icon(imageVector = Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("즉시 주문", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                ClayPillButton(
                    onClick = { onOpenBacktest(stock) },
                    containerColor = BrandPrimary,
                    contentColor = Color.White,
                    cornerRadius = 18.dp,
                    elevation = 6.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 13.dp),
                    modifier = Modifier.weight(1f).testTag("cta_backtest_btn")
                ) {
                    Icon(imageVector = Icons.Filled.AutoGraph, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("백테스트", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                ClayPillButton(
                    onClick = onAddAlert,
                    containerColor = ClaySurfaceBright,
                    contentColor = TextPrimary,
                    cornerRadius = 18.dp,
                    elevation = 6.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 13.dp),
                    modifier = Modifier.weight(1.1f).testTag("cta_add_alert_btn")
                ) {
                    Icon(imageVector = Icons.Filled.NotificationsActive, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("알림 등록", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        if (showQuickOrderSheet) {
            QuickOrderBottomSheet(
                stock = stock,
                onDismiss = { showQuickOrderSheet = false },
                onExecuteOrder = { _, _, _, _ ->
                    showQuickOrderSheet = false
                }
            )
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, color: Color = TextPrimary) {
    Column {
        Text(text = label, fontSize = 10.sp, color = TextMuted)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
