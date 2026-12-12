package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FavoriteGroup
import com.example.data.local.entities.HoldingEntity
import com.example.engine.DisplayCurrency
import com.example.engine.PortfolioValuationEngine
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.MarketIndex
import com.example.model.MarketSyncStatus
import com.example.model.NasdaqFuturesPositioning
import com.example.model.Stock
import com.example.ui.components.AssetReturnHistoryCard
import com.example.ui.components.DrawingBranchConnector
import com.example.ui.components.DrawingRevealBottomSheet
import com.example.ui.components.GroupManagerSheetContent
import com.example.ui.components.HoldingEditorSheetContent
import com.example.ui.components.MarketSessionBadgeStrip
import com.example.ui.components.PortfolioDonutCard
import com.example.ui.components.RealPortfolioPnlCard
import com.example.ui.components.SquarifiedTreemapView
import com.example.ui.components.TreemapSizeMetric
import com.example.ui.components.ambitiousEntrance
import com.example.ui.components.ambitiousScrollHeader
import com.example.ui.components.glacialCard
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.GlacialWideSubtitle
import com.example.ui.theme.GlacialWideTitle
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.SpatialMaterialMode
import com.example.ui.theme.TabularRateBadge

/**
 * STOCKY v4 — Glacial Nordic Aesthetic organically infused into real trading UI.
 * ZERO pasted decorative posters: opens directly into live portfolio telemetry,
 * Drawing Group Selector, Glacial Ice/Basalt Treemap, Orbital-Wireframe Donut, and Return History
 * over the quiet Icelandic mist-to-basalt atmospheric canvas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarketWatchScreen(
    stocks: List<Stock>,
    favoriteGroups: List<FavoriteGroup> = emptyList(),
    selectedGroupId: String = "ALL",
    selectedPalette: ExpressivePaletteId = ExpressivePaletteId.ACID_COBALT,
    spatialMaterial: SpatialMaterialMode = SpatialMaterialMode.GLASS,
    onSelectPalette: (ExpressivePaletteId) -> Unit = {},
    onSelectMaterial: (SpatialMaterialMode) -> Unit = {},
    onSelectGroup: (String) -> Unit = {},
    onCreateGroup: (String) -> Unit = {},
    onRenameGroup: (String, String) -> Unit = { _, _ -> },
    onCycleGroupColor: (String) -> Unit = {},
    onMoveGroup: (String, Int) -> Unit = { _, _ -> },
    onToggleStockInGroup: (String, String) -> Unit = { _, _ -> },
    onDeleteGroup: (String) -> Unit = {},
    isMonitoring: Boolean,
    onToggleMonitoring: () -> Unit,
    onSelectStock: (Stock) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onQuickAddAlert: (Stock) -> Unit,
    onOpenRuleBuilder: () -> Unit,
    onOpenConditionScanner: () -> Unit = {},
    onOpenBacktest: () -> Unit = {},
    onOpenDocs: () -> Unit = {},
    marketIndices: List<MarketIndex> = emptyList(),
    sparklines: Map<String, List<Double>> = emptyMap(),
    syncStatus: MarketSyncStatus = MarketSyncStatus(),
    rules: List<AlertRule> = emptyList(),
    histories: List<AlertHistory> = emptyList(),
    holdings: List<HoldingEntity> = emptyList(),
    displayCurrency: DisplayCurrency = DisplayCurrency.KRW,
    usdKrwRate: Double = PortfolioValuationEngine.DEFAULT_USD_KRW_RATE,
    onToggleDisplayCurrency: () -> Unit = {},
    onSaveHolding: (symbol: String, quantity: Double, avgBuyPrice: Double, memo: String) -> Unit = { _, _, _, _ -> },
    onDeleteHolding: (symbol: String) -> Unit = {},
    nasdaqPositioning: NasdaqFuturesPositioning? = null,
    onOpenSmartMoney: (initialTab: Int) -> Unit = {},
    onRefreshNow: () -> Unit = {},
    onClearCooldownNotice: () -> Unit = {},
    onSearchRemoteStock: suspend (String) -> List<Stock> = { emptyList() },
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    var groupDrawerOpen by remember { mutableStateOf(false) }
    var groupAnimKey by remember { mutableIntStateOf(0) }
    var showGroupManagerSheet by remember { mutableStateOf(false) }
    var showHoldingEditorSheet by remember { mutableStateOf(false) }
    var editingHoldingStock by remember { mutableStateOf<Stock?>(null) }
    var holdingsExpanded by remember { mutableStateOf(false) }
    var quickNewGroupName by remember { mutableStateOf("") }

    val portfolioSummary = remember(holdings, stocks, displayCurrency, usdKrwRate) {
        PortfolioValuationEngine.evaluate(holdings, stocks, displayCurrency, usdKrwRate)
    }

    var sizeMetric by remember { mutableStateOf(TreemapSizeMetric.WEIGHT) }
    var extraInfoOpen by remember { mutableStateOf(false) }
    var extraInfoAnimKey by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    LaunchedEffect(syncStatus.cooldownNotice) {
        val notice = syncStatus.cooldownNotice
        if (!notice.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message = notice, duration = SnackbarDuration.Short)
            onClearCooldownNotice()
        }
    }

    val activeGroup = remember(favoriteGroups, selectedGroupId) {
        favoriteGroups.find { it.id == selectedGroupId }
    }

    val displayedStocks = remember(stocks, activeGroup, selectedGroupId) {
        if (selectedGroupId == "ALL" || activeGroup == null) {
            stocks
        } else {
            stocks.filter { it.symbol in activeGroup.symbols }
        }
    }

    val allGroupedSymbols = remember(favoriteGroups) {
        favoriteGroups.flatMap { it.symbols }.toSet()
    }

    val avgChange = remember(displayedStocks) {
        if (displayedStocks.isEmpty()) 0.0 else displayedStocks.map { it.changeRate }.average()
    }
    val risingCount = remember(displayedStocks) { displayedStocks.count { it.changeRate > 0.0 } }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("market_watch_screen"),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // 1. Unified Compact Masthead + Live Session & FX Row (keeps Treemap immediately above the fold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambitiousEntrance(order = 0)
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "△  STOCKY",
                        style = GlacialWideSubtitle.copy(fontSize = 13.5.sp, letterSpacing = 4.2.sp),
                        color = GlacialFrostLine
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onToggleDisplayCurrency,
                            shape = RoundedCornerShape(4.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(0.75.dp, GlacialFrostLine.copy(alpha = 0.24f)),
                            modifier = Modifier.testTag("currency_toggle_pill")
                        ) {
                            Text(
                                text = "${displayCurrency.code} ₩%,.0f".format(usdKrwRate),
                                style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                color = pal.accentPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                editingHoldingStock = null
                                showHoldingEditorSheet = true
                            },
                            shape = RoundedCornerShape(4.dp),
                            color = pal.accentPrimary,
                            modifier = Modifier.testTag("add_holding_btn")
                        ) {
                            Text(
                                text = if (portfolioSummary.hasHoldings) "보유 ${portfolioSummary.items.size} +" else "+ 보유",
                                style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                                color = pal.accentPrimaryInk,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // 2. Unified Asset Valuation / Group Delta + Indices + NQ=F Long/Short Strip (Compact Hero)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambitiousEntrance(order = 1)
                        .ambitiousScrollHeader(scrollState)
                        .padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            modifier = Modifier.clickable(enabled = portfolioSummary.hasHoldings) {
                                holdingsExpanded = !holdingsExpanded
                            }
                        ) {
                            if (portfolioSummary.hasHoldings) {
                                Text(
                                    text = "REAL PORTFOLIO · ${if (holdingsExpanded) "접기 ▲" else "상세 ▼"}",
                                    style = GlacialMicroMono.copy(fontSize = 8.sp, letterSpacing = 1.6.sp),
                                    color = GlacialFrostLine.copy(alpha = 0.68f)
                                )
                                Text(
                                    text = PortfolioValuationEngine.formatMoney(portfolioSummary.totalMarketValue, portfolioSummary.currency),
                                    style = GlacialWideTitle.copy(
                                        fontSize = 23.sp,
                                        lineHeight = 27.sp,
                                        letterSpacing = 0.6.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = pal.textMain
                                )
                                Text(
                                    text = "${PortfolioValuationEngine.formatMoney(portfolioSummary.totalUnrealizedPnl, portfolioSummary.currency, signed = true)} (%+.2f%%)".format(portfolioSummary.totalUnrealizedPnlPct),
                                    style = TabularRateBadge.copy(fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold),
                                    color = if (portfolioSummary.totalUnrealizedPnl >= 0.0) pal.positive else pal.negative
                                )
                            } else {
                                Text(
                                    text = activeGroup?.let { "GROUP // ${it.name}" } ?: "PORTFOLIO // ALL (${displayedStocks.size})",
                                    style = GlacialMicroMono.copy(fontSize = 8.5.sp, letterSpacing = 1.8.sp),
                                    color = GlacialFrostLine.copy(alpha = 0.65f)
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "%+.2f%%".format(avgChange),
                                    style = GlacialWideTitle.copy(
                                        fontSize = 26.sp,
                                        lineHeight = 30.sp,
                                        letterSpacing = 1.0.sp,
                                        fontWeight = FontWeight.Light
                                    ),
                                    color = if (avgChange >= 0.0) pal.positive else pal.negative
                                )
                            }
                        }

                        // Right-aligned live indices + NQ=F Long/Short quick telemetry
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            marketIndices.take(2).forEach { idx ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = idx.title,
                                        style = GlacialMicroMono.copy(fontSize = 8.sp),
                                        color = GlacialFrostLine.copy(alpha = 0.65f)
                                    )
                                    Text(
                                        text = "%+.2f%%".format(idx.changeRate),
                                        style = TabularRateBadge.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                                        color = if (idx.isUp) pal.positive else pal.negative
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val nqLong = nasdaqPositioning?.institutionalLongPct ?: 66.4
                                Text(
                                    text = "NQ=F 롱 %.0f%%".format(nqLong),
                                    style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = pal.positive,
                                    modifier = Modifier.clickable { onOpenSmartMoney(0) }
                                )
                                Text(
                                    text = "· 구루13F ›",
                                    style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = pal.accentPrimary,
                                    modifier = Modifier.clickable { onOpenSmartMoney(1) }
                                )
                            }
                        }
                    }

                    // Expandable Real Holdings Detail Card (keeps initial fold ultra-clean for Treemap)
                    AnimatedVisibility(
                        visible = holdingsExpanded && portfolioSummary.hasHoldings,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        RealPortfolioPnlCard(
                            summary = portfolioSummary,
                            onToggleCurrency = onToggleDisplayCurrency,
                            onOpenHoldingEditor = { target ->
                                editingHoldingStock = target
                                showHoldingEditorSheet = true
                            },
                            onSelectStock = onSelectStock
                        )
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = GlacialFrostLine.copy(alpha = 0.22f))
                }

                // 3. Drawing-Animated Group (Folder) Selector Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambitiousEntrance(order = 2)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glacialCard(cornerRadius = 6.dp, highlighted = groupDrawerOpen)
                            .clickable {
                                groupDrawerOpen = !groupDrawerOpen
                                if (groupDrawerOpen) groupAnimKey++
                            }
                            .padding(horizontal = 13.dp, vertical = 10.dp)
                            .testTag("home_group_selector_btn"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = "관심 그룹",
                                tint = GlacialFrostLine.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = activeGroup?.name ?: "전체 종목",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = pal.textMain
                            )
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = "${displayedStocks.size}",
                                    style = GlacialMicroMono.copy(fontSize = 9.sp),
                                    color = GlacialFrostLine,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "그룹 선택",
                                fontSize = 10.5.sp,
                                color = pal.textSub
                            )
                            Icon(
                                imageVector = if (groupDrawerOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = GlacialFrostLine,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = groupDrawerOpen,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DrawingBranchConnector(
                                triggerKey = groupAnimKey,
                                accentColor = GlacialFrostLine.copy(alpha = 0.78f),
                                originXFraction = 0.5f
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glacialCard(cornerRadius = 6.dp, highlighted = true)
                                    .padding(12.dp)
                                    .testTag("home_group_drawer"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "△  관심 그룹(폴더)",
                                        style = GlacialMicroMono.copy(fontSize = 9.5.sp),
                                        color = GlacialFrostLine
                                    )
                                    Surface(
                                        onClick = { showGroupManagerSheet = true },
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(0.75.dp, GlacialFrostLine.copy(alpha = 0.35f)),
                                        modifier = Modifier.testTag("open_group_manager_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = null,
                                                tint = GlacialFrostLine,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "그룹 관리 · 삭제",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = GlacialFrostLine
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GroupChip(
                                        name = "전체 종목",
                                        count = stocks.size,
                                        dotColor = GlacialFrostLine,
                                        selected = selectedGroupId == "ALL",
                                        onClick = { onSelectGroup("ALL") },
                                        modifier = Modifier.testTag("group_chip_ALL")
                                    )
                                    favoriteGroups.forEach { g ->
                                        GroupChip(
                                            name = g.name,
                                            count = g.symbols.size,
                                            dotColor = Color(g.colorHex.toInt()),
                                            selected = selectedGroupId == g.id,
                                            onClick = { onSelectGroup(g.id) },
                                            modifier = Modifier.testTag("group_chip_${g.id}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF0A0D0F))
                                            .border(0.75.dp, GlacialFrostLine.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        BasicTextField(
                                            value = quickNewGroupName,
                                            onValueChange = { quickNewGroupName = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = pal.textMain, fontSize = 12.sp),
                                            cursorBrush = SolidColor(GlacialFrostLine),
                                            modifier = Modifier.fillMaxWidth(),
                                            decorationBox = { inner ->
                                                if (quickNewGroupName.isEmpty()) {
                                                    Text("새 관심 그룹(폴더) 이름...", fontSize = 11.sp, color = pal.textMuted)
                                                }
                                                inner()
                                            }
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            if (quickNewGroupName.isNotBlank()) {
                                                onCreateGroup(quickNewGroupName.trim())
                                                quickNewGroupName = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(4.dp),
                                        color = pal.accentPrimary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                tint = pal.accentPrimaryInk,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "생성",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = pal.accentPrimaryInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Glacial Nordic Squarified Treemap (Ambitious Staggered Depth Entrance)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambitiousEntrance(order = 3)
                        .glacialCard(cornerRadius = 8.dp)
                        .padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            TreemapSizeMetric.entries.forEach { m ->
                                val selected = sizeMetric == m
                                Surface(
                                    onClick = { sizeMetric = m },
                                    shape = RoundedCornerShape(3.dp),
                                    color = if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(
                                        0.75.dp,
                                        if (selected) pal.accentPrimary else GlacialFrostLine.copy(alpha = 0.18f)
                                    ),
                                    modifier = Modifier.testTag("treemap_metric_${m.name}")
                                ) {
                                    Text(
                                        text = m.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) pal.accentPrimaryInk else pal.textSub,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "타일 탭 → 차트",
                            style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                            color = pal.textSub
                        )
                    }

                    SquarifiedTreemapView(
                        stocks = displayedStocks,
                        favoriteSymbols = allGroupedSymbols,
                        sizeMetric = sizeMetric,
                        portfolioSummary = portfolioSummary,
                        onSelectStock = onSelectStock,
                        modifier = Modifier.height(294.dp)
                    )
                }

                // 5. Glacial Orbital-Wireframe Donut Portfolio Card (Synced with Real Holdings Valuation)
                PortfolioDonutCard(
                    title = if (activeGroup != null) "${activeGroup.name} 포트폴리오 비중" else "전체 포트폴리오 비중",
                    stocks = displayedStocks,
                    portfolioSummary = portfolioSummary,
                    isExtraInfoOpen = extraInfoOpen,
                    onToggleExtraInfo = {
                        extraInfoOpen = !extraInfoOpen
                        if (extraInfoOpen) extraInfoAnimKey++
                    },
                    onSelectStock = onSelectStock,
                    modifier = Modifier.ambitiousEntrance(order = 4)
                )

                // 5.5 Compact Market Session & SmartMoney Strip positioned cleanly below Donut
                SmartMoneyHomeStrip(
                    positioning = nasdaqPositioning,
                    onOpenFuturesTab = { onOpenSmartMoney(0) },
                    onOpenGurusTab = { onOpenSmartMoney(1) }
                )
                MarketSessionBadgeStrip(
                    usdKrwRate = usdKrwRate,
                    displayCurrency = displayCurrency,
                    onToggleCurrency = onToggleDisplayCurrency
                )

                // 6. Drawing-Animated Extra Info: Return % History (일/주/월/년 · 그룹별/종목별)
                AnimatedVisibility(
                    visible = extraInfoOpen,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DrawingBranchConnector(
                            triggerKey = extraInfoAnimKey,
                            accentColor = GlacialFrostLine.copy(alpha = 0.78f),
                            originXFraction = 0.80f
                        )
                        AssetReturnHistoryCard(
                            groups = favoriteGroups,
                            stocks = stocks,
                            selectedGroupId = selectedGroupId,
                            onSelectGroup = onSelectGroup
                        )
                    }
                }

                Spacer(modifier = Modifier.height(86.dp))
            }
        }

        DrawingRevealBottomSheet(
            visible = showHoldingEditorSheet,
            title = "실보유 수량 · 평단가 입력",
            subtitle = "실시간 환율(₩%,.0f/$)로 KRW/USD 자동 환산".format(usdKrwRate),
            onDismiss = { showHoldingEditorSheet = false },
            testTag = "holding_editor_sheet"
        ) {
            HoldingEditorSheetContent(
                stocks = stocks,
                existingHoldings = holdings,
                initialStock = editingHoldingStock,
                onSaveHolding = onSaveHolding,
                onDeleteHolding = onDeleteHolding,
                onDismiss = { showHoldingEditorSheet = false }
            )
        }

        DrawingRevealBottomSheet(
            visible = showGroupManagerSheet,
            title = "관심 그룹 관리 · 삭제",
            subtitle = "그룹 추가 · 이름 수정 · 색상 변경 · 순서 · 구성 종목 · 삭제",
            accentColor = GlacialFrostLine,
            onDismiss = { showGroupManagerSheet = false },
            testTag = "sheet_group_manager"
        ) {
            GroupManagerSheetContent(
                groups = favoriteGroups,
                allStocks = stocks,
                onCreateGroup = onCreateGroup,
                onRenameGroup = onRenameGroup,
                onCycleColor = onCycleGroupColor,
                onMoveGroup = onMoveGroup,
                onToggleStockInGroup = onToggleStockInGroup,
                onDeleteGroup = onDeleteGroup
            )
        }
    }
}

@Composable
private fun GroupChip(
    name: String,
    count: Int,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(3.dp),
        color = if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            0.75.dp,
            if (selected) pal.accentPrimary else GlacialFrostLine.copy(alpha = 0.20f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (selected) pal.accentPrimaryInk else dotColor)
            )
            Text(
                text = name,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) pal.accentPrimaryInk else pal.textMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$count",
                style = TabularRateBadge.copy(fontSize = 9.5.sp),
                color = if (selected) pal.accentPrimaryInk.copy(alpha = 0.78f) else pal.textSub
            )
        }
    }
}
