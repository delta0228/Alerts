package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.MarketIndex
import com.example.model.MarketSyncStatus
import com.example.model.MarketType
import com.example.model.RuleScope
import com.example.model.Stock
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayChip
import com.example.ui.components.ClayPillButton
import com.example.ui.components.IndexMiniSparklineCanvas
import com.example.ui.components.PortfolioPulseDrawingCanvas
import com.example.ui.components.QuickOrderBottomSheet
import com.example.ui.components.StockListItem
import com.example.ui.components.clayPill
import com.example.ui.components.clayRecessed
import com.example.ui.components.claySurface
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayButter
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularPriceLarge
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.data.StockDataManager
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    val tabCategories = listOf("전체", "코스피", "코스닥", "해외(US)", "코인", "관심종목")

    val totalActiveRules = remember(rules) { rules.count { it.isEnabled } }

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

    Scaffold(
        containerColor = ClayCanvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenRuleBuilder,
                containerColor = BrandPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(14.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("fab_create_rule_main")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "새 조건 알림 생성",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ClayCanvas)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .testTag("market_watch_screen")
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // 1. Top Clay Status Pill & Action Pill Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClayChip(
                    selected = isMonitoring,
                    onClick = onToggleMonitoring,
                    selectedColor = ClayMint,
                    unselectedColor = ClaySurface,
                    selectedContentColor = NeonGreen,
                    unselectedContentColor = TextMuted,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("monitoring_status_badge")
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (isMonitoring) NeonGreen else TextMuted,
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMonitoring) "실시간 감시 중" else "감시 일시정지",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClayPillButton(
                        onClick = onOpenBacktest,
                        containerColor = ClaySurfaceBright,
                        contentColor = TextPrimary,
                        cornerRadius = 16.dp,
                        elevation = 4.dp,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_backtest_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoGraph,
                            contentDescription = "백테스트",
                            tint = NeonCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "백테스트", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    ClayPillButton(
                        onClick = onOpenConditionScanner,
                        containerColor = ClayButter,
                        contentColor = TextPrimary,
                        cornerRadius = 16.dp,
                        elevation = 4.dp,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_scanner_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "조건 검색기",
                            tint = NeonAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "조건검색", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = onOpenDocs,
                        modifier = Modifier
                            .size(36.dp)
                            .claySurface(cornerRadius = 18.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                            .testTag("open_docs_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = "설계 명세",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Live Market Watch Bento Summary Card
            LiveMarketSummaryCard(
                stocks = stocks,
                syncStatus = syncStatus,
                activeRuleCount = totalActiveRules,
                onRefreshNow = onRefreshNow,
                onQuickTradeClick = {
                    activeQuickOrderStock = stocks.firstOrNull { it.currentPrice > 0.0 } ?: stocks.firstOrNull()
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Live Market Indices Strip
            val indexTitles = listOf("KOSPI", "KOSDAQ", "NASDAQ", "S&P 500")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .claySurface(cornerRadius = 20.dp, baseColor = ClaySurface, elevation = 5.dp)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                indexTitles.forEach { title ->
                    val liveIdx = marketIndices.find { it.title == title }
                    MarketHeatmapTile(
                        title = title,
                        value = liveIdx?.let { "%,.2f".format(it.price) } ?: "--",
                        change = liveIdx?.let { "%+,.2f%%".format(it.changeRate) } ?: "조회중",
                        isUp = liveIdx?.isUp ?: true,
                        sparkline = liveIdx?.sparkline.orEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Sculpted Recessed Clay Search Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySurfaceRecessed)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        remoteSearchHint = null
                    },
                    placeholder = { Text("종목명/코드/코인 검색 (예: BTC, MSFT, 005930)", fontSize = 12.sp, color = TextMuted) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = TextMuted)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                remoteSearchHint = null
                            }) {
                                Icon(imageVector = Icons.Filled.Clear, contentDescription = "Clear", tint = TextMuted)
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("stock_search_bar"),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Compact Pill Market Tabs (all major markets visible without excessive M3 tab padding)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabCategories.forEachIndexed { index, title ->
                    val isSelected = selectedTabIndex == index
                    ClayChip(
                        selected = isSelected,
                        onClick = { selectedTabIndex = index },
                        selectedColor = BrandPrimary,
                        unselectedColor = ClaySurface,
                        selectedContentColor = Color.White,
                        unselectedContentColor = TextSecondary,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("market_tab_$index")
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 6. Stock list + Live ticker lookup option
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
                            text = if (searchQuery.isBlank()) "표시할 종목이 없습니다." else "'$searchQuery' 일치 종목이 목록에 없습니다.",
                            fontSize = 14.sp,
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
                                                "${added.size}개 실제 종목을 추가했습니다."
                                            }
                                        }
                                    }
                                },
                                containerColor = BrandPrimary,
                                contentColor = Color.White,
                                cornerRadius = 16.dp
                            ) {
                                if (isRemoteSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("실시간 검색 중...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(imageVector = Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("실시간 글로벌 종목 검색 & 추가", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            remoteSearchHint?.let { hint ->
                                Text(text = hint, fontSize = 12.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.weight(1f)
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

        activeQuickOrderStock?.let { stock ->
            QuickOrderBottomSheet(
                stock = stock,
                onDismiss = { activeQuickOrderStock = null },
                onExecuteOrder = { _, _, _, _ -> }
            )
        }
    }
}

@Composable
private fun LiveMarketSummaryCard(
    stocks: List<Stock>,
    syncStatus: MarketSyncStatus,
    activeRuleCount: Int = 0,
    onRefreshNow: () -> Unit,
    onQuickTradeClick: () -> Unit
) {
    val loadedStocks = stocks.filter { it.currentPrice > 0.0 }
    val avgChangeRate = if (loadedStocks.isNotEmpty()) {
        loadedStocks.map { it.changeRate }.average()
    } else {
        0.0
    }
    val risingCount = loadedStocks.count { it.changeRate > 0.0 }
    val fallingCount = loadedStocks.count { it.changeRate < 0.0 }
    val isPnlUp = avgChangeRate >= 0.0
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val syncTimeText = syncStatus.lastUpdatedMillis?.let { timeFormatter.format(Date(it)) } ?: "연결 중"

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lastUpdated = syncStatus.lastUpdatedMillis
    val inCooldown = lastUpdated != null &&
        syncStatus.isLiveConnected &&
        loadedStocks.isNotEmpty() &&
        (nowMs - lastUpdated) < StockDataManager.MANUAL_REFRESH_COOLDOWN_MS

    LaunchedEffect(lastUpdated, syncStatus.isLiveConnected) {
        if (lastUpdated != null && syncStatus.isLiveConnected) {
            while (true) {
                val current = System.currentTimeMillis()
                nowMs = current
                if (current - lastUpdated >= StockDataManager.MANUAL_REFRESH_COOLDOWN_MS) break
                delay(1000L)
            }
        }
    }

    val remainCooldownSec = if (inCooldown && lastUpdated != null) {
        ((StockDataManager.MANUAL_REFRESH_COOLDOWN_MS - (nowMs - lastUpdated)) + 999L) / 1000L
    } else {
        0L
    }

    ClayCard(
        cornerRadius = 26.dp,
        baseColor = ClaySurfaceBright,
        elevation = 8.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("bento_summary_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (syncStatus.isLiveConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = if (syncStatus.isLiveConnected) NeonGreen else NeonAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            syncStatus.isLoading -> "시세 동기화 중..."
                            syncStatus.isLiveConnected -> "시세 ($syncTimeText) · 2시간 자동"
                            else -> "오프라인 / 재시도 필요"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (loadedStocks.isEmpty()) {
                        "시세 조회 중..."
                    } else {
                        val dir = if (avgChangeRate > 0.0) "▲" else if (avgChangeRate < 0.0) "▼" else "•"
                        "$dir %+,.2f%%".format(avgChangeRate)
                    },
                    style = TabularPriceLarge,
                    color = if (loadedStocks.isEmpty()) TextMuted else if (isPnlUp) NeonGreen else NeonRed
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ClayPillButton(
                    onClick = onRefreshNow,
                    containerColor = if (inCooldown) ClayButter else ClaySky,
                    contentColor = if (inCooldown) NeonAmber else BrandPrimary,
                    cornerRadius = 16.dp,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp),
                    modifier = Modifier.testTag("refresh_quotes_btn")
                ) {
                    if (syncStatus.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            color = BrandPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "시세 갱신",
                            tint = if (inCooldown) NeonAmber else BrandPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (inCooldown) "%d:%02d".format(remainCooldownSec / 60L, remainCooldownSec % 60L) else "갱신",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                ClayPillButton(
                    onClick = onQuickTradeClick,
                    containerColor = NeonGreen,
                    contentColor = Color.White,
                    cornerRadius = 16.dp,
                    elevation = 5.dp,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                    modifier = Modifier.testTag("bento_quick_trade_btn")
                ) {
                    Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("퀵 매매", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clayRecessed(cornerRadius = 10.dp, baseColor = ClaySurfaceRecessed)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("상승 ", fontSize = 11.sp, color = TextMuted)
                Text(
                    text = "${risingCount}종목",
                    style = TabularRateBadge,
                    color = NeonGreen
                )
                Text("  ·  하락 ", fontSize = 11.sp, color = TextMuted)
                Text(
                    text = "${fallingCount}종목",
                    style = TabularRateBadge,
                    color = NeonRed
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("감시 ", fontSize = 11.sp, color = TextMuted)
                Text(
                    text = "${stocks.size}종목",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                Text(" · 활성 조건 ", fontSize = 11.sp, color = TextMuted)
                Text(
                    text = "${activeRuleCount}개",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimary
                )
            }
        }

        syncStatus.errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = err,
                fontSize = 11.sp,
                color = NeonRed,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MarketHeatmapTile(
    title: String,
    value: String,
    change: String,
    isUp: Boolean,
    sparkline: List<Double> = emptyList(),
    modifier: Modifier = Modifier
) {
    val bgColor = ClaySurface
    val color = if (isUp) NeonGreen else NeonRed
    val arrow = if (isUp) "▲" else "▼"

    Column(
        modifier = modifier
            .claySurface(cornerRadius = 12.dp, baseColor = bgColor, accentBorder = color.copy(alpha = 0.28f))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, maxLines = 1)
        Spacer(modifier = Modifier.height(3.dp))
        IndexMiniSparklineCanvas(
            isUp = isUp,
            prices = sparkline,
            modifier = Modifier.fillMaxWidth().height(16.dp).padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
        Text(text = "$arrow $change", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}
