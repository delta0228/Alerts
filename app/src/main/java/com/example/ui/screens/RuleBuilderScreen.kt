package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AgentGenerationState
import com.example.data.ModularStrategyStore
import com.example.data.StockDataManager
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.model.AlertRule
import com.example.model.ChartTimeframe
import com.example.model.RuleCategory
import com.example.model.RuleScope
import com.example.model.RuleType
import com.example.model.Stock
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayChip
import com.example.ui.components.ClayPillButton
import com.example.ui.components.CooldownTimelineCanvas
import com.example.ui.components.RuleConditionBlueprintCanvas
import com.example.ui.components.clayRecessed
import com.example.ui.components.claySurface
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayButter
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PriceBadgeInk
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RuleBuilderScreen(
    stocks: List<Stock>,
    dataManager: StockDataManager,
    initialStock: Stock? = null,
    initialRuleType: RuleType? = null,
    initialCustomModule: ModularConditionSpec? = null,
    availableModules: List<ModularConditionSpec> = emptyList(),
    agentState: AgentGenerationState = AgentGenerationState.Idle,
    onGenerateModuleWithAgent: (String) -> Unit = {},
    onClearAgentState: () -> Unit = {},
    onSaveRule: (AlertRule) -> Unit,
    onOpenBacktest: (Stock?, RuleType?) -> Unit = { _, _ -> },
    onOpenBacktestWithModule: (Stock?, ModularConditionSpec) -> Unit = { _, _ -> },
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customModules = remember(availableModules) {
        availableModules.filter { it.sourceTag != ModuleSourceTag.BUILTIN }
    }

    var isAgentMode by remember {
        mutableStateOf(
            when {
                initialCustomModule != null -> true
                initialRuleType != null && initialRuleType != RuleType.CUSTOM_EXPRESSION -> false
                else -> true
            }
        )
    }

    var selectedCustomModule by remember {
        mutableStateOf(initialCustomModule ?: customModules.lastOrNull())
    }
    var agentPrompt by remember { mutableStateOf("") }
    var waitingForAgentResult by remember { mutableStateOf(false) }
    var agentValidationHint by remember { mutableStateOf<String?>(null) }

    var ruleName by remember {
        mutableStateOf(
            when {
                initialCustomModule != null && initialStock != null ->
                    "${initialStock.name} ${initialCustomModule.name}"
                initialCustomModule != null ->
                    initialCustomModule.name
                initialStock != null && initialRuleType != null ->
                    "${initialStock.name} ${initialRuleType.title}"
                initialStock != null ->
                    "${initialStock.name} 온디바이스 알림"
                else ->
                    "나만의 에이전트 조건 알림"
            }
        )
    }

    var selectedScope by remember {
        mutableStateOf(if (initialStock != null) RuleScope.SPECIFIC else RuleScope.ALL_KOSPI)
    }

    var selectedStock by remember { mutableStateOf(initialStock ?: stocks.firstOrNull()) }
    var selectedTimeframe by remember { mutableStateOf(ChartTimeframe.M5) }
    var selectedCategory by remember {
        mutableStateOf(
            initialRuleType?.category?.takeIf { it != RuleCategory.CUSTOM_AGENT }
                ?: RuleCategory.MOVING_AVERAGE
        )
    }
    var selectedRuleType by remember {
        mutableStateOf(
            initialRuleType?.takeIf { it != RuleType.CUSTOM_EXPRESSION }
                ?: RuleType.MA_GOLDEN_CROSS
        )
    }

    var thresholdValue by remember {
        mutableDoubleStateOf(
            when (selectedRuleType) {
                RuleType.PRICE_ABOVE, RuleType.PRICE_BELOW -> (selectedStock?.currentPrice ?: 70000.0) * 1.05
                RuleType.CHANGE_RATE_SURGE, RuleType.CHANGE_RATE_PLUNGE -> 3.0
                RuleType.RSI_OVERSOLD -> 30.0
                RuleType.RSI_OVERBOUGHT -> 70.0
                RuleType.VOLUME_SURGE -> 2.0
                else -> 0.0
            }
        )
    }

    var param1 by remember { mutableIntStateOf(5) }
    var param2 by remember { mutableIntStateOf(20) }
    var cooldownMinutes by remember { mutableIntStateOf(30) }
    var testScanResults by remember { mutableStateOf<List<Pair<Stock, String>>?>(null) }

    // Bind generated custom module when agent finishes
    LaunchedEffect(agentState) {
        if (waitingForAgentResult && agentState is AgentGenerationState.Success) {
            val mod = agentState.module
            selectedCustomModule = mod
            agentValidationHint = null
            ruleName = if (selectedScope == RuleScope.SPECIFIC && selectedStock != null) {
                "${selectedStock!!.name} ${mod.name}"
            } else {
                mod.name
            }
            testScanResults = null
            waitingForAgentResult = false
            onClearAgentState()
        } else if (waitingForAgentResult && agentState is AgentGenerationState.Error) {
            waitingForAgentResult = false
        }
    }

    val manualCategories = remember {
        RuleCategory.entries.filter { it != RuleCategory.CUSTOM_AGENT }
    }

    val quickPrompts = remember {
        listOf(
            "RSI 30 이하이고 거래량 2배 이상 돌파",
            "5일선이 20일선 골든크로스",
            "볼린저 하단 터치 + MACD 상승",
            "당일 +3% 급등하고 20일선 위"
        )
    }

    Scaffold(
        containerColor = ClayCanvas,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "알림 규칙 · 조건식 빌더",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .claySurface(cornerRadius = 8.dp, baseColor = ClaySurfaceBright, elevation = 0.dp)
                            .testTag("rule_builder_back_btn")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val activeMod = selectedCustomModule
                            if (isAgentMode && activeMod != null) {
                                onOpenBacktestWithModule(selectedStock, activeMod)
                            } else {
                                onOpenBacktest(selectedStock, selectedRuleType)
                            }
                        },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .claySurface(cornerRadius = 8.dp, baseColor = ClaySky, elevation = 0.dp)
                            .testTag("rule_builder_backtest_action_btn")
                    ) {
                        Icon(imageVector = Icons.Filled.AutoGraph, contentDescription = "백테스트", tint = BrandPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ClayCanvas)
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClayCanvas)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .claySurface(cornerRadius = 10.dp, baseColor = ClaySurface, elevation = 0.dp)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayPillButton(
                        onClick = {
                            if (isAgentMode) {
                                val activeMod = selectedCustomModule
                                if (activeMod == null) {
                                    agentValidationHint = "먼저 위에서 에이전트 조건식을 생성하거나 선택하세요."
                                } else {
                                    agentValidationHint = null
                                    testScanResults = dataManager.runCustomModuleScan(activeMod)
                                }
                            } else {
                                testScanResults = dataManager.runPresetScan(
                                    ruleType = selectedRuleType,
                                    threshold = thresholdValue,
                                    param1 = param1,
                                    param2 = param2
                                )
                            }
                        },
                        containerColor = ClayButter,
                        contentColor = TextPrimary,
                        cornerRadius = 8.dp,
                        modifier = Modifier.weight(1f).testTag("test_rule_btn")
                    ) {
                        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("조건 테스트", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    ClayPillButton(
                        onClick = {
                            if (isAgentMode) {
                                val activeMod = selectedCustomModule
                                if (activeMod == null) {
                                    agentValidationHint = "조건식을 먼저 생성한 뒤 규칙으로 저장할 수 있습니다."
                                    return@ClayPillButton
                                }
                                val serialized = ModularStrategyStore.serializeSpecToJson(activeMod)
                                val newRule = AlertRule(
                                    name = ruleName.ifBlank { activeMod.name },
                                    scope = selectedScope,
                                    targetSymbol = if (selectedScope == RuleScope.SPECIFIC) selectedStock?.symbol ?: "" else "",
                                    targetSymbolName = if (selectedScope == RuleScope.SPECIFIC) selectedStock?.name ?: "" else "",
                                    timeframe = selectedTimeframe,
                                    ruleType = RuleType.CUSTOM_EXPRESSION,
                                    thresholdValue = activeMod.recommendedTakeProfitPct,
                                    param1 = activeMod.entryClauses.size,
                                    param2 = activeMod.recommendedMaxHoldBars,
                                    cooldownMinutes = cooldownMinutes,
                                    customExpressionJson = serialized,
                                    customExpressionSummary = activeMod.entrySummary()
                                )
                                onSaveRule(newRule)
                            } else {
                                val newRule = AlertRule(
                                    name = ruleName.ifBlank { "${selectedStock?.name ?: selectedScope.displayName} ${selectedRuleType.title}" },
                                    scope = selectedScope,
                                    targetSymbol = if (selectedScope == RuleScope.SPECIFIC) selectedStock?.symbol ?: "" else "",
                                    targetSymbolName = if (selectedScope == RuleScope.SPECIFIC) selectedStock?.name ?: "" else "",
                                    timeframe = selectedTimeframe,
                                    ruleType = selectedRuleType,
                                    thresholdValue = thresholdValue,
                                    param1 = param1,
                                    param2 = param2,
                                    cooldownMinutes = cooldownMinutes
                                )
                                onSaveRule(newRule)
                            }
                        },
                        containerColor = BrandPrimary,
                        contentColor = PriceBadgeInk,
                        cornerRadius = 8.dp,
                        modifier = Modifier.weight(1.3f).testTag("save_rule_submit_btn")
                    ) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("규칙 저장 및 활성화", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ClayCanvas)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // Mode Segmented Control: Agent Natural-Language Condition vs Manual Preset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ClaySurface)
                    .border(1.dp, ClayBorder, RoundedCornerShape(8.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RuleBuilderModeTab(
                    title = "에이전트 조건식",
                    subtitle = "자연어 복합식",
                    selected = isAgentMode,
                    onClick = {
                        isAgentMode = true
                        testScanResults = null
                    },
                    modifier = Modifier.weight(1f).testTag("rule_mode_agent_tab")
                )
                RuleBuilderModeTab(
                    title = "직접 설정",
                    subtitle = "단일 지표 프리셋",
                    selected = !isAgentMode,
                    onClick = {
                        isAgentMode = false
                        agentValidationHint = null
                        testScanResults = null
                    },
                    modifier = Modifier.weight(1f).testTag("rule_mode_manual_tab")
                )
            }

            if (isAgentMode) {
                // AGENT CONDITION EXPRESSION BUILDER
                ClayCard(
                    cornerRadius = 8.dp,
                    baseColor = ClaySurface,
                    elevation = 0.dp,
                    accentBorder = BrandPrimary.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = BrandPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AGENT CONDITION BUILDER",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = BrandPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ClayMint,
                            border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "ON-DEVICE",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "원하는 매매·알림 조건을 자연어로 입력하면 AND/OR 복합 조건식으로 컴파일하여 알림·스캐너·백테스트에 즉시 연동합니다.",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Unclipped BasicTextField for real-phone safe Korean input
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 68.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ClaySurfaceRecessed)
                            .border(1.dp, ClayBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        BasicTextField(
                            value = agentPrompt,
                            onValueChange = {
                                agentPrompt = it
                                agentValidationHint = null
                            },
                            textStyle = TextStyle(
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 19.sp
                            ),
                            cursorBrush = SolidColor(BrandPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rule_agent_prompt_input"),
                            decorationBox = { innerTextField ->
                                if (agentPrompt.isEmpty()) {
                                    Text(
                                        text = "예: RSI 30 이하이고 거래량 2배 이상 돌파 또는 볼린저 하단 터치",
                                        fontSize = 12.5.sp,
                                        color = TextMuted,
                                        lineHeight = 18.sp
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPrompts.forEach { sample ->
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = ClaySurfaceBright,
                                border = BorderStroke(1.dp, ClayBorder),
                                modifier = Modifier.clickable {
                                    agentPrompt = sample
                                    agentValidationHint = null
                                }
                            ) {
                                Text(
                                    text = sample,
                                    fontSize = 10.5.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val isGenerating = agentState is AgentGenerationState.Generating
                    ClayPillButton(
                        onClick = {
                            if (agentPrompt.isBlank()) {
                                agentValidationHint = "조건 설명을 입력하거나 위 예시 칩을 선택해 주세요."
                            } else if (!isGenerating) {
                                agentValidationHint = null
                                waitingForAgentResult = true
                                onGenerateModuleWithAgent(agentPrompt.trim())
                            }
                        },
                        containerColor = BrandPrimary,
                        contentColor = PriceBadgeInk,
                        cornerRadius = 6.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rule_agent_generate_btn")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = PriceBadgeInk
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = (agentState as AgentGenerationState.Generating).stageLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "에이전트로 나만의 조건식 생성",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val errorText = agentValidationHint
                        ?: (agentState as? AgentGenerationState.Error)?.message
                    if (errorText != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ClayCoral,
                            border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorText,
                                fontSize = 11.5.sp,
                                color = NeonRed,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Saved Custom Modules Picker (shared with Backtest & Scanner)
                if (customModules.isNotEmpty()) {
                    ClaySectionCard(title = "저장된 내 조건식 (${customModules.size})") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            customModules.reversed().forEach { mod ->
                                val isChosen = selectedCustomModule?.id == mod.id
                                ClayChip(
                                    selected = isChosen,
                                    onClick = {
                                        selectedCustomModule = mod
                                        agentValidationHint = null
                                        ruleName = if (selectedScope == RuleScope.SPECIFIC && selectedStock != null) {
                                            "${selectedStock!!.name} ${mod.name}"
                                        } else {
                                            mod.name
                                        }
                                        testScanResults = null
                                    },
                                    selectedColor = BrandPrimary,
                                    unselectedColor = ClaySurfaceBright,
                                    selectedContentColor = PriceBadgeInk,
                                    unselectedContentColor = TextSecondary,
                                    cornerRadius = 6.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("custom_module_chip_${mod.id}")
                                ) {
                                    Text(
                                        text = mod.name,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Active AST Condition Expression Preview
                val activeMod = selectedCustomModule
                if (activeMod != null) {
                    ClayCard(
                        cornerRadius = 8.dp,
                        baseColor = ClaySurface,
                        elevation = 0.dp,
                        accentBorder = BrandPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_ast_preview_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "COMPILED EXPRESSION",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = TextMuted
                                )
                                Text(
                                    text = activeMod.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = ClaySky,
                                border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "${activeMod.entryCombinator.name} · ${activeMod.entryClauses.size}절",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        RuleConditionBlueprintCanvas(
                            ruleType = RuleType.CUSTOM_EXPRESSION,
                            thresholdValue = activeMod.recommendedTakeProfitPct,
                            param1 = activeMod.entryClauses.size,
                            param2 = activeMod.recommendedMaxHoldBars,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ClaySurfaceRecessed)
                                .border(1.dp, ClayBorder, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = activeMod.entrySummary(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonGreen,
                                lineHeight = 17.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "권장 익절 +%.1f%% · 손절 -%.1f%%".format(
                                    activeMod.recommendedTakeProfitPct,
                                    activeMod.recommendedStopLossPct
                                ),
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = ClaySky,
                                border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { onOpenBacktestWithModule(selectedStock, activeMod) }
                                    .testTag("agent_preview_backtest_btn")
                            ) {
                                Text(
                                    text = "백테스트 검증 ›",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Rule Name Input (unclipped BasicTextField)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ClaySurface)
                    .border(1.dp, ClayBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "알림 규칙 이름",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicTextField(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(BrandPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 24.dp)
                        .testTag("rule_name_input"),
                    decorationBox = { innerTextField ->
                        if (ruleName.isEmpty()) {
                            Text(
                                text = "예: 삼성전자 5일선 골든크로스",
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }
                        innerTextField()
                    }
                )
            }

            ClaySectionCard(title = "1. 감시 대상 범위 (Target Scope)") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleScope.entries.forEach { scope ->
                        val isSelected = selectedScope == scope
                        ClayChip(
                            selected = isSelected,
                            onClick = { selectedScope = scope },
                            selectedColor = BrandPrimary,
                            unselectedColor = ClaySurfaceBright,
                            selectedContentColor = PriceBadgeInk,
                            unselectedContentColor = TextSecondary,
                            cornerRadius = 6.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.testTag("scope_chip_${scope.name}")
                        ) {
                            Text(
                                text = scope.displayName,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                if (selectedScope == RuleScope.SPECIFIC) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("종목 선택:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stocks.forEach { stock ->
                            val isChosen = selectedStock?.symbol == stock.symbol
                            ClayChip(
                                selected = isChosen,
                                onClick = {
                                    selectedStock = stock
                                    if (!isAgentMode && (selectedRuleType == RuleType.PRICE_ABOVE || selectedRuleType == RuleType.PRICE_BELOW)) {
                                        thresholdValue = stock.currentPrice
                                    }
                                },
                                selectedColor = BrandPrimary,
                                unselectedColor = ClaySurfaceBright,
                                selectedContentColor = PriceBadgeInk,
                                unselectedContentColor = TextSecondary,
                                cornerRadius = 6.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("select_stock_${stock.symbol}")
                            ) {
                                Text(
                                    text = stock.name,
                                    fontSize = 11.sp,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            ClaySectionCard(title = "2. 감시 주기 (Monitoring Timeframe)") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChartTimeframe.entries.forEach { tf ->
                        val isSelected = selectedTimeframe == tf
                        ClayChip(
                            selected = isSelected,
                            onClick = { selectedTimeframe = tf },
                            selectedColor = BrandPrimary,
                            unselectedColor = ClaySurfaceBright,
                            selectedContentColor = PriceBadgeInk,
                            unselectedContentColor = TextSecondary,
                            cornerRadius = 6.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.testTag("timeframe_btn_${tf.name}")
                        ) {
                            Text(
                                text = tf.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (!isAgentMode) {
                ClaySectionCard(title = "3. 발동 조건 유형 (Trigger Condition)") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        manualCategories.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            ClayChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategory = cat
                                    val firstInCat = RuleType.entries.firstOrNull { it.category == cat }
                                    if (firstInCat != null) selectedRuleType = firstInCat
                                },
                                selectedColor = ClaySky,
                                unselectedColor = ClaySurfaceBright,
                                selectedContentColor = BrandPrimary,
                                unselectedContentColor = TextSecondary,
                                cornerRadius = 6.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                modifier = Modifier.testTag("category_chip_${cat.name}")
                            ) {
                                Text(
                                    text = cat.title,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = ClayBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    val availableTypes = RuleType.entries.filter { it.category == selectedCategory }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableTypes.forEach { type ->
                            val isSelected = selectedRuleType == type
                            ClayCard(
                                modifier = Modifier.fillMaxWidth().testTag("rule_type_card_${type.name}"),
                                cornerRadius = 8.dp,
                                baseColor = if (isSelected) ClaySky else ClaySurfaceBright,
                                elevation = 0.dp,
                                accentBorder = if (isSelected) BrandPrimary else null,
                                onClick = {
                                    selectedRuleType = type
                                    when (type) {
                                        RuleType.PRICE_ABOVE, RuleType.PRICE_BELOW -> {
                                            thresholdValue = (selectedStock?.currentPrice ?: 70000.0)
                                        }
                                        RuleType.CHANGE_RATE_SURGE, RuleType.CHANGE_RATE_PLUNGE -> thresholdValue = 3.0
                                        RuleType.RSI_OVERSOLD -> thresholdValue = 30.0
                                        RuleType.RSI_OVERBOUGHT -> thresholdValue = 70.0
                                        RuleType.VOLUME_SURGE -> thresholdValue = 2.0
                                        else -> {}
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = type.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isSelected) BrandPrimary else TextPrimary
                                        )
                                        Text(text = type.templateText, fontSize = 11.sp, color = TextSecondary)
                                    }
                                    if (isSelected) {
                                        Icon(imageVector = Icons.Filled.Check, contentDescription = null, tint = BrandPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                ClaySectionCard(title = "4. 조건 상세 설정 & 실시간 도해 (Drawing UX)") {
                    RuleConditionBlueprintCanvas(
                        ruleType = selectedRuleType,
                        thresholdValue = thresholdValue,
                        param1 = param1,
                        param2 = param2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    when (selectedRuleType) {
                        RuleType.PRICE_ABOVE, RuleType.PRICE_BELOW -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayRecessed(cornerRadius = 8.dp, baseColor = ClaySurfaceRecessed)
                            ) {
                                OutlinedTextField(
                                    value = thresholdValue.toLong().toString(),
                                    onValueChange = { thresholdValue = it.toDoubleOrNull() ?: thresholdValue },
                                    label = { Text("목표 기준 가격 (원)", color = TextSecondary) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth().testTag("price_threshold_input")
                                )
                            }
                        }
                        RuleType.CHANGE_RATE_SURGE, RuleType.CHANGE_RATE_PLUNGE -> {
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("기준 등락률", fontSize = 13.sp, color = TextSecondary)
                                    Text("%.1f%%".format(thresholdValue), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonGreen)
                                }
                                Slider(
                                    value = thresholdValue.toFloat(),
                                    onValueChange = { thresholdValue = it.toDouble() },
                                    valueRange = 1f..30f,
                                    steps = 28,
                                    colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen, inactiveTrackColor = ClaySurfaceRecessed),
                                    modifier = Modifier.testTag("change_rate_slider")
                                )
                            }
                        }
                        RuleType.MA_GOLDEN_CROSS, RuleType.MA_DEAD_CROSS -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clayRecessed(cornerRadius = 8.dp, baseColor = ClaySurfaceRecessed)
                                ) {
                                    OutlinedTextField(
                                        value = param1.toString(),
                                        onValueChange = { param1 = it.toIntOrNull() ?: param1 },
                                        label = { Text("단기 이평 (봉)", color = TextSecondary) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth().testTag("ma_fast_input")
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clayRecessed(cornerRadius = 8.dp, baseColor = ClaySurfaceRecessed)
                                ) {
                                    OutlinedTextField(
                                        value = param2.toString(),
                                        onValueChange = { param2 = it.toIntOrNull() ?: param2 },
                                        label = { Text("장기 이평 (봉)", color = TextSecondary) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth().testTag("ma_slow_input")
                                    )
                                }
                            }
                        }
                        RuleType.RSI_OVERSOLD, RuleType.RSI_OVERBOUGHT -> {
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("RSI(14) 기준 임계값", fontSize = 13.sp, color = TextSecondary)
                                    Text("%.0f".format(thresholdValue), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonAmber)
                                }
                                Slider(
                                    value = thresholdValue.toFloat(),
                                    onValueChange = { thresholdValue = it.toDouble() },
                                    valueRange = 10f..90f,
                                    steps = 79,
                                    colors = SliderDefaults.colors(thumbColor = NeonAmber, activeTrackColor = NeonAmber, inactiveTrackColor = ClaySurfaceRecessed),
                                    modifier = Modifier.testTag("rsi_slider")
                                )
                            }
                        }
                        RuleType.VOLUME_SURGE -> {
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("평균 거래량 대비 배율", fontSize = 13.sp, color = TextSecondary)
                                    Text("%.1f배 폭증".format(thresholdValue), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BrandPrimary)
                                }
                                Slider(
                                    value = thresholdValue.toFloat(),
                                    onValueChange = { thresholdValue = it.toDouble() },
                                    valueRange = 1.2f..10f,
                                    steps = 44,
                                    colors = SliderDefaults.colors(thumbColor = BrandPrimary, activeTrackColor = BrandPrimary, inactiveTrackColor = ClaySurfaceRecessed),
                                    modifier = Modifier.testTag("volume_slider")
                                )
                            }
                        }
                        RuleType.ELLIOTT_WAVE_3_IMPULSE, RuleType.ELLIOTT_WAVE_4_PULLBACK, RuleType.ELLIOTT_WAVE_5_TOP -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayRecessed(cornerRadius = 8.dp, baseColor = ClaySky.copy(alpha = 0.65f))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "온디바이스 엘리엇 파동 3대 원칙 및 피보나치(1.618x / 38.2%) 공식을 실시간으로 적용합니다.",
                                    fontSize = 11.5.sp,
                                    color = BrandPrimary,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        else -> {
                            Text("선택한 조건은 온디바이스 보조지표 공식으로 자동 산출됩니다.", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }

            ClaySectionCard(title = if (isAgentMode) "3. 중복 알림 방지 쿨다운 (Cooldown)" else "5. 중복 알림 방지 쿨다운 (Cooldown)") {
                Text("동일 조건 연속 발동 시 최소 대기 시간", fontSize = 11.sp, color = TextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                CooldownTimelineCanvas(
                    cooldownMinutes = cooldownMinutes,
                    modifier = Modifier.fillMaxWidth().height(22.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 15, 30, 60, 1440).forEach { mins ->
                        val label = if (mins < 60) "${mins}분" else if (mins == 60) "1시간" else "1일"
                        val isSelected = cooldownMinutes == mins
                        ClayChip(
                            selected = isSelected,
                            onClick = { cooldownMinutes = mins },
                            selectedColor = BrandPrimary,
                            unselectedColor = ClaySurfaceBright,
                            selectedContentColor = PriceBadgeInk,
                            unselectedContentColor = TextSecondary,
                            cornerRadius = 6.dp,
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("cooldown_chip_$mins")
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

            if (testScanResults != null) {
                ClayCard(
                    modifier = Modifier.fillMaxWidth().testTag("test_scan_results_container"),
                    cornerRadius = 8.dp,
                    baseColor = ClayButter,
                    elevation = 0.dp,
                    accentBorder = NeonAmber
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Tune, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "온디바이스 조건 테스트 결과: ${testScanResults!!.size}개 종목 포착",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (testScanResults!!.isEmpty()) {
                        Text("현재 시점에서 이 조건에 즉시 부합하는 종목이 없습니다.", fontSize = 12.sp, color = TextMuted)
                    } else {
                        testScanResults!!.forEach { (stock, msg) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stock.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(msg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = NeonGreen)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RuleBuilderModeTab(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) BrandPrimary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) PriceBadgeInk else TextPrimary
        )
        Text(
            text = subtitle,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) PriceBadgeInk.copy(alpha = 0.78f) else TextMuted
        )
    }
}

@Composable
private fun ClaySectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    ClayCard(
        cornerRadius = 8.dp,
        baseColor = ClaySurface,
        elevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}
