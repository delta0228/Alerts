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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.MarketIndex
import com.example.model.MarketSyncStatus
import com.example.model.Stock
import com.example.ui.components.AssetReturnHistoryCard
import com.example.ui.components.DrawingBranchConnector
import com.example.ui.components.DrawingRevealBottomSheet
import com.example.ui.components.GroupManagerSheetContent
import com.example.ui.components.PortfolioDonutCard
import com.example.ui.components.SquarifiedTreemapView
import com.example.ui.components.TreemapSizeMetric
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PriceBadgeInk
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * STOCKY v2.0 — MarketWatch Home:
 * - Top Drawing-Animated Group/Folder Selector + Full Group Manager & Delete
 * - Interactive Orderflow Squarified Treemap (tap any stock tile -> Chart Page)
 * - Portfolio Donut Card right underneath Treemap
 * - Drawing-Animated '추가정보' Asset Return % History (일/주/월/년 × 그룹별/종목별)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarketWatchScreen(
    stocks: List<Stock>,
    favoriteGroups: List<FavoriteGroup> = emptyList(),
    selectedGroupId: String = "ALL",
    onSelectGroup: (String) -> Unit = {},
    onCreateGroup: (String) -> Unit = {},
    onRenameGroup: (String, String) -> Unit = { _, _ -> },
    onCycleGroupColor: (String) -> Unit = {},
    onMoveGroup: (String, Int) -> Unit = { _, _ -> },
    onToggleStockInGroup: (String, String) -> Unit = { _, _ -> },
    onDeleteGroup: (String) -> Unit = {},
    isMonitoring: Boolean = true,
    onToggleMonitoring: () -> Unit = {},
    onSelectStock: (Stock) -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    onQuickAddAlert: (Stock) -> Unit = {},
    onOpenRuleBuilder: () -> Unit = {},
    onOpenConditionScanner: () -> Unit = {},
    onOpenBacktest: () -> Unit = {},
    onOpenDocs: () -> Unit = {},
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
    var groupDrawerOpen by remember { mutableStateOf(false) }
    var groupAnimKey by remember { mutableIntStateOf(0) }
    var showGroupManagerSheet by remember { mutableStateOf(false) }
    var quickNewGroupName by remember { mutableStateOf("") }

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

    Box(modifier = modifier.fillMaxSize().background(ClayCanvas)) {
        Scaffold(
            containerColor = ClayCanvas,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("market_watch_screen"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Clean Masthead (NO decorative DESK label) + Live Index Ticker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STOCKY",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        marketIndices.take(3).forEach { idx ->
                            val col = if (idx.isUp) NeonGreen else NeonRed
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(idx.title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Text("%+.2f%%".format(idx.changeRate), style = TabularRateBadge.copy(fontSize = 10.sp), color = col)
                            }
                        }
                    }
                }

                HorizontalDivider(color = ClayBorder)

                // 2. Top Drawing-Animated Group (Folder) Selector
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = {
                            groupDrawerOpen = !groupDrawerOpen
                            if (groupDrawerOpen) groupAnimKey++
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = ClaySurface,
                        border = BorderStroke(1.dp, if (groupDrawerOpen) BrandPrimary else ClayBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("market_group_selector_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Folder,
                                    contentDescription = "그룹",
                                    tint = activeGroup?.let { Color(it.colorHex) } ?: BrandPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = activeGroup?.name ?: "전체 종목",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = ClayMint
                                ) {
                                    Text(
                                        text = "${displayedStocks.size}종목",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("그룹 선택", fontSize = 10.5.sp, color = TextSecondary)
                                Icon(
                                    imageVector = if (groupDrawerOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = BrandPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = groupDrawerOpen,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DrawingBranchConnector(triggerKey = groupAnimKey, originXFraction = 0.5f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0B1010))
                                    .border(1.dp, BrandPrimary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "관심 그룹(폴더)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandPrimary
                                    )
                                    Surface(
                                        onClick = { showGroupManagerSheet = true },
                                        shape = RoundedCornerShape(4.dp),
                                        color = ClaySurfaceBright,
                                        border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("open_group_manager_btn")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = "그룹 관리",
                                                tint = BrandPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "그룹 관리 · 삭제",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = BrandPrimary
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val allChips = listOf(
                                        Triple("ALL", "전체 종목", BrandPrimary to stocks.size)
                                    ) + favoriteGroups.map { g ->
                                        Triple(g.id, g.name, Color(g.colorHex) to g.symbols.size)
                                    }
                                    allChips.forEach { (id, label, colorCount) ->
                                        val isChosen = selectedGroupId == id
                                        Surface(
                                            onClick = { onSelectGroup(id) },
                                            shape = RoundedCornerShape(5.dp),
                                            color = if (isChosen) BrandPrimary else ClaySurface,
                                            border = BorderStroke(1.dp, if (isChosen) BrandPrimary else ClayBorder)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isChosen) PriceBadgeInk else colorCount.first)
                                                )
                                                Text(
                                                    text = label,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isChosen) PriceBadgeInk else TextPrimary
                                                )
                                                Text(
                                                    text = "${colorCount.second}",
                                                    fontSize = 9.5.sp,
                                                    color = if (isChosen) PriceBadgeInk.copy(alpha = 0.75f) else TextMuted
                                                )
                                            }
                                        }
                                    }
                                }

                                // Quick inline "+ 생성"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 38.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(ClaySurfaceRecessed)
                                            .border(1.dp, ClayBorder, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 9.dp, vertical = 9.dp)
                                    ) {
                                        BasicTextField(
                                            value = quickNewGroupName,
                                            onValueChange = { quickNewGroupName = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = TextPrimary, fontSize = 11.sp),
                                            cursorBrush = SolidColor(BrandPrimary),
                                            modifier = Modifier.fillMaxWidth(),
                                            decorationBox = { inner ->
                                                if (quickNewGroupName.isEmpty()) {
                                                    Text("새 관심 그룹(폴더) 이름...", fontSize = 11.sp, color = TextMuted)
                                                }
                                                inner()
                                            }
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            if (quickNewGroupName.isNotBlank()) {
                                                onCreateGroup(quickNewGroupName)
                                                quickNewGroupName = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(5.dp),
                                        color = BrandPrimary
                                    ) {
                                        Text(
                                            text = "+ 생성",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = PriceBadgeInk,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Treemap Area Metric Selector + Tap Hint
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TreemapSizeMetric.entries.forEach { m ->
                            val active = sizeMetric == m
                            Surface(
                                onClick = { sizeMetric = m },
                                shape = RoundedCornerShape(4.dp),
                                color = if (active) BrandPrimary else ClaySurface,
                                border = BorderStroke(1.dp, if (active) BrandPrimary else ClayBorder)
                            ) {
                                Text(
                                    text = m.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) PriceBadgeInk else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "타일 탭 → 차트 이동",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandPrimary
                    )
                }

                // 4. Interactive Squarified Treemap (tap any stock -> Chart Page)
                SquarifiedTreemapView(
                    stocks = displayedStocks,
                    favoriteSymbols = allGroupedSymbols,
                    sizeMetric = sizeMetric,
                    onSelectStock = onSelectStock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(254.dp)
                )

                // 5. Donut Portfolio Card right below the Treemap
                PortfolioDonutCard(
                    title = activeGroup?.let { "${it.name} 자산 비중" } ?: "전체 포트폴리오 비중",
                    stocks = displayedStocks,
                    isExtraInfoOpen = extraInfoOpen,
                    onToggleExtraInfo = {
                        extraInfoOpen = !extraInfoOpen
                        if (extraInfoOpen) extraInfoAnimKey++
                    },
                    onSelectStock = onSelectStock
                )

                // 6. Drawing-Animated '추가정보' Asset Return % History (일/주/월/년, 그룹별 & 종목별)
                AnimatedVisibility(
                    visible = extraInfoOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DrawingBranchConnector(triggerKey = extraInfoAnimKey, originXFraction = 0.82f)
                        AssetReturnHistoryCard(
                            groups = favoriteGroups,
                            stocks = stocks,
                            selectedGroupId = selectedGroupId,
                            onSelectGroup = onSelectGroup
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Full Group Management & Delete Bottom Sheet
        DrawingRevealBottomSheet(
            visible = showGroupManagerSheet,
            title = "그룹(폴더) 관리 및 삭제",
            subtitle = "이름 수정 · 색상 변경 · 순서 · 구성 종목 편집 · 삭제",
            accentColor = BrandPrimary,
            onDismiss = { showGroupManagerSheet = false },
            testTag = "group_manager_sheet"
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
