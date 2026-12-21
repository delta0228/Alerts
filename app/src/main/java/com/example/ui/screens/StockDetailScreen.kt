package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.LongShortAgentState
import com.example.ai.LongShortRecommendation
import com.example.ai.RecommendedPosition
import com.example.ai.StockNewsUiState
import com.example.ai.StrategyContextOption
import com.example.data.FavoriteGroup
import com.example.data.StockDataManager
import com.example.data.local.entities.HoldingEntity
import com.example.engine.TradeSide
import com.example.model.AlertRule
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.RuleType
import com.example.model.Stock
import com.example.model.formatAssetDelta
import com.example.model.formatAssetPrice
import com.example.ui.components.AssetReturnHistoryCard
import com.example.ui.components.CandlestickChart
import com.example.ui.components.DrawingRevealBottomSheet
import com.example.ui.components.GroupManagerSheetContent
import com.example.ui.components.HoldingEditorSheetContent
import com.example.ui.components.GrowwAiLongShortSheetContent
import com.example.ui.components.GrowwTechnicalsOverviewTab
import com.example.ui.components.QuickOrderBottomSheet
import com.example.ui.components.ambitiousEntrance
import com.example.ui.components.clayRecessed
import com.example.ui.components.glacialCard
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.themedSurfaceCard
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.components.StockNewsSummaryCard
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
    ALERTS,
    FAVORITE_GROUPS,
    GROUP_MANAGER,
    RETURN_HISTORY,
    HOLDING_EDITOR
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
    allStocks: List<Stock> = emptyList(),
    dataManager: StockDataManager,
    activeRulesForStock: List<AlertRule>,
    favoriteGroups: List<FavoriteGroup> = emptyList(),
    activeConditionLabels: List<String> = emptyList(),
    onSwitchStock: (Stock) -> Unit = {},
    onSearchRemoteStock: suspend (String) -> List<Stock> = { emptyList() },
    onToggleStockInGroup: (groupId: String, symbol: String) -> Unit = { _, _ -> },
    onCreateGroupWithStock: (name: String, symbol: String) -> Unit = { _, _ -> },
    onRenameGroup: (String, String) -> Unit = { _, _ -> },
    onCycleGroupColor: (String) -> Unit = {},
    onMoveGroup: (String, Int) -> Unit = { _, _ -> },
    onDeleteGroup: (String) -> Unit = {},
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onAddAlert: () -> Unit,
    onOpenBacktest: (Stock, TradeSide) -> Unit = { _, _ -> },
    longShortAgentState: LongShortAgentState = LongShortAgentState.Idle,
    onRecommendLongShort: (Stock, ChartTimeframe, List<CalculatedCandle>, Set<StrategyContextOption>) -> Unit = { _, _, _, _ -> },
    onApplyLongShortToBacktest: (LongShortRecommendation) -> Unit = {},
    stockNewsState: StockNewsUiState = StockNewsUiState.Idle,
    hasGeminiKey: Boolean = false,
    onLoadStockNews: (Stock, Boolean) -> Unit = { _, _ -> },
    onRequestGeminiNewsSummary: (Stock) -> Unit = {},
    onOpenFactCheckWithNews: ((String) -> Unit)? = null,
    allHoldings: List<HoldingEntity> = emptyList(),
    onSaveHolding: (symbol: String, quantity: Double, avgBuyPrice: Double, memo: String) -> Unit = { _, _, _, _ -> },
    onDeleteHolding: (symbol: String) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTimeframe by remember { mutableStateOf(ChartTimeframe.DAILY) }
    var customDays by remember { mutableIntStateOf(3) }
    var activeSheet by remember { mutableStateOf(DetailDrawerSheet.NONE) }
    var showQuickOrderSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var remoteResults by remember { mutableStateOf<List<Stock>>(emptyList()) }
    var isSearchingRemote by remember { mutableStateOf(false) }
    var newFolderInput by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    val memberGroups = remember(favoriteGroups, stock.symbol) {
        favoriteGroups.filter { stock.symbol in it.symbols }
    }
    val localMatches = remember(searchQuery, allStocks) {
        if (searchQuery.isBlank()) emptyList() else dataManager.filterLocalStocks(searchQuery)
    }
    val combinedSearchMatches = remember(localMatches, remoteResults) {
        (localMatches + remoteResults).distinctBy { it.symbol }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length >= 2 && localMatches.isEmpty()) {
            isSearchingRemote = true
            remoteResults = runCatching { onSearchRemoteStock(searchQuery.trim()) }.getOrDefault(emptyList())
            isSearchingRemote = false
        } else if (searchQuery.isBlank()) {
            remoteResults = emptyList()
            isSearchingRemote = false
        }
    }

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
    val tokens = LocalAppTokens.current
    val deltaColor = if (stock.isRising) tokens.signalUp else if (stock.isFalling) tokens.signalDown else tokens.textSecondary

    val pal = LocalExpressivePalette.current
    Box(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(modifier = Modifier.background(tokens.canvas.copy(alpha = 0.76f))) {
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
                            Surface(
                                onClick = { activeSheet = DetailDrawerSheet.FAVORITE_GROUPS },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (memberGroups.isNotEmpty() || stock.isFavorite) tokens.accentTint else tokens.surface,
                                border = BorderStroke(
                                    tokens.borderWidth,
                                    if (memberGroups.isNotEmpty() || stock.isFavorite) tokens.borderHighlight else tokens.border
                                ),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .testTag("detail_fav_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (memberGroups.isNotEmpty() || stock.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "관심 그룹",
                                        tint = if (memberGroups.isNotEmpty() || stock.isFavorite) tokens.signalFavorite else tokens.textMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (memberGroups.isNotEmpty()) "관심(${memberGroups.size})" else "관심",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (memberGroups.isNotEmpty() || stock.isFavorite) tokens.signalFavorite else tokens.textSecondary
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = pal.textMain
                        )
                    )

                    // Top Stock Search Bar (Unclipped BasicTextField; works for Microsoft, MSFT, 한글/영문)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 36.dp)
                                .background(tokens.surfaceRecessed, RoundedCornerShape(tokens.controlRadius))
                                .border(
                                    tokens.borderWidth,
                                    if (searchQuery.isNotBlank()) tokens.borderHighlight else tokens.border,
                                    RoundedCornerShape(tokens.controlRadius)
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "종목 검색",
                                tint = TextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "종목 검색 (예: microsoft, NVDA, 삼성전자, BTC)...",
                                        fontSize = 12.sp,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = TextPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(BrandPrimary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            combinedSearchMatches.firstOrNull()?.let { picked ->
                                                searchQuery = ""
                                                onSwitchStock(picked)
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chart_top_search_input")
                                )
                            }
                            if (isSearchingRemote) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 1.6.dp,
                                    color = BrandPrimary
                                )
                            } else if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "지우기",
                                    tint = TextMuted,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }

                        // Instant Search Dropdown Results (inherits AppDesignTokens surface)
                        if (searchQuery.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .themedSurfaceCard(cornerRadius = tokens.controlRadius + 2.dp, highlighted = true)
                                    .testTag("chart_search_results")
                            ) {
                                if (combinedSearchMatches.isEmpty() && !isSearchingRemote) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                coroutineScope.launch {
                                                    isSearchingRemote = true
                                                    remoteResults = runCatching { onSearchRemoteStock(searchQuery.trim()) }.getOrDefault(emptyList())
                                                    isSearchingRemote = false
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "'$searchQuery' 원격 시세 검색 시도 ›",
                                            fontSize = 11.5.sp,
                                            color = BrandPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    combinedSearchMatches.take(6).forEachIndexed { idx, candidate ->
                                        if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = ClayBorder)
                                        val cDelta = if (candidate.changeRate >= 0) NeonGreen else NeonRed
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    searchQuery = ""
                                                    remoteResults = emptyList()
                                                    onSwitchStock(candidate)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("chart_search_item_${candidate.symbol}"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = candidate.name,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${candidate.symbol} · ${candidate.market.name}",
                                                    fontSize = 10.sp,
                                                    color = TextMuted
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = formatAssetPrice(candidate.currentPrice, candidate.market),
                                                    style = TabularRateBadge.copy(fontSize = 11.5.sp),
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = "${if (candidate.changeRate >= 0) "+" else ""}${"%.2f".format(candidate.changeRate)}%",
                                                    style = TabularRateBadge.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                                    color = cDelta
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = ClayBorder)
                }
            },
            bottomBar = {}
        ) { innerPadding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .testTag("stock_detail_screen")
            ) {
                // 1. Asymmetric 65:35 Execution Price & Live Telemetry Header (Ambitious Entrance)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambitiousEntrance(order = 0, triggerKey = stock.symbol)
                        .height(IntrinsicSize.Min)
                        .background(ClayCanvas)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.85f)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = stock.market.name,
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

                // 2.5 Active Condition Indicator Badges (when launched from Condition List)
                if (activeConditionLabels.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BrandPrimary.copy(alpha = 0.08f))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("active_condition_indicator_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "충족 지표",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandPrimary
                        )
                        activeConditionLabels.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = ClayCanvasDeep,
                                border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "✓ $badge",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = ClayBorder)
                }

                // 2.8 My Holding Avg-Price Bar (Directly linked to Candlestick Avg-Price Line)
                val myHolding = remember(allHoldings, stock.symbol) {
                    allHoldings.find { it.symbol.equals(stock.symbol, ignoreCase = true) && it.quantity > 0.0 }
                }
                val alertTargetLines = remember(activeRulesForStock, stock.symbol) {
                    activeRulesForStock
                        .filter {
                            it.isEnabled &&
                                it.targetSymbol.equals(stock.symbol, ignoreCase = true) &&
                                (it.ruleType == RuleType.PRICE_ABOVE || it.ruleType == RuleType.PRICE_BELOW) &&
                                it.thresholdValue > 0.0
                        }
                        .map { rule ->
                            val lbl = if (rule.ruleType == RuleType.PRICE_ABOVE) "목표↑" else "지지↓"
                            lbl to rule.thresholdValue
                        }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (myHolding != null) {
                        val pnlPct = if (myHolding.avgBuyPrice > 0.0 && stock.currentPrice > 0.0) {
                            ((stock.currentPrice - myHolding.avgBuyPrice) / myHolding.avgBuyPrice) * 100.0
                        } else 0.0
                        val pnlColor = if (pnlPct >= 0.0) tokens.signalUp else tokens.signalDown
                        val qtyStr = if (myHolding.quantity % 1.0 == 0.0) "%,.0f".format(myHolding.quantity) else "%,.3f".format(myHolding.quantity)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "보유 ${qtyStr}주 · 평단 ${formatAssetPrice(myHolding.avgBuyPrice, stock.market)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "%+.2f%%".format(pnlPct),
                                style = TabularRateBadge.copy(fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold),
                                color = pnlColor
                            )
                        }
                    } else {
                        Text(
                            text = "미보유 종목 · 평단가 등록 시 차트에 수평선 표시",
                            fontSize = 10.sp,
                            color = tokens.textMuted
                        )
                    }
                    Surface(
                        onClick = { activeSheet = DetailDrawerSheet.HOLDING_EDITOR },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = tokens.surface,
                        border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                        modifier = Modifier.testTag("chart_edit_holding_btn")
                    ) {
                        Text(
                            text = if (myHolding != null) "평단 수정" else "+ 평단 등록",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // 3. Dominant Candlestick + Elliott Wave Chart (Ambitious Entrance)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambitiousEntrance(order = 1, triggerKey = stock.symbol)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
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
                        avgBuyPrice = myHolding?.avgBuyPrice,
                        alertTargetPrices = alertTargetLines,
                        onRetryLoad = {
                            coroutineScope.launch {
                                dataManager.ensureCandlesLoaded(stock.symbol, selectedTimeframe, customDays, forceRefresh = true)
                            }
                        }
                    )
                }

                // 4. Token-Driven Chart Action Row (Ambitious Entrance)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambitiousEntrance(order = 2, triggerKey = stock.symbol)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .themedSurfaceCard()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExecutionDockButton(
                        label = "추가정보%",
                        icon = Icons.Filled.ShowChart,
                        selected = activeSheet == DetailDrawerSheet.RETURN_HISTORY,
                        onClick = { activeSheet = DetailDrawerSheet.RETURN_HISTORY },
                        modifier = Modifier.testTag("cta_return_history_btn")
                    )
                    ExecutionDockButton(
                        label = "지표",
                        icon = Icons.Filled.Analytics,
                        selected = activeSheet == DetailDrawerSheet.TECHNICALS,
                        onClick = { activeSheet = DetailDrawerSheet.TECHNICALS },
                        modifier = Modifier.testTag("cta_open_technicals_btn")
                    )
                    Surface(
                        onClick = { activeSheet = DetailDrawerSheet.AI_LONG_SHORT },
                        shape = RoundedCornerShape(12.dp),
                        color = pal.accentPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("cta_open_ai_sheet_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = pal.accentPrimaryInk,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "롱/숏 전략",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = pal.accentPrimaryInk,
                                maxLines = 1
                            )
                        }
                    }
                    ExecutionDockButton(
                        label = "백테스트",
                        icon = Icons.Filled.AutoGraph,
                        selected = false,
                        accentTint = pal.accentSecondary,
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

                // 5. Latest Yahoo Finance News + Gemini 3-Line AI Summary Card
                LaunchedEffect(stock.symbol) {
                    onLoadStockNews(stock, false)
                }
                StockNewsSummaryCard(
                    symbol = stock.symbol,
                    newsState = stockNewsState,
                    hasGeminiKey = hasGeminiKey,
                    onRefreshNews = { onLoadStockNews(stock, true) },
                    onRequestGeminiSummary = { onRequestGeminiNewsSummary(stock) },
                    onOpenFactCheckWithNews = onOpenFactCheckWithNews,
                    modifier = Modifier.ambitiousEntrance(order = 3, triggerKey = stock.symbol)
                )

                Spacer(modifier = Modifier.height(96.dp))
            }
        }

        // Drawing-Animated Sheet 1: Technicals Overview (25-bar Drawing Gauge + Indicators + Pivot S&R + Last 5 Bars)
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.TECHNICALS,
            title = "${stock.name} · 기술적 지표",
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

        // Drawing-Animated Sheet 4: Holding Avg-Price Editor directly from Chart
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.HOLDING_EDITOR,
            title = "${stock.name.substringBefore(" (")} · 보유 평단가",
            subtitle = "입력된 평단가는 캔들차트 위 수평선으로 즉시 표시됩니다",
            accentColor = tokens.accent,
            onDismiss = { activeSheet = DetailDrawerSheet.NONE },
            testTag = "sheet_chart_holding_editor"
        ) {
            HoldingEditorSheetContent(
                stocks = allStocks.ifEmpty { listOf(stock) },
                existingHoldings = allHoldings,
                initialStock = stock,
                onSaveHolding = onSaveHolding,
                onDeleteHolding = onDeleteHolding,
                onDismiss = { activeSheet = DetailDrawerSheet.NONE }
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
                        color = tokens.accentInk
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
                                    checkedThumbColor = tokens.accentInk,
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

        // Drawing-Animated Sheet 4: Favorite Folder Assignment + Quick Create + Delete
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.FAVORITE_GROUPS,
            title = "${stock.name} · 관심 그룹(폴더)",
            subtitle = "체크한 폴더는 시세 홈 상단 그룹에서 바로 모아볼 수 있습니다",
            accentColor = AccentGold,
            onDismiss = { activeSheet = DetailDrawerSheet.NONE },
            testTag = "sheet_favorite_groups"
        ) {
            // Basic star toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClaySurface, RoundedCornerShape(5.dp))
                    .border(1.dp, ClayBorder, RoundedCornerShape(5.dp))
                    .clickable { onToggleFavorite() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (stock.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = if (stock.isFavorite) AccentGold else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "기본 즐겨찾기(★)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
                Text(
                    text = if (stock.isFavorite) "등록됨" else "미등록",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (stock.isFavorite) AccentGold else TextMuted
                )
            }

            // Folder checklist
            favoriteGroups.forEach { group ->
                val isMember = stock.symbol in group.symbols
                val gColor = Color(group.colorHex.toInt())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isMember) gColor.copy(alpha = 0.12f) else ClaySurface,
                            RoundedCornerShape(5.dp)
                        )
                        .border(
                            1.dp,
                            if (isMember) gColor.copy(alpha = 0.65f) else ClayBorder,
                            RoundedCornerShape(5.dp)
                        )
                        .clickable { onToggleStockInGroup(group.id, stock.symbol) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("fav_folder_row_${group.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(
                                    if (isMember) gColor else Color.Transparent,
                                    RoundedCornerShape(3.dp)
                                )
                                .border(1.dp, if (isMember) gColor else TextMuted, RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isMember) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = tokens.accentInk,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(gColor)
                        )
                        Text(
                            text = group.name,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${group.symbols.size}",
                            style = TabularRateBadge.copy(fontSize = 10.5.sp),
                            color = TextMuted
                        )
                    }

                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "그룹 삭제",
                        tint = NeonRed.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onDeleteGroup(group.id) }
                    )
                }
            }

            // Quick new folder + add stock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 36.dp)
                        .background(tokens.surfaceRecessed, RoundedCornerShape(tokens.controlRadius))
                        .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (newFolderInput.isEmpty()) {
                        Text(
                            text = "새 관심 폴더 이름...",
                            fontSize = 11.5.sp,
                            color = tokens.textMuted
                        )
                    }
                    BasicTextField(
                        value = newFolderInput,
                        onValueChange = { newFolderInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = tokens.textPrimary, fontSize = 12.sp),
                        cursorBrush = SolidColor(tokens.accentSecondary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Surface(
                    onClick = {
                        if (newFolderInput.isNotBlank()) {
                            onCreateGroupWithStock(newFolderInput.trim(), stock.symbol)
                            newFolderInput = ""
                        }
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.accent,
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = tokens.accentInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "폴더 추가",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.accentInk
                        )
                    }
                }
            }

            // Open Full Group Manager
            Surface(
                onClick = { activeSheet = DetailDrawerSheet.GROUP_MANAGER },
                shape = RoundedCornerShape(tokens.controlRadius),
                color = tokens.surface,
                border = BorderStroke(tokens.borderWidth, tokens.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "전체 관심 그룹 관리 (이름 변경 · 순서 · 삭제)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }
        }

        // Drawing-Animated Sheet 5: Full Group Manager
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.GROUP_MANAGER,
            title = "관심 그룹 관리",
            subtitle = "그룹 추가 · 이름 변경 · 색상 · 순서 · 구성 종목 편집 · 삭제",
            accentColor = BrandPrimary,
            onDismiss = { activeSheet = DetailDrawerSheet.NONE },
            testTag = "sheet_detail_group_manager"
        ) {
            GroupManagerSheetContent(
                groups = favoriteGroups,
                allStocks = allStocks,
                onCreateGroup = { name -> onCreateGroupWithStock(name, stock.symbol) },
                onRenameGroup = onRenameGroup,
                onCycleColor = onCycleGroupColor,
                onMoveGroup = onMoveGroup,
                onToggleStockInGroup = onToggleStockInGroup,
                onDeleteGroup = onDeleteGroup
            )
        }

        // Drawing-Animated Sheet 6: Stock Asset Return % History (일/주/월/년)
        DrawingRevealBottomSheet(
            visible = activeSheet == DetailDrawerSheet.RETURN_HISTORY,
            title = "${stock.name} · 기간별 수익률 히스토리",
            subtitle = "일별 · 주별 · 월별 · 년별 변화(%) 드로잉 차트",
            accentColor = BrandPrimary,
            onDismiss = { activeSheet = DetailDrawerSheet.NONE },
            testTag = "sheet_stock_return_history"
        ) {
            AssetReturnHistoryCard(
                stocks = allStocks.ifEmpty { listOf(stock) },
                groups = favoriteGroups,
                selectedGroupId = "ALL",
                onSelectGroup = {},
                fixedStock = stock
            )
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
