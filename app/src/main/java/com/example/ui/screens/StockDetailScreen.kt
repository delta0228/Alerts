package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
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
import com.example.ai.StrategyContextOption
import com.example.data.StockDataManager
import com.example.engine.TradeSide
import com.example.model.AlertRule
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.Stock
import com.example.ui.components.CandlestickChart
import com.example.ui.components.ClayCard
import com.example.ui.components.GrowwTechnicalsOverviewTab
import com.example.ui.components.PriceRangeTubeCanvas
import com.example.ui.components.QuickOrderBottomSheet
import com.example.ui.components.clayRecessed
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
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
    onOpenBacktest: (Stock, TradeSide) -> Unit = { _, _ -> },
    longShortAgentState: LongShortAgentState = LongShortAgentState.Idle,
    onRecommendLongShort: (Stock, ChartTimeframe, List<CalculatedCandle>, Set<StrategyContextOption>) -> Unit = { _, _, _, _ -> },
    onApplyLongShortToBacktest: (LongShortRecommendation) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 0: 개요 (Chart), 1: 기술분석 (Groww Technicals + AI Long/Short), 2: 감시 규칙
    var selectedTabIndex by remember { mutableIntStateOf(1) }
    var selectedTimeframe by remember { mutableStateOf(ChartTimeframe.DAILY) }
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

    val activeRec = (longShortAgentState as? LongShortAgentState.Success)
        ?.recommendation
        ?.takeIf { it.symbol == stock.symbol }

    val isUS = stock.market == MarketType.US
    val priceStr = when {
        stock.currentPrice <= 0.0 -> "조회 중..."
        isUS -> "$%,.2f".format(stock.currentPrice)
        else -> "%,.0f원".format(stock.currentPrice)
    }
    val deltaStr = when {
        stock.currentPrice <= 0.0 -> ""
        isUS -> "%+,.2f (%+,.2f%%)".format(stock.changePrice, stock.changeRate)
        else -> "%+,.0f (%+,.2f%%)".format(stock.changePrice, stock.changeRate)
    }
    val deltaColor = if (stock.isRising) NeonGreen else if (stock.isFalling) NeonRed else TextSecondary

    Scaffold(
        containerColor = ClayCanvas,
        topBar = {
            Column(modifier = Modifier.background(ClayCanvas)) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stock.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = priceStr,
                                    style = TabularRateBadge.copy(fontSize = 12.sp),
                                    color = TextPrimary
                                )
                                if (deltaStr.isNotEmpty()) {
                                    Text(
                                        text = deltaStr,
                                        style = TabularRateBadge.copy(fontSize = 12.sp),
                                        color = deltaColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("stock_detail_back_btn")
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
                            onClick = onAddAlert,
                            modifier = Modifier.testTag("detail_top_alert_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddAlert,
                                contentDescription = "알림 추가",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("detail_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (stock.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "관심종목",
                                tint = if (stock.isFavorite) NeonAmber else TextPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = { onOpenBacktest(stock, TradeSide.LONG) },
                            modifier = Modifier.testTag("detail_top_backtest_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoGraph,
                                contentDescription = "백테스트",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ClayCanvas)
                )

                // Groww-Style Clean Underline Secondary Tab Bar (Overview | Technicals | Rules)
                val tabs = listOf("개요 (차트)", "기술분석 · AI", "감시규칙 (${activeRulesForStock.size})")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    tabs.forEachIndexed { idx, title ->
                        val selected = selectedTabIndex == idx
                        Column(
                            modifier = Modifier
                                .clickable { selectedTabIndex = idx }
                                .padding(top = 6.dp)
                                .testTag("stock_detail_tab_$idx"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) TextPrimary else TextMuted
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 56.dp else 0.dp)
                                    .height(2.dp)
                                    .background(if (selected) TextPrimary else Color.Transparent)
                            )
                        }
                    }
                }
                HorizontalDivider(color = ClayBorder, thickness = 1.dp)
            }
        },
        bottomBar = {
            // Groww-Style Sticky Bottom Action Bar: Outlined Alert | Coral-Red Short | Emerald-Green Long
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClayCanvas)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                HorizontalDivider(color = ClayBorder, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onAddAlert,
                        shape = RoundedCornerShape(8.dp),
                        color = ClaySurface,
                        border = BorderStroke(1.dp, ClayBorder),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("cta_add_alert_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "알림",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (activeRec != null && activeRec.position.toTradeSide() == TradeSide.SHORT) {
                                onApplyLongShortToBacktest(activeRec)
                            } else {
                                onOpenBacktest(stock, TradeSide.SHORT)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = NeonRed,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("cta_short_backtest_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "숏 백테스트",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (activeRec != null && activeRec.position.toTradeSide() == TradeSide.LONG) {
                                onApplyLongShortToBacktest(activeRec)
                            } else {
                                onOpenBacktest(stock, TradeSide.LONG)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = NeonGreen,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("cta_long_backtest_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "롱 백테스트",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        LaunchedEffect(selectedTabIndex) {
            scrollState.scrollTo(0)
        }
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ClayCanvas)
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("stock_detail_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTabIndex) {
                0 -> {
                    // Tab 0: Overview (Price Summary + Candlestick Chart + Elliott Wave)
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        baseColor = ClaySurface,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = priceStr,
                                    style = TabularPriceHeader,
                                    color = TextPrimary
                                )
                                if (deltaStr.isNotEmpty()) {
                                    Text(
                                        text = deltaStr,
                                        style = TabularRateBadge,
                                        color = deltaColor
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ClaySurfaceBright,
                                border = BorderStroke(1.dp, ClayBorder)
                            ) {
                                Text(
                                    text = "${stock.market.name} · ${stock.symbol}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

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
                                .clayRecessed(cornerRadius = 10.dp, baseColor = ClaySurfaceRecessed)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val fmtStat: (Double) -> String = { p ->
                                if (isUS) "$%,.2f".format(p) else "%,.0f".format(p)
                            }
                            StatColumn(label = "시가", value = fmtStat(stock.openPrice))
                            StatColumn(label = "고가", value = fmtStat(stock.highPrice), color = NeonGreen)
                            StatColumn(label = "저가", value = fmtStat(stock.lowPrice), color = NeonRed)
                            StatColumn(label = "거래량", value = "%,d".format(stock.volume))
                        }
                    }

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

                1 -> {
                    // Tab 1: Groww-Style Technical Overview + AI Vanilla/Option Long/Short Agent
                    GrowwTechnicalsOverviewTab(
                        stock = stock,
                        candles = candles,
                        selectedTimeframe = selectedTimeframe,
                        onTimeframeSelected = { selectedTimeframe = it },
                        agentState = longShortAgentState,
                        onRunRecommendation = { options ->
                            onRecommendLongShort(stock, selectedTimeframe, candles, options)
                        }
                    )
                }

                else -> {
                    // Tab 2: Active Alert Rules for this Stock
                    ClayCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stock_active_rules_card"),
                        cornerRadius = 12.dp,
                        baseColor = ClaySurface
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

                            Surface(
                                onClick = onAddAlert,
                                shape = RoundedCornerShape(8.dp),
                                color = ClaySurfaceBright,
                                border = BorderStroke(1.dp, ClayBorder),
                                modifier = Modifier.testTag("add_rule_for_stock_btn")
                            ) {
                                Text(
                                    text = "+ 새 규칙",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (activeRulesForStock.isEmpty()) {
                            Text(
                                text = "이 종목에 등록된 감시 알림이 없습니다. 하단 알림 버튼으로 조건을 추가해 보세요.",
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
                                            .clayRecessed(cornerRadius = 10.dp, baseColor = ClaySurfaceRecessed)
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
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        if (showQuickOrderSheet) {
            QuickOrderBottomSheet(
                stock = stock,
                onDismiss = { showQuickOrderSheet = false },
                onExecuteOrder = { _, _, _, _ -> }
            )
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, color: Color = TextPrimary) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 10.sp, color = TextMuted)
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
