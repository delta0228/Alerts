package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AgentGenerationState
import com.example.data.StockDataManager
import com.example.engine.AttachedModulePipeline
import com.example.engine.BacktestConfig
import com.example.engine.BacktestEngine
import com.example.engine.BacktestResult
import com.example.engine.BacktestTrade
import com.example.engine.BuiltInConditionModules
import com.example.engine.EquityPoint
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.StrategyPreset
import com.example.engine.TradeSide
import com.example.model.AlertRule
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.RuleScope
import com.example.model.RuleType
import com.example.model.Stock
import com.example.ui.components.ClayCanvasBox
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayChip
import com.example.ui.components.ClayIconSphere
import com.example.ui.components.ClayPillButton
import com.example.ui.components.ModularStrategyBuilderCard
import com.example.ui.components.RuleConditionBlueprintCanvas
import com.example.ui.components.WinRateDonutGaugeCanvas
import com.example.ui.components.clayPill
import com.example.ui.components.clayRecessed
import com.example.ui.components.claySurface
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.IndicatorMA20
import com.example.ui.theme.IndicatorMA5
import com.example.ui.theme.IndicatorRSI
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.StockBlue
import com.example.ui.theme.StockRed
import com.example.ui.theme.TabularPriceLarge
import com.example.ui.theme.TabularPriceMedium
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacktestScreen(
    stocks: List<Stock>,
    dataManager: StockDataManager,
    initialStock: Stock? = null,
    initialRuleType: RuleType? = null,
    initialSide: TradeSide = TradeSide.LONG,
    initialTakeProfitPct: Double? = null,
    initialStopLossPct: Double? = null,
    initialMaxHoldBars: Int? = null,
    availableModules: List<ModularConditionSpec> = BuiltInConditionModules.ALL,
    attachedModuleIds: List<String> = listOf(BuiltInConditionModules.RSI_30_MODULE.id),
    pipelineCombinator: LogicalCombinator = LogicalCombinator.AND,
    agentState: AgentGenerationState = AgentGenerationState.Idle,
    onToggleModuleAttached: (String) -> Unit = {},
    onSelectExclusiveModule: (String) -> Unit = {},
    onSetPipelineCombinator: (LogicalCombinator) -> Unit = {},
    onSaveCustomModule: (ModularConditionSpec) -> Unit = {},
    onDeleteCustomModule: (String) -> Unit = {},
    onGenerateModuleWithAgent: (String) -> Unit = {},
    onClearAgentState: () -> Unit = {},
    onSaveRule: (AlertRule) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    var selectedStock by remember {
        mutableStateOf(
            initialStock ?: stocks.firstOrNull() ?: Stock(
                "005930", "삼성전자", MarketType.KOSPI,
                74800.0, 1200.0, 1.63, 73900.0, 75200.0, 73800.0, 73600.0, 14230500, 1060000000000L
            )
        )
    }

    var selectedTimeframe by remember { mutableStateOf(ChartTimeframe.DAILY) }
    var lookbackYears by remember { mutableIntStateOf(3) }
    var selectedSide by remember(initialSide) { mutableStateOf(initialSide) }
    var selectedRuleType by remember { mutableStateOf(initialRuleType ?: RuleType.RSI_OVERSOLD) }
    var param1 by remember { mutableIntStateOf(5) }
    var param2 by remember { mutableIntStateOf(20) }
    var thresholdValue by remember { mutableDoubleStateOf(30.0) }

    var takeProfitPct by remember(initialTakeProfitPct) { mutableDoubleStateOf(initialTakeProfitPct ?: 4.0) }
    var stopLossPct by remember(initialStopLossPct) { mutableDoubleStateOf(initialStopLossPct ?: 2.0) }
    var maxHoldBars by remember(initialMaxHoldBars) { mutableIntStateOf(initialMaxHoldBars ?: 20) }
    var exitOnOpposite by remember { mutableStateOf(true) }
    val initialCapital by remember { mutableDoubleStateOf(10_000_000.0) }

    var isConfigExpanded by remember { mutableStateOf(false) }
    var selectedPresetId by remember { mutableStateOf<String?>("rsi_oversold_bounce") }
    var useModularPipeline by remember { mutableStateOf(true) }
    var backtestResult by remember { mutableStateOf<BacktestResult?>(null) }
    var isRunning by remember { mutableStateOf(false) }

    val attachedModules = remember(availableModules, attachedModuleIds) {
        attachedModuleIds.mapNotNull { id -> availableModules.find { it.id == id } }
            .ifEmpty { listOf(BuiltInConditionModules.RSI_30_MODULE) }
    }
    val activePipeline = remember(attachedModules, pipelineCombinator) {
        AttachedModulePipeline(modules = attachedModules, combinator = pipelineCombinator)
    }

    LaunchedEffect(stocks) {
        val updated = stocks.find { it.symbol == selectedStock.symbol }
        if (updated != null && updated.currentPrice > 0.0 && updated != selectedStock) {
            selectedStock = updated
        }
    }

    LaunchedEffect(initialRuleType) {
        if (initialRuleType != null) {
            val mappedModuleId = when (initialRuleType) {
                RuleType.RSI_OVERSOLD -> BuiltInConditionModules.RSI_30_MODULE.id
                RuleType.MA_GOLDEN_CROSS -> BuiltInConditionModules.MA_GOLDEN_CROSS_MODULE.id
                RuleType.BOLLINGER_LOWER_TOUCH -> BuiltInConditionModules.BOLLINGER_LOWER_MODULE.id
                RuleType.VOLUME_SURGE -> BuiltInConditionModules.VOLUME_SURGE_MODULE.id
                RuleType.CHANGE_RATE_PLUNGE -> BuiltInConditionModules.PLUNGE_DIP_MODULE.id
                else -> null
            }
            if (mappedModuleId != null) {
                onSelectExclusiveModule(mappedModuleId)
                useModularPipeline = true
            } else {
                useModularPipeline = false
            }
        }
    }

    fun executeBacktest(userTriggered: Boolean = false) {
        val effectiveRule = if (useModularPipeline) {
            attachedModules.firstOrNull()?.linkedRuleType ?: selectedRuleType
        } else {
            selectedRuleType
        }
        val config = BacktestConfig(
            symbol = selectedStock.symbol,
            timeframe = selectedTimeframe,
            lookbackYears = lookbackYears,
            side = selectedSide,
            ruleType = effectiveRule,
            thresholdValue = thresholdValue,
            param1 = param1,
            param2 = param2,
            initialCapital = initialCapital,
            takeProfitPct = takeProfitPct,
            stopLossPct = stopLossPct,
            maxHoldBars = maxHoldBars,
            exitOnOppositeSignal = exitOnOpposite,
            feeRatePct = 0.015
        )
        val runStock = selectedStock
        val runTimeframe = selectedTimeframe
        val runYears = lookbackYears
        val runModular = useModularPipeline
        val runPipeline = activePipeline
        coroutineScope.launch {
            isRunning = true
            try {
                val candles = dataManager.ensureCandlesLoaded(
                    symbol = runStock.symbol,
                    timeframe = runTimeframe,
                    lookbackYears = runYears
                )
                if (candles.isEmpty()) {
                    if (userTriggered) {
                        snackbarHostState.showSnackbar(
                            message = "${runStock.name} (${runTimeframe.label}) 차트 데이터를 불러오지 못했습니다.",
                            duration = SnackbarDuration.Short
                        )
                    }
                    return@launch
                }

                val computed = withContext(Dispatchers.Default) {
                    if (runModular) {
                        BacktestEngine.runBacktest(runStock, candles, config, module = runPipeline)
                    } else {
                        BacktestEngine.runBacktest(runStock, candles, config)
                    }
                }
                backtestResult = computed

                if (userTriggered) {
                    val feedback = when {
                        candles.size < 25 -> "${runTimeframe.label} 캔들이 부족합니다 (${candles.size}봉 / 최소 25봉 필요). 다른 주기를 선택해 주세요."
                        computed.totalTrades == 0 -> "시뮬레이션 완료 (${computed.strategyLabel}) · 조건 충족 매매 0회 (기준값·주기를 조정해 보세요)"
                        else -> "시뮬레이션 완료 (${computed.strategyLabel}) · ${computed.totalTrades}회 매매, 수익률 %+.2f%%".format(computed.totalReturnPct)
                    }
                    launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = feedback,
                            duration = SnackbarDuration.Short
                        )
                    }
                    val targetScroll = (scrollState.value + 520).coerceAtMost(scrollState.maxValue)
                    scrollState.animateScrollTo(targetScroll)
                }
            } finally {
                isRunning = false
            }
        }
    }

    LaunchedEffect(agentState) {
        if (agentState is AgentGenerationState.Success) {
            useModularPipeline = true
            takeProfitPct = agentState.module.recommendedTakeProfitPct
            stopLossPct = agentState.module.recommendedStopLossPct
            maxHoldBars = agentState.module.recommendedMaxHoldBars
            exitOnOpposite = agentState.module.exitOnOppositeSignal
            selectedPresetId = null
            executeBacktest()
        }
    }

    LaunchedEffect(selectedStock.symbol, selectedTimeframe, lookbackYears, selectedSide, attachedModuleIds, pipelineCombinator, useModularPipeline) {
        executeBacktest()
    }

    ClayCanvasBox(modifier = modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "전략 백테스트 시뮬레이터",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            val periodLabel = when (selectedTimeframe) {
                                ChartTimeframe.M1 -> "최근 5일"
                                ChartTimeframe.M5, ChartTimeframe.M15 -> "최근 1개월"
                                ChartTimeframe.H1 -> "최근 ${lookbackYears.coerceAtMost(2)}년"
                                else -> "최근 ${lookbackYears}년"
                            }
                            Text(
                                text = "${selectedStock.name} (${selectedStock.symbol}) • ${selectedTimeframe.label} • $periodLabel • ${selectedSide.shortLabel}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedSide == TradeSide.SHORT) NeonRed else BrandSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(42.dp)
                                .claySurface(cornerRadius = 15.dp, baseColor = ClaySurface, elevation = 4.dp)
                        ) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("backtest_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "뒤로가기",
                                    tint = TextPrimary
                                )
                            }
                        }
                    },
                    actions = {
                        Box(
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(42.dp)
                                .claySurface(cornerRadius = 15.dp, baseColor = ClaySky, elevation = 4.dp)
                        ) {
                            IconButton(
                                onClick = { if (!isRunning) executeBacktest(userTriggered = true) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("backtest_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "다시 실행",
                                    tint = BrandPrimary
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ClayCanvas
                    )
                )
            },
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        containerColor = Color(0xFF1E293B),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Preset Strategies Carousel
                PresetStrategySection(
                    selectedPresetId = selectedPresetId,
                    onSelectPreset = { preset ->
                        selectedPresetId = preset.id
                        selectedRuleType = preset.ruleType
                        param1 = preset.param1
                        param2 = preset.param2
                        thresholdValue = preset.thresholdValue
                        takeProfitPct = preset.takeProfitPct
                        stopLossPct = preset.stopLossPct
                        maxHoldBars = preset.maxHoldBars
                        exitOnOpposite = preset.exitOnOpposite
                        useModularPipeline = true
                        val presetModuleId = when (preset.id) {
                            "rsi_oversold_bounce" -> BuiltInConditionModules.RSI_30_MODULE.id
                            "ma_golden_cross" -> BuiltInConditionModules.MA_GOLDEN_CROSS_MODULE.id
                            "bollinger_lower_reversal" -> BuiltInConditionModules.BOLLINGER_LOWER_MODULE.id
                            "volume_surge_breakout" -> BuiltInConditionModules.VOLUME_SURGE_MODULE.id
                            "plunge_dip_buying" -> BuiltInConditionModules.PLUNGE_DIP_MODULE.id
                            else -> BuiltInConditionModules.RSI_30_MODULE.id
                        }
                        onSelectExclusiveModule(presetModuleId)
                        executeBacktest()
                    }
                )

                // 1.5 Modular Strategy Pipeline + AI Agent Generator Card
                ModularStrategyBuilderCard(
                    availableModules = availableModules,
                    attachedModules = attachedModules,
                    pipeline = activePipeline,
                    pipelineCombinator = pipelineCombinator,
                    agentState = agentState,
                    onToggleModuleAttached = { moduleId ->
                        useModularPipeline = true
                        selectedPresetId = null
                        onToggleModuleAttached(moduleId)
                    },
                    onSelectExclusiveModule = { spec ->
                        useModularPipeline = true
                        selectedPresetId = null
                        onSelectExclusiveModule(spec.id)
                    },
                    onSetPipelineCombinator = { comb ->
                        useModularPipeline = true
                        onSetPipelineCombinator(comb)
                    },
                    onSaveCustomModule = { spec ->
                        useModularPipeline = true
                        selectedPresetId = null
                        onSaveCustomModule(spec)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = "'${spec.name}' 모듈이 백테스트 파이프라인에 부착되었습니다.",
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onDeleteCustomModule = onDeleteCustomModule,
                    onGenerateWithAgent = onGenerateModuleWithAgent,
                    onClearAgentState = onClearAgentState
                )

                // 2. Configuration & Drawing UX Preview Card
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    baseColor = ClaySurface,
                    elevation = 7.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { isConfigExpanded = !isConfigExpanded }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClayIconSphere(color = BrandPrimary, size = 34.dp) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "백테스트 조건 및 리스크 설정",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "종목 · 주기 · 기간(${lookbackYears}년) · 진입 시그널 · 익절/손절",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }
                        Icon(
                            imageVector = if (isConfigExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "설정 펼치기/접기",
                            tint = TextSecondary
                        )
                    }

                    AnimatedVisibility(
                        visible = isConfigExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Target Stock Chips
                            Column {
                                Text(
                                    text = "감시 대상 종목",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    stocks.take(8).forEach { stock ->
                                        val isSelected = stock.symbol == selectedStock.symbol
                                        ClayChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedStock = stock
                                                selectedPresetId = null
                                            },
                                            selectedColor = BrandPrimary,
                                            unselectedColor = ClaySurfaceBright,
                                            cornerRadius = 14.dp,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = stock.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (stock.market == MarketType.US) "$${stock.currentPrice}" else "${stock.currentPrice.toInt()}원",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) Color.White.copy(alpha = 0.85f) else if (stock.isRising) StockRed else StockBlue
                                            )
                                        }
                                    }
                                }
                            }

                            // Timeframe Selection
                            Column {
                                Text(
                                    text = "차트 주기 (Timeframe)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChartTimeframe.values().forEach { tf ->
                                        val isSelected = tf == selectedTimeframe
                                        ClayChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedTimeframe = tf
                                                selectedPresetId = null
                                            },
                                            selectedColor = BrandPrimary,
                                            unselectedColor = ClaySurfaceBright,
                                            cornerRadius = 13.dp,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = tf.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            // Backtest Period Selection (1 ~ 20 Years)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "백테스트 기간 (1~20년)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clayPill(
                                                color = BrandPrimary,
                                                cornerRadius = 10.dp,
                                                elevation = 2.dp
                                            )
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "최근 ${lookbackYears}년",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Slider(
                                    value = lookbackYears.toFloat(),
                                    onValueChange = { raw ->
                                        val newYears = kotlin.math.round(raw).toInt().coerceIn(1, 20)
                                        if (newYears != lookbackYears) {
                                            lookbackYears = newYears
                                        }
                                        if (selectedTimeframe == ChartTimeframe.M1 ||
                                            selectedTimeframe == ChartTimeframe.M5 ||
                                            selectedTimeframe == ChartTimeframe.M15
                                        ) {
                                            selectedTimeframe = ChartTimeframe.DAILY
                                        }
                                    },
                                    valueRange = 1f..20f,
                                    steps = 18,
                                    modifier = Modifier.testTag("backtest_years_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = BrandPrimary,
                                        activeTrackColor = BrandPrimary,
                                        inactiveTrackColor = ClaySurfaceBright
                                    )
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(1, 3, 5, 10, 15, 20).forEach { yr ->
                                        val isSelected = lookbackYears == yr
                                        ClayChip(
                                            selected = isSelected,
                                            onClick = {
                                                lookbackYears = yr
                                                if (selectedTimeframe == ChartTimeframe.M1 ||
                                                    selectedTimeframe == ChartTimeframe.M5 ||
                                                    selectedTimeframe == ChartTimeframe.M15
                                                ) {
                                                    selectedTimeframe = ChartTimeframe.DAILY
                                                }
                                            },
                                            selectedColor = BrandPrimary,
                                            unselectedColor = ClaySurfaceBright,
                                            cornerRadius = 11.dp,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            modifier = Modifier.testTag("backtest_year_chip_$yr")
                                        ) {
                                            Text(
                                                text = "${yr}년",
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                val rangeHint = when (selectedTimeframe) {
                                    ChartTimeframe.M1 -> "1분봉은 데이터 제공 한계로 최근 5일만 지원됩니다. 연수 변경 시 일봉으로 자동 전환됩니다."
                                    ChartTimeframe.M5, ChartTimeframe.M15 -> "분봉은 데이터 제공 한계로 최근 1개월만 지원됩니다. 연수 변경 시 일봉으로 자동 전환됩니다."
                                    ChartTimeframe.H1 -> "1시간봉은 최대 2년까지 지원됩니다. 3년 이상은 일봉/주봉/월봉을 권장합니다."
                                    else -> "상장 기간이 짧은 종목은 가능한 최대 과거 구간부터 시뮬레이션됩니다."
                                }
                                Text(
                                    text = rangeHint,
                                    fontSize = 10.sp,
                                    color = TextMuted,
                                    lineHeight = 14.sp
                                )
                            }

                            // Position Side Selector (LONG / SHORT)
                            Column {
                                Text(
                                    text = "포지션 방향 (Position Side)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ClayChip(
                                        selected = selectedSide == TradeSide.LONG,
                                        onClick = { selectedSide = TradeSide.LONG },
                                        selectedColor = NeonGreen,
                                        unselectedColor = ClaySurfaceBright,
                                        cornerRadius = 11.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("backtest_side_long")
                                    ) {
                                        Text(
                                            text = "▲ 롱 (매수)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    ClayChip(
                                        selected = selectedSide == TradeSide.SHORT,
                                        onClick = { selectedSide = TradeSide.SHORT },
                                        selectedColor = NeonRed,
                                        unselectedColor = ClaySurfaceBright,
                                        cornerRadius = 11.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("backtest_side_short")
                                    ) {
                                        Text(
                                            text = "▼ 숏 (공매도/인버스)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = ClayBorder)

                            // Strategy Entry Rule Selector
                            Column {
                                Text(
                                    text = "진입 전략 (Entry Strategy)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val strategies = listOf(
                                    RuleType.MA_GOLDEN_CROSS to "5/20일 골든크로스",
                                    RuleType.RSI_OVERSOLD to "RSI 30 이하 과매도",
                                    RuleType.BOLLINGER_LOWER_TOUCH to "볼린저 밴드 하단 터치",
                                    RuleType.VOLUME_SURGE to "거래량 2배 폭증",
                                    RuleType.CHANGE_RATE_PLUNGE to "단기 -2.5% 급락 반등"
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    strategies.forEach { (type, label) ->
                                        val isSelected = selectedRuleType == type
                                        ClayChip(
                                            selected = !useModularPipeline && selectedRuleType == type,
                                            onClick = {
                                                selectedRuleType = type
                                                selectedPresetId = null
                                                useModularPipeline = false
                                            },
                                            selectedColor = BrandSecondary,
                                            unselectedColor = ClaySurfaceBright,
                                            cornerRadius = 14.dp,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            // Drawing UX Live Strategy Blueprint
                            RuleConditionBlueprintCanvas(
                                ruleType = selectedRuleType,
                                thresholdValue = thresholdValue,
                                param1 = param1,
                                param2 = param2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            )

                            // Dynamic Parameters
                            when (selectedRuleType) {
                                RuleType.MA_GOLDEN_CROSS, RuleType.MA_DEAD_CROSS -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "단기 이평: ${param1}일선",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IndicatorMA5
                                            )
                                            Slider(
                                                value = param1.toFloat(),
                                                onValueChange = { param1 = it.toInt(); selectedPresetId = null; useModularPipeline = false },
                                                valueRange = 3f..20f,
                                                steps = 17,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = IndicatorMA5,
                                                    activeTrackColor = IndicatorMA5,
                                                    inactiveTrackColor = ClaySurfaceBright
                                                )
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "장기 이평: ${param2}일선",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = IndicatorMA20
                                            )
                                            Slider(
                                                value = param2.toFloat(),
                                                onValueChange = { param2 = it.toInt(); selectedPresetId = null; useModularPipeline = false },
                                                valueRange = 10f..60f,
                                                steps = 50,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = IndicatorMA20,
                                                    activeTrackColor = IndicatorMA20,
                                                    inactiveTrackColor = ClaySurfaceBright
                                                )
                                            )
                                        }
                                    }
                                }

                                RuleType.RSI_OVERSOLD, RuleType.RSI_OVERBOUGHT -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "RSI 기준값: ${thresholdValue.toInt()}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IndicatorRSI
                                        )
                                        Slider(
                                            value = thresholdValue.toFloat(),
                                            onValueChange = { thresholdValue = it.toDouble(); selectedPresetId = null; useModularPipeline = false },
                                            valueRange = 15f..85f,
                                            steps = 70,
                                            colors = SliderDefaults.colors(
                                                thumbColor = IndicatorRSI,
                                                activeTrackColor = IndicatorRSI,
                                                inactiveTrackColor = ClaySurfaceBright
                                            )
                                        )
                                    }
                                }

                                RuleType.VOLUME_SURGE -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "평균 대비 거래량 배수: %.1f배".format(thresholdValue),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentGold
                                        )
                                        Slider(
                                            value = thresholdValue.toFloat(),
                                            onValueChange = { thresholdValue = it.toDouble(); selectedPresetId = null; useModularPipeline = false },
                                            valueRange = 1.2f..5.0f,
                                            steps = 38,
                                            colors = SliderDefaults.colors(
                                                thumbColor = AccentGold,
                                                activeTrackColor = AccentGold,
                                                inactiveTrackColor = ClaySurfaceBright
                                            )
                                        )
                                    }
                                }

                                RuleType.CHANGE_RATE_PLUNGE, RuleType.CHANGE_RATE_SURGE -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "등락률 기준값: %.1f%%".format(thresholdValue),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StockRed
                                        )
                                        Slider(
                                            value = thresholdValue.toFloat(),
                                            onValueChange = { thresholdValue = it.toDouble(); selectedPresetId = null; useModularPipeline = false },
                                            valueRange = 1.0f..10.0f,
                                            steps = 90,
                                            colors = SliderDefaults.colors(
                                                thumbColor = StockRed,
                                                activeTrackColor = StockRed,
                                                inactiveTrackColor = ClaySurfaceBright
                                            )
                                        )
                                    }
                                }

                                else -> {}
                            }

                            HorizontalDivider(color = ClayBorder)

                            // Risk Management (Take Profit / Stop Loss)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "리스크 관리 및 청산 조건 (Risk & Exit)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clayRecessed(cornerRadius = 16.dp, baseColor = ClayCoral.copy(alpha = 0.55f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("익절 목표", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StockRed)
                                            Text("+%.1f%%".format(takeProfitPct), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StockRed)
                                        }
                                        Slider(
                                            value = takeProfitPct.toFloat(),
                                            onValueChange = { takeProfitPct = it.toDouble(); selectedPresetId = null },
                                            valueRange = 1.0f..15.0f,
                                            steps = 28,
                                            colors = SliderDefaults.colors(
                                                thumbColor = StockRed,
                                                activeTrackColor = StockRed,
                                                inactiveTrackColor = ClaySurfaceBright
                                            )
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySky.copy(alpha = 0.65f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("손절 한도", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StockBlue)
                                            Text("-%.1f%%".format(stopLossPct), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StockBlue)
                                        }
                                        Slider(
                                            value = stopLossPct.toFloat(),
                                            onValueChange = { stopLossPct = it.toDouble(); selectedPresetId = null },
                                            valueRange = 0.5f..10.0f,
                                            steps = 19,
                                            colors = SliderDefaults.colors(
                                                thumbColor = StockBlue,
                                                activeTrackColor = StockBlue,
                                                inactiveTrackColor = ClaySurfaceBright
                                            )
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "반대 신호 발생 시 즉시 청산",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "데드크로스 또는 과매수 도달 시 포지션 종료",
                                            fontSize = 11.sp,
                                            color = TextMuted
                                        )
                                    }
                                    Switch(
                                        checked = exitOnOpposite,
                                        onCheckedChange = { exitOnOpposite = it; selectedPresetId = null },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = BrandPrimary,
                                            uncheckedThumbColor = TextMuted,
                                            uncheckedTrackColor = ClaySurfaceBright
                                        )
                                    )
                                }
                            }

                            // Run Button
                            ClayPillButton(
                                onClick = { if (!isRunning) executeBacktest(userTriggered = true) },
                                containerColor = if (isRunning) BrandPrimary.copy(alpha = 0.7f) else BrandPrimary,
                                contentColor = Color.White,
                                cornerRadius = 18.dp,
                                elevation = 6.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("run_backtest_button")
                            ) {
                                if (isRunning) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "시뮬레이션 계산 중...",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "백테스트 시뮬레이션 실행",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Backtest Results Section
                backtestResult?.let { result ->
                    BacktestResultDashboard(
                        result = result,
                        onDeployAlert = {
                            val alertRule = AlertRule(
                                name = "[백테스트 검증] ${result.stock.name} ${result.config.ruleType.title}",
                                scope = RuleScope.SPECIFIC,
                                targetSymbol = result.stock.symbol,
                                targetSymbolName = result.stock.name,
                                timeframe = result.config.timeframe,
                                ruleType = result.config.ruleType,
                                thresholdValue = result.config.thresholdValue,
                                param1 = result.config.param1,
                                param2 = result.config.param2,
                                cooldownMinutes = 15
                            )
                            onSaveRule(alertRule)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "전략이 실시간 알림 규칙으로 성공적으로 등록되었습니다!",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PresetStrategySection(
    selectedPresetId: String?,
    onSelectPreset: (StrategyPreset) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClayIconSphere(color = NeonAmber, size = 26.dp) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "인기 퀀트 전략 프리셋",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clayRecessed(cornerRadius = 10.dp, baseColor = ClaySurfaceRecessed)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "원클릭 적용",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BacktestEngine.PRESET_STRATEGIES.forEach { preset ->
                val isSelected = preset.id == selectedPresetId
                ClayCard(
                    modifier = Modifier.width(226.dp),
                    cornerRadius = 20.dp,
                    baseColor = if (isSelected) ClaySky else ClaySurface,
                    elevation = if (isSelected) 8.dp else 5.dp,
                    accentBorder = if (isSelected) BrandPrimary else null,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onSelectPreset(preset) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = preset.iconEmoji, fontSize = 16.sp)
                        Text(
                            text = preset.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) BrandPrimary else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = preset.description,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        lineHeight = 15.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BacktestResultDashboard(
    result: BacktestResult,
    onDeployAlert: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Main Performance Card with Drawing UX Win-Rate Donut Gauge
        val isPositive = result.totalReturnPct >= 0
        ClayCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            baseColor = ClaySurface,
            elevation = 8.dp,
            accentBorder = if (isPositive) StockRed.copy(alpha = 0.25f) else StockBlue.copy(alpha = 0.25f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "시뮬레이션 분석 결과",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    Text(
                        text = "[${result.config.side.shortLabel}] 적용 모듈: ${result.strategyLabel}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (result.config.side == TradeSide.SHORT) NeonRed else BrandSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (result.candles.isNotEmpty()) {
                        val periodFmt = remember(result.config.timeframe) {
                            SimpleDateFormat(
                                if (result.config.timeframe.minutes >= 1440) "yyyy.MM.dd" else "MM.dd HH:mm",
                                Locale.getDefault()
                            )
                        }
                        val startStr = periodFmt.format(result.candles.first().candle.timestamp)
                        val endStr = periodFmt.format(result.candles.last().candle.timestamp)
                        Text(
                            text = "구간: $startStr ~ $endStr (${result.candles.size}봉)",
                            fontSize = 10.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${if (isPositive) "+" else ""}%.2f%%".format(result.totalReturnPct),
                        style = TabularPriceLarge.copy(fontSize = 28.sp),
                        color = if (isPositive) StockRed else StockBlue
                    )
                    Text(
                        text = "단순보유 대비 (%+.2f%%)".format(result.benchmarkReturnPct),
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clayPill(
                                color = if (result.totalProfit >= 0) ClayCoral else ClaySky,
                                cornerRadius = 12.dp,
                                elevation = 2.dp
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (result.stock.market == MarketType.US) {
                                "${if (result.totalProfit >= 0) "+" else ""}$%,.2f".format(result.totalProfit)
                            } else {
                                "${if (result.totalProfit >= 0) "+" else ""}%,.0f원".format(result.totalProfit)
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (result.totalProfit >= 0) StockRed else StockBlue
                        )
                    }
                }

                // Drawing UX: Win Rate Donut Gauge
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clayRecessed(cornerRadius = 44.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.55f))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    WinRateDonutGaugeCanvas(
                        winRatePct = result.winRatePct,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%.0f%%".format(result.winRatePct),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (result.winRatePct >= 50.0) NeonGreen else StockBlue
                        )
                        Text(
                            text = "승률",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // KPI Grid (2x2 recessed clay tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    title = "승률 (Win Rate)",
                    value = "%.1f%%".format(result.winRatePct),
                    subtitle = "${result.winningTrades}승 ${result.losingTrades}패",
                    valueColor = if (result.winRatePct >= 50.0) AccentGreen else StockBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    title = "최대 낙폭 (MDD)",
                    value = "-%.1f%%".format(result.maxDrawdownPct),
                    subtitle = "자본 보존력",
                    valueColor = if (result.maxDrawdownPct <= 3.0) AccentGreen else StockRed,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox(
                    title = "수익 팩터 (PF)",
                    value = "%.2f".format(result.profitFactor),
                    subtitle = "총이익 / 총손실",
                    valueColor = if (result.profitFactor >= 1.5) AccentGold else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    title = "총 매매 횟수",
                    value = "${result.totalTrades}회",
                    subtitle = "평균 %.1f봉 보유".format(result.avgHoldingBars),
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Deploy Strategy Button
            ClayPillButton(
                onClick = onDeployAlert,
                containerColor = ClayLavender,
                contentColor = BrandSecondary,
                cornerRadius = 16.dp,
                elevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("deploy_alert_from_backtest_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddAlert,
                    contentDescription = null,
                    tint = BrandSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "이 검증된 전략으로 실시간 알림 등록",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandSecondary
                )
            }
        }

        // Equity Curve Chart Card
        ClayCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            baseColor = ClaySurface,
            elevation = 7.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "누적 자산 성장 곡선",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(BrandPrimary, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("전략 자산", fontSize = 11.sp, color = TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(TextMuted, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("초기 자본", fontSize = 11.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.65f))
                    .padding(12.dp)
            ) {
                EquityCurveCanvas(
                    equityCurve = result.equityCurve,
                    initialCapital = result.initialCapital,
                    trades = result.trades,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            }
        }

        // Trade-by-Trade Logs
        ClayCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            baseColor = ClaySurface,
            elevation = 7.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "매매 실행 내역 (${result.trades.size}건)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Box(
                    modifier = Modifier
                        .clayRecessed(cornerRadius = 10.dp, baseColor = ClaySurfaceRecessed)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "수수료 0.015% 반영",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (result.trades.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "설정된 기간 내 매매 시그널이 발생하지 않았습니다.\n진입 조건이나 기준값을 완화해 보세요.",
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                var showAllTrades by remember(result) { mutableStateOf(false) }
                val isDailyOrHigher = result.config.timeframe.minutes >= 1440
                val dateFormat = remember(isDailyOrHigher) {
                    SimpleDateFormat(if (isDailyOrHigher) "yyyy.MM.dd" else "MM.dd HH:mm", Locale.getDefault())
                }
                val reversedTrades = remember(result.trades) { result.trades.reversed() }
                val visibleTrades = if (showAllTrades || reversedTrades.size <= 50) {
                    reversedTrades
                } else {
                    reversedTrades.take(50)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visibleTrades.forEach { trade ->
                        TradeLogRow(
                            trade = trade,
                            isUS = result.stock.market == MarketType.US,
                            dateFormat = dateFormat
                        )
                    }
                    if (reversedTrades.size > 50) {
                        ClayPillButton(
                            onClick = { showAllTrades = !showAllTrades },
                            containerColor = ClaySurfaceBright,
                            contentColor = BrandPrimary,
                            cornerRadius = 14.dp,
                            elevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (showAllTrades) {
                                    "최근 50건만 보기"
                                } else {
                                    "전체 ${reversedTrades.size}건 모두 보기"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.72f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        Text(
            text = value,
            style = TabularPriceMedium.copy(fontSize = 18.sp),
            color = valueColor
        )
        Text(text = subtitle, fontSize = 10.sp, color = TextMuted)
    }
}

@Composable
private fun EquityCurveCanvas(
    equityCurve: List<EquityPoint>,
    initialCapital: Double,
    trades: List<BacktestTrade>,
    modifier: Modifier = Modifier
) {
    if (equityCurve.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("데이터 없음", fontSize = 12.sp, color = TextMuted)
        }
        return
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val minEquity = minOf(initialCapital * 0.98, equityCurve.minOfOrNull { it.equity } ?: initialCapital)
        val maxEquity = maxOf(initialCapital * 1.02, equityCurve.maxOfOrNull { it.equity } ?: initialCapital)
        val range = (maxEquity - minEquity).coerceAtLeast(1.0)

        // Baseline (Initial Capital) Y coordinate
        val baselineY = height - (((initialCapital - minEquity) / range) * height).toFloat()

        // Draw Baseline dotted line
        drawLine(
            color = TextMuted.copy(alpha = 0.45f),
            start = Offset(0f, baselineY),
            end = Offset(width, baselineY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        val linePath = Path()
        val fillPath = Path()
        val totalPts = equityCurve.size
        val stepX = width / (totalPts - 1).coerceAtLeast(1)
        val drawStride = (totalPts / 300).coerceAtLeast(1)

        var firstPoint = true
        for (index in 0 until totalPts step drawStride) {
            val pt = equityCurve[index]
            val x = index * stepX
            val y = height - (((pt.equity - minEquity) / range) * height).toFloat()

            if (firstPoint) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, height)
                fillPath.lineTo(x, y)
                firstPoint = false
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        if ((totalPts - 1) % drawStride != 0 && totalPts > 1) {
            val lastPt = equityCurve.last()
            val x = (totalPts - 1) * stepX
            val y = height - (((lastPt.equity - minEquity) / range) * height).toFloat()
            linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
        }

        fillPath.lineTo(width, height)
        fillPath.close()

        val isFinalProfit = (equityCurve.lastOrNull()?.equity ?: initialCapital) >= initialCapital
        val curveColor = if (isFinalProfit) BrandPrimary else NeonPurple
        val gradientBrush = Brush.verticalGradient(
            colors = listOf(curveColor.copy(alpha = 0.30f), Color.Transparent),
            startY = 0f,
            endY = height
        )
        drawPath(path = fillPath, brush = gradientBrush)

        drawPath(
            path = linePath,
            color = curveColor,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Draw Trade Buy/Sell Clay Beads (O(1) lookup, capped when huge trade counts)
        val posByBarIndex = HashMap<Int, Int>(totalPts)
        for (pos in 0 until totalPts) {
            posByBarIndex[equityCurve[pos].index] = pos
        }
        val beadStride = (trades.size / 60).coerceAtLeast(1)
        for (tIdx in trades.indices step beadStride) {
            val trade = trades[tIdx]
            val entryPos = posByBarIndex[trade.entryIndex]
            if (entryPos != null) {
                val entryPt = equityCurve[entryPos]
                val ex = entryPos * stepX
                val ey = height - (((entryPt.equity - minEquity) / range) * height).toFloat()
                drawCircle(color = ClaySurfaceBright, radius = 4.5.dp.toPx(), center = Offset(ex, ey))
                drawCircle(color = AccentGreen, radius = 3.dp.toPx(), center = Offset(ex, ey))
            }

            val exitPos = posByBarIndex[trade.exitIndex]
            if (exitPos != null) {
                val exitPt = equityCurve[exitPos]
                val xx = exitPos * stepX
                val xy = height - (((exitPt.equity - minEquity) / range) * height).toFloat()
                val exitColor = if (trade.isWin) StockRed else StockBlue
                drawCircle(color = ClaySurfaceBright, radius = 5.5.dp.toPx(), center = Offset(xx, xy))
                drawCircle(color = exitColor, radius = 3.8.dp.toPx(), center = Offset(xx, xy))
            }
        }
    }
}

@Composable
private fun TradeLogRow(
    trade: BacktestTrade,
    isUS: Boolean,
    @Suppress("UNUSED_PARAMETER") dateFormat: SimpleDateFormat
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            ClayIconSphere(
                color = if (trade.isWin) StockRed else StockBlue,
                size = 32.dp
            ) {
                Icon(
                    imageVector = if (trade.isWin) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "#${trade.tradeId}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clayPill(color = ClaySurfaceBright, cornerRadius = 8.dp, elevation = 2.dp)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = trade.exitReason.displayName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "진입 ${if (isUS) "$${trade.entryPrice}" else "${trade.entryPrice.toInt()}원"} → 청산 ${if (isUS) "$${trade.exitPrice}" else "${trade.exitPrice.toInt()}원"}",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${if (trade.profitRatePct >= 0) "+" else ""}%.2f%%".format(trade.profitRatePct),
                style = TabularPriceMedium.copy(fontSize = 14.sp),
                color = if (trade.profitRatePct >= 0) StockRed else StockBlue
            )
            Text(
                text = if (isUS) {
                    "${if (trade.netProfit >= 0) "+" else ""}$%.2f".format(trade.netProfit)
                } else {
                    "${if (trade.netProfit >= 0) "+" else ""}%,.0f원".format(trade.netProfit)
                },
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
    }
}
