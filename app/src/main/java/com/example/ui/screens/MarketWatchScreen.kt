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
import androidx.compose.foundation.layout.width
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
import com.example.ui.components.ExpressivePaletteSwitcher
import com.example.ui.components.GroupManagerSheetContent
import com.example.ui.components.KineticHeroHeader
import com.example.ui.components.PortfolioDonutCard
import com.example.ui.components.Spatial3DEmblemCard
import com.example.ui.components.SquarifiedTreemapView
import com.example.ui.components.TreemapSizeMetric
import com.example.ui.components.luminousGlassCard
import com.example.ui.components.specularSheenOverlay
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.SpatialMaterialMode
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TelemetryMonoMicro

/**
 * STOCKY v3 — 2026 Expressive Spatial Home
 * - Live OLED Luminous Palette Switcher (Acid Lime/Cobalt · Neon Coral/Violet · Cyber Cyan/Magenta)
 * - Extreme Scale Contrast Kinetic Hero Header (40sp Serif Italic Mix x 10sp Mono Telemetry)
 * - Interactive 60fps 3D Spatial Emblem (Glass / Clay / Chrome PBR, Drag Rotate, Light Pulse)
 * - 2-Column Spatial Bento Metrics
 * - Drawing-Animated Group Selector + Manager & Delete + Squarified Treemap + Donut + Return % History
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

    var degX by remember { mutableIntStateOf(18) }
    var degY by remember { mutableIntStateOf(32) }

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
    val momentumScore = remember(displayedStocks) {
        if (displayedStocks.isEmpty()) 50.0
        else (50.0 + avgChange * 8.5 + (risingCount.toDouble() / displayedStocks.size - 0.5) * 36.0).coerceIn(12.0, 99.4)
    }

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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("market_watch_screen"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Studio Top Bar: Glowing Pulse Dot + STOCKY V3 + 3-Palette Luminous Swatch Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(pal.accentPrimary)
                        )
                        Column {
                            Text(
                                text = "STOCKY V3",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp,
                                color = pal.textMain
                            )
                            Text(
                                text = "SPATIAL · 120Hz",
                                style = TelemetryMonoMicro.copy(fontSize = 8.5.sp),
                                color = pal.textSub
                            )
                        }
                    }

                    ExpressivePaletteSwitcher(
                        selectedPalette = selectedPalette,
                        onSelectPalette = onSelectPalette
                    )
                }

                // 2. Extreme Scale Contrast Kinetic Hero Header + Live 3D Angle Telemetry
                KineticHeroHeader(
                    badgeText = activeGroup?.name?.let { "GROUP · $it" } ?: "AURA MARKET · TIER 01",
                    topLine = "시장의",
                    italicAccentLine = "새로운 차원",
                    rightTopLabel = "GYRO / DRAG",
                    rightBottomValue = "X:%02d° Y:%02d°".format(degX % 100, degY % 100),
                    scrollOffsetPx = scrollState.value
                )

                // 3. Interactive 3D Spatial Emblem Viewport (Glass · Clay · Chrome + Drag Rotate + Pulse)
                Spatial3DEmblemCard(
                    materialMode = spatialMaterial,
                    onSelectMaterial = onSelectMaterial,
                    headlineMetricLabel = "SPATIAL PORTFOLIO PULSE",
                    headlineMetricValue = "%+.2f%%".format(avgChange),
                    headlineMetricUnit = "${displayedStocks.size} 종목",
                    onAnglesUpdate = { x, y ->
                        degX = x
                        degY = y
                    },
                    onPulseAction = { /* visual pulse + spin */ }
                )

                // 4. Quick Spatial Bento Metrics (2-Column Luminous Glass Cards)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .luminousGlassCard(cornerRadius = 22.dp)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "시장 모멘텀 지수",
                            style = TelemetryMonoMicro.copy(fontSize = 9.sp),
                            color = pal.textSub
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "%.1f".format(momentumScore),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = pal.textMain
                            )
                            Surface(
                                shape = CircleShape,
                                color = pal.accentPrimary
                            ) {
                                Text(
                                    text = "$risingCount/${displayedStocks.size} ↑",
                                    style = TelemetryMonoMicro.copy(fontSize = 9.sp, letterSpacing = 0.2.sp),
                                    color = pal.accentPrimaryInk,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    val primaryIdx = marketIndices.firstOrNull()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .luminousGlassCard(cornerRadius = 22.dp)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = primaryIdx?.title ?: "KOSPI INDEX",
                            style = TelemetryMonoMicro.copy(fontSize = 9.sp),
                            color = pal.textSub
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = primaryIdx?.let { "%+.2f%%".format(it.changeRate) } ?: "+1.71%",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                color = if ((primaryIdx?.changeRate ?: 1.0) >= 0) pal.positive else pal.negative
                            )
                            Text(
                                text = "LIVE",
                                style = TelemetryMonoMicro.copy(fontSize = 9.sp),
                                color = pal.accentPrimary
                            )
                        }
                    }
                }

                // 5. Drawing-Animated Group (Folder) Selector Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .luminousGlassCard(cornerRadius = 20.dp, highlightBorder = groupDrawerOpen)
                            .clickable {
                                groupDrawerOpen = !groupDrawerOpen
                                if (groupDrawerOpen) groupAnimKey++
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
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
                                tint = activeGroup?.let { Color(it.colorHex.toInt()) } ?: pal.accentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeGroup?.name ?: "전체 종목",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = pal.textMain
                            )
                            Surface(
                                shape = CircleShape,
                                color = pal.accentPrimary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${displayedStocks.size}종목",
                                    style = TelemetryMonoMicro.copy(fontSize = 9.5.sp, letterSpacing = 0.2.sp),
                                    color = pal.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "그룹 선택",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = pal.textSub
                            )
                            Icon(
                                imageVector = if (groupDrawerOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = pal.accentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Drawing-Animated Group Expansion Panel
                    AnimatedVisibility(
                        visible = groupDrawerOpen,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DrawingBranchConnector(
                                triggerKey = groupAnimKey,
                                accentColor = pal.accentPrimary,
                                originXFraction = 0.5f
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .luminousGlassCard(cornerRadius = 22.dp, highlightBorder = true)
                                    .padding(14.dp)
                                    .testTag("home_group_drawer"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "관심 그룹(폴더)",
                                        style = TelemetryMonoMicro.copy(fontSize = 10.sp),
                                        color = pal.accentPrimary
                                    )
                                    Surface(
                                        onClick = { showGroupManagerSheet = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = pal.accentPrimary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, pal.accentPrimary.copy(alpha = 0.55f)),
                                        modifier = Modifier.testTag("open_group_manager_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = null,
                                                tint = pal.accentPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "그룹 관리 · 삭제",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = pal.accentPrimary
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
                                        dotColor = pal.accentPrimary,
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
                                            .defaultMinSize(minHeight = 38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.42f))
                                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        BasicTextField(
                                            value = quickNewGroupName,
                                            onValueChange = { quickNewGroupName = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = pal.textMain, fontSize = 12.sp),
                                            cursorBrush = SolidColor(pal.accentPrimary),
                                            modifier = Modifier.fillMaxWidth(),
                                            decorationBox = { inner ->
                                                if (quickNewGroupName.isEmpty()) {
                                                    Text("새 관심 그룹(폴더) 이름...", fontSize = 11.5.sp, color = pal.textMuted)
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
                                        shape = RoundedCornerShape(12.dp),
                                        color = pal.accentPrimary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                                fontWeight = FontWeight.ExtraBold,
                                                color = pal.accentPrimaryInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Treemap Area Controls + Squarified Treemap inside Luminous Glass Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .luminousGlassCard(cornerRadius = 24.dp)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.12f)
                                    )
                                ) {
                                    Text(
                                        text = m.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (selected) pal.accentPrimaryInk else pal.textSub,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "타일 탭 → 차트",
                            style = TelemetryMonoMicro.copy(fontSize = 9.sp, letterSpacing = 0.3.sp),
                            color = pal.accentPrimary
                        )
                    }

                    SquarifiedTreemapView(
                        stocks = displayedStocks,
                        favoriteSymbols = allGroupedSymbols,
                        sizeMetric = sizeMetric,
                        onSelectStock = onSelectStock,
                        modifier = Modifier.height(290.dp)
                    )
                }

                // 7. Donut Portfolio Card (with '추가정보' trigger)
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

                // 8. Drawing-Animated Extra Info: Asset Return % History (일/주/월/년 · 그룹별/종목별)
                AnimatedVisibility(
                    visible = extraInfoOpen,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DrawingBranchConnector(
                            triggerKey = extraInfoAnimKey,
                            accentColor = pal.accentPrimary,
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

                // Clear the Floating Luminous Glass Bottom Dock cleanly
                Spacer(modifier = Modifier.height(92.dp))
            }
        }

        // Full Group Management & Delete Sheet
        DrawingRevealBottomSheet(
            visible = showGroupManagerSheet,
            title = "관심 그룹 관리 · 삭제",
            subtitle = "그룹 추가 · 이름 수정 · 색상 변경 · 순서 · 구성 종목 · 삭제",
            accentColor = pal.accentPrimary,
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
        shape = RoundedCornerShape(12.dp),
        color = if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(
            1.dp,
            if (selected) pal.accentPrimary else Color.White.copy(alpha = 0.14f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (selected) pal.accentPrimaryInk else dotColor)
            )
            Text(
                text = name,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) pal.accentPrimaryInk else pal.textMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$count",
                style = TabularRateBadge.copy(fontSize = 10.sp),
                color = if (selected) pal.accentPrimaryInk.copy(alpha = 0.8f) else pal.textSub
            )
        }
    }
}
