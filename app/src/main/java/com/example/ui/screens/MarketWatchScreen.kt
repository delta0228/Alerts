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
import com.example.ui.components.GlacialPosterHeroCard
import com.example.ui.components.GroupManagerSheetContent
import com.example.ui.components.PortfolioDonutCard
import com.example.ui.components.SquarifiedTreemapView
import com.example.ui.components.TreemapSizeMetric
import com.example.ui.components.glacialCard
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.GlacialWideSubtitle
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.SpatialMaterialMode
import com.example.ui.theme.TabularRateBadge

/**
 * STOCKY v4 — GLACIAL NORDIC // 04
 * Direct visual clone of the Icelandic Glacial Nordic poster aesthetic:
 * - Overcast Mist -> Basalt Sea Stacks -> Foaming Surf -> Volcanic Black Sand Hero Poster
 * - Animated Drawing Geometric Triangulation Wireframe + Vertex Arcs + Open △ Glyphs
 * - Ultra-wide-tracked minimalist typography & restrained Glacial Ice / Volcanic Rust signals
 * - Full v2/v3 functionality: Group Selector & Manager/Delete, Treemap, Donut, Return % History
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
    onRefreshNow: () -> Unit = {},
    onClearCooldownNotice: () -> Unit = {},
    onSearchRemoteStock: suspend (String) -> List<Stock> = { emptyList() },
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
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
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("market_watch_screen"),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // 1. Minimalist Glacial Nordic Wide-Tracked Masthead
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "△  STOCKY",
                        style = GlacialWideSubtitle.copy(fontSize = 13.sp, letterSpacing = 4.2.sp),
                        color = GlacialFrostLine
                    )
                    Text(
                        text = "NORDIC // 04",
                        style = GlacialMicroMono.copy(fontSize = 9.sp, letterSpacing = 2.4.sp),
                        color = GlacialFrostLine.copy(alpha = 0.72f)
                    )
                }

                // 2. Cloned GLACIAL NORDIC // 01 Icelandic Mist & Black Sand Hero Poster
                GlacialPosterHeroCard(
                    title = "GLACIAL",
                    subtitle = activeGroup?.let { "${it.name.uppercase()} // 04" } ?: "NORDIC // 04",
                    bottomLeftTag = activeGroup?.name ?: "빙하",
                    portfolioSummaryText = "%+.2f%%".format(avgChange),
                    portfolioPositive = avgChange >= 0.0,
                    stockCount = displayedStocks.size
                )

                // 3. Sharp Architectural 2-Column Glacial Telemetry Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val primaryIdx = marketIndices.firstOrNull()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .glacialCard(cornerRadius = 8.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "△  ${primaryIdx?.title ?: "KOSPI"}",
                            style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                            color = pal.textMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = primaryIdx?.let { "%+.2f%%".format(it.changeRate) } ?: "--",
                                style = TabularRateBadge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                                color = if ((primaryIdx?.changeRate ?: 0.0) >= 0.0) pal.positive else pal.negative
                            )
                            Text(
                                text = "INDEX",
                                style = GlacialMicroMono.copy(fontSize = 8.sp),
                                color = pal.textMuted
                            )
                        }
                    }

                    val secondIdx = marketIndices.getOrNull(2) ?: marketIndices.getOrNull(1)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .glacialCard(cornerRadius = 8.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "◇  ${secondIdx?.title ?: "BREADTH"}",
                            style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                            color = pal.textMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = secondIdx?.let { "%+.2f%%".format(it.changeRate) }
                                    ?: "$risingCount / ${displayedStocks.size}",
                                style = TabularRateBadge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                                color = if ((secondIdx?.changeRate ?: 0.0) >= 0.0) pal.positive else pal.negative
                            )
                            Text(
                                text = "UP $risingCount",
                                style = GlacialMicroMono.copy(fontSize = 8.sp),
                                color = pal.textSub
                            )
                        }
                    }
                }

                // 4. Drawing-Animated Group (Folder) Selector Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glacialCard(cornerRadius = 8.dp, highlighted = groupDrawerOpen)
                            .clickable {
                                groupDrawerOpen = !groupDrawerOpen
                                if (groupDrawerOpen) groupAnimKey++
                            }
                            .padding(horizontal = 13.dp, vertical = 11.dp)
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
                                fontWeight = FontWeight.SemiBold,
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
                                accentColor = GlacialFrostLine.copy(alpha = 0.80f),
                                originXFraction = 0.5f
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glacialCard(cornerRadius = 8.dp, highlighted = true)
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
                                        border = BorderStroke(0.8.dp, GlacialFrostLine.copy(alpha = 0.35f)),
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
                                                fontWeight = FontWeight.SemiBold,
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
                                            .border(0.8.dp, GlacialFrostLine.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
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

                // 5. Glacial Nordic Squarified Treemap
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glacialCard(cornerRadius = 10.dp)
                        .padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            TreemapSizeMetric.entries.forEach { m ->
                                val selected = sizeMetric == m
                                Surface(
                                    onClick = { sizeMetric = m },
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (selected) pal.accentPrimary else GlacialFrostLine.copy(alpha = 0.18f)
                                    )
                                ) {
                                    Text(
                                        text = m.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) pal.accentPrimaryInk else pal.textSub,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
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
                        onSelectStock = onSelectStock,
                        modifier = Modifier.height(286.dp)
                    )
                }

                // 6. Glacial Donut Portfolio Card
                PortfolioDonutCard(
                    title = if (activeGroup != null) "${activeGroup.name} 포트폴리오 비중" else "전체 포트폴리오 비중",
                    stocks = displayedStocks,
                    isExtraInfoOpen = extraInfoOpen,
                    onToggleExtraInfo = {
                        extraInfoOpen = !extraInfoOpen
                        if (extraInfoOpen) extraInfoAnimKey++
                    },
                    onSelectStock = onSelectStock
                )

                // 7. Drawing-Animated Extra Info: Return % History (일/주/월/년 · 그룹별/종목별)
                AnimatedVisibility(
                    visible = extraInfoOpen,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DrawingBranchConnector(
                            triggerKey = extraInfoAnimKey,
                            accentColor = GlacialFrostLine.copy(alpha = 0.80f),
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

        // Full Group Management & Delete Sheet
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
        shape = RoundedCornerShape(4.dp),
        color = if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            0.8.dp,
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
