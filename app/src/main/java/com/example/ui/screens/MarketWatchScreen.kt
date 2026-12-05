package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.MarketIndex
import com.example.model.MarketSyncStatus
import com.example.model.MarketType
import com.example.model.RuleScope
import com.example.model.Stock
import com.example.model.formatAssetPrice
import com.example.ui.components.ClayPillButton
import com.example.ui.components.QuickOrderBottomSheet
import com.example.ui.components.StockListItem
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.DeskMicroLabel
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NotoSansKrFontFamily
import com.example.ui.theme.TabularPriceLarge
import com.example.ui.theme.TabularPriceMedium
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * STOCKY x Orderflow — Architectural Execution Desk (Home)
 * Deliberate editorial masthead, asymmetric 62:38 KPI hairline grid (zero cookie-cutter rounded cards),
 * slim horizontal ticker tape, wide-tracked uppercase market tabs, and dense tabular execution rows.
 */
@Composable
fun MarketWatchScreen(
    stocks: List<Stock>,
    isMonitoring: Boolean,
    onToggleMonitoring: () -> Unit,
    onSelectStock: (Stock) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onQuickAddAlert: (Stock) -> Unit,
    onOpenRuleBuilder: () -> Unit,
    onOpenConditionScanner: () -> Unit,
    onOpenBacktest: () -> Unit = {},
    onOpenDocs: () -> Unit,
    marketIndices: List<MarketIndex> = emptyList(),
    sparklines: Map<String, List<Double>> = emptyMap(),
    syncStatus: MarketSyncStatus = MarketSyncStatus(),
    rules: List<AlertRule> = emptyList(),
    histories: List<AlertHistory> = emptyList(),
    onRefreshNow: () -> Unit = {},
    onClearCooldownNotice: () -> Unit = {},
    onSearchRemoteStock: suspend (String) -> List<Stock> = { emptyList() },
    modifier: Modifier = Modifier
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isRemoteSearching by remember { mutableStateOf(false) }
    var remoteSearchHint by remember { mutableStateOf<String?>(null) }
    var activeQuickOrderStock by remember { mutableStateOf<Stock?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(syncStatus.cooldownNotice) {
        val notice = syncStatus.cooldownNotice
        if (!notice.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = notice,
                duration = SnackbarDuration.Short
            )
            onClearCooldownNotice()
        }
    }

    val tabCategories = listOf("ALL", "KOSPI", "KOSDAQ", "US", "CRYPTO", "★")

    val activeRuleCount = remember(rules) { rules.count { it.isEnabled } }
    val risingCount = remember(stocks) { stocks.count { it.currentPrice > 0.0 && it.isRising } }
    val loadedCount = remember(stocks) { stocks.count { it.currentPrice > 0.0 }.coerceAtLeast(stocks.size) }

    val activeRuleCountBySymbol = remember(stocks, rules) {
        val enabledRules = rules.filter { it.isEnabled }
        stocks.associate { stock ->
            val count = enabledRules.count { rule ->
                when (rule.scope) {
                    RuleScope.SPECIFIC -> rule.targetSymbol.equals(stock.symbol, ignoreCase = true)
                    RuleScope.ALL_KOSPI -> stock.market == MarketType.KOSPI
                    RuleScope.ALL_KOSDAQ -> stock.market == MarketType.KOSDAQ
                    RuleScope.ALL_US -> stock.market == MarketType.US
                    RuleScope.ALL_CRYPTO -> stock.market == MarketType.CRYPTO
                    RuleScope.FAVORITES -> stock.isFavorite
                }
            }
            stock.symbol to count
        }
    }

    val lastAlertTimeBySymbol = remember(histories) {
        val map = HashMap<String, Long>()
        histories.forEach { h ->
            val prev = map[h.symbol]
            if (prev == null || h.timestamp > prev) {
                map[h.symbol] = h.timestamp
            }
        }
        map
    }

    val filteredStocks = remember(stocks, selectedTabIndex, searchQuery) {
        stocks.filter { stock ->
            val matchesTab = when (selectedTabIndex) {
                0 -> true
                1 -> stock.market == MarketType.KOSPI
                2 -> stock.market == MarketType.KOSDAQ
                3 -> stock.market == MarketType.US
                4 -> stock.market == MarketType.CRYPTO
                5 -> stock.isFavorite
                else -> true
            }
            val matchesSearch = searchQuery.isBlank() ||
                stock.name.contains(searchQuery, ignoreCase = true) ||
                stock.symbol.contains(searchQuery, ignoreCase = true)
            matchesTab && matchesSearch
        }
    }

    val leadStock = remember(filteredStocks, stocks) {
        filteredStocks.firstOrNull { it.currentPrice > 0.0 }
            ?: stocks.firstOrNull { it.currentPrice > 0.0 }
            ?: stocks.firstOrNull()
    }

    Scaffold(
        containerColor = ClayCanvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ClayCanvas)
                .padding(innerPadding)
                .testTag("market_watch_screen")
        ) {
            // 1. Editorial Masthead Bar (no generic rounded status badges)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "STOCKY",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(ClayBorder)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clickable(onClick = onToggleMonitoring)
                            .testTag("monitoring_status_badge")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(if (isMonitoring) BrandPrimary else TextMuted)
                        )
                        Text(
                            text = if (isMonitoring) "LIVE DESK" else "PAUSED",
                            style = DeskMicroLabel,
                            color = if (isMonitoring) BrandPrimary else TextMuted
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) {
                                searchQuery = ""
                                remoteSearchHint = null
                            }
                        },
                        shape = RoundedCornerShape(4.dp),
                        color = if (showSearchBar) BrandPrimary.copy(alpha = 0.14f) else ClaySurface,
                        border = BorderStroke(1.dp, if (showSearchBar) BrandPrimary else ClayBorder),
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("toggle_search_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Filled.Clear else Icons.Filled.Search,
                                contentDescription = "검색",
                                tint = if (showSearchBar) BrandPrimary else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onRefreshNow,
                        shape = RoundedCornerShape(4.dp),
                        color = ClaySurface,
                        border = BorderStroke(1.dp, ClayBorder),
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("refresh_quotes_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (syncStatus.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    color = BrandPrimary,
                                    strokeWidth = 1.8.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "시세 갱신",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Sharp Search Field (BasicTextField with generous vertical padding — never clips Korean descenders)
            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = ClayBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .background(ClaySurfaceRecessed)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "종목명 · 티커 · 코인 검색 (예: 삼성, BTC, NVDA)",
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    remoteSearchHint = null
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = NotoSansKrFontFamily,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                ),
                                cursorBrush = SolidColor(BrandPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stock_search_bar")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Clear",
                                tint = TextMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        searchQuery = ""
                                        remoteSearchHint = null
                                    }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = ClayBorder)

            // 2. Asymmetric 62:38 Orderflow Architectural KPI Desk (hairline divided, zero card bloat)
            if (leadStock != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(ClaySurface)
                ) {
                    // Left Dominant Focus Cell (62%)
                    Column(
                        modifier = Modifier
                            .weight(1.62f)
                            .clickable { onSelectStock(leadStock) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "LEAD FLOW",
                                style = DeskMicroLabel,
                                color = TextMuted
                            )
                            Text(
                                text = leadStock.symbol,
                                style = DeskMicroLabel,
                                color = BrandPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatAssetPrice(leadStock.currentPrice, leadStock.market),
                            style = TabularPriceLarge.copy(fontSize = 24.sp),
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val leadColor = if (leadStock.isRising) NeonGreen else if (leadStock.isFalling) NeonRed else TextMuted
                        Text(
                            text = "${leadStock.name}  ${if (leadStock.changeRate >= 0) "+" else ""}${"%.2f".format(leadStock.changeRate)}%",
                            style = TabularRateBadge.copy(fontSize = 11.5.sp),
                            color = leadColor,
                            maxLines = 1
                        )
                    }

                    VerticalDivider(thickness = 1.dp, color = ClayBorder)

                    // Right Stacked Telemetry Column (38%)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(text = "MOMENTUM", style = DeskMicroLabel)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$risingCount/$loadedCount",
                                style = TabularPriceMedium.copy(fontSize = 15.sp),
                                color = if (risingCount >= loadedCount / 2) BrandPrimary else NeonAmber
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = ClayBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(text = "ACTIVE RULES", style = DeskMicroLabel)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$activeRuleCount LIVE",
                                style = TabularPriceMedium.copy(fontSize = 14.sp),
                                color = BrandPrimary
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = ClayBorder)
            }

            // 3. Slim Horizontal Live Ticker Tape
            val indexTitles = listOf("KOSPI", "KOSDAQ", "NASDAQ", "S&P 500")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClayCanvas)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                indexTitles.forEachIndexed { i, title ->
                    val liveIdx = marketIndices.find { it.title == title }
                    val rateColor = if (liveIdx == null) TextMuted else if (liveIdx.isUp) NeonGreen else NeonRed
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(text = title, style = DeskMicroLabel, color = TextSecondary)
                        Text(
                            text = liveIdx?.let { "%+,.2f%%".format(it.changeRate) } ?: "--",
                            style = TabularRateBadge.copy(fontSize = 11.sp),
                            color = rateColor
                        )
                    }
                    if (i < indexTitles.lastIndex) {
                        Text(text = "/", fontSize = 10.sp, color = ClayBorder)
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = ClayBorder)

            // 4. Wide-Tracked Uppercase Hairline Market Filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabCategories.forEachIndexed { index, title ->
                    val isSelected = selectedTabIndex == index
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { selectedTabIndex = index }
                            .padding(top = 9.dp)
                            .testTag("market_tab_$index")
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                            color = if (isSelected) TextPrimary else TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 22.dp else 0.dp)
                                .height(2.dp)
                                .background(if (isSelected) BrandPrimary else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ClayBorder)

            // 5. Dense Architectural Execution Watchlist
            if (filteredStocks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "표시할 종목이 없습니다." else "'$searchQuery' 일치 종목이 없습니다.",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                        if (searchQuery.isNotBlank()) {
                            ClayPillButton(
                                onClick = {
                                    if (!isRemoteSearching) {
                                        isRemoteSearching = true
                                        remoteSearchHint = null
                                        coroutineScope.launch {
                                            val added = onSearchRemoteStock(searchQuery)
                                            isRemoteSearching = false
                                            remoteSearchHint = if (added.isEmpty()) {
                                                "실시간 시세에서 '$searchQuery' 종목을 찾지 못했습니다."
                                            } else {
                                                "${added.size}개 종목을 데스크에 추가했습니다."
                                            }
                                        }
                                    }
                                },
                                containerColor = BrandPrimary,
                                contentColor = Color(0xFF041210),
                                cornerRadius = 4.dp
                            ) {
                                if (isRemoteSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        color = Color(0xFF041210),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("검색 중...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(imageVector = Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("글로벌 종목 / 코인 추가", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            remoteSearchHint?.let { hint ->
                                Text(text = hint, fontSize = 11.5.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("stock_list")
                ) {
                    items(filteredStocks, key = { it.symbol }) { stock ->
                        StockListItem(
                            stock = stock,
                            onClick = { onSelectStock(stock) },
                            onToggleFavorite = { onToggleFavorite(stock.symbol) },
                            onQuickAddAlert = { onQuickAddAlert(stock) },
                            onQuickTrade = { activeQuickOrderStock = stock },
                            sparkline = sparklines[stock.symbol].orEmpty(),
                            activeRuleCount = activeRuleCountBySymbol[stock.symbol] ?: 0,
                            lastAlertTimestamp = lastAlertTimeBySymbol[stock.symbol]
                        )
                    }
                }
            }
        }
    }

    activeQuickOrderStock?.let { orderStock ->
        QuickOrderBottomSheet(
            stock = orderStock,
            onDismiss = { activeQuickOrderStock = null },
            onExecuteOrder = { _, _, _, _ -> }
        )
    }
}
