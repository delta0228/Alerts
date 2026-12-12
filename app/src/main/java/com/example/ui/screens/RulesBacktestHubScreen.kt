package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AgentGenerationState
import com.example.data.ModularStrategyStore
import com.example.data.StockDataManager
import com.example.data.local.entities.BacktestRunEntity
import com.example.engine.AttachedModulePipeline
import com.example.engine.BacktestConfig
import com.example.engine.BacktestEngine
import com.example.engine.BacktestResult
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.TradeSide
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.ChartTimeframe
import com.example.model.RuleScope
import com.example.model.RuleType
import com.example.model.Stock
import com.example.ui.components.ambitiousEntrance
import com.example.ui.components.glacialCard
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.themedSurfaceCard
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.GlacialWideTitle
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.TelemetryMonoMicro
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PriceBadgeInk
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ComboComparisonRow(
    val label: String,
    val isHighlighted: Boolean,
    val result: BacktestResult
)

/**
 * STOCKY v2.0 — Unified Alerts · Agent Rule Creation · Multi-Rule Combination Backtest Hub:
 * - Tab 0 (규칙 생성): Natural-language Agent prompt -> compiles AND/OR rule -> Save & Backtest + Rules list
 * - Tab 1 (조합 백테스트): Multi-rule combination selector (AND/OR, LONG/SHORT, 1Y/3Y/5Y), Drawing Equity Curve, Side-by-Side Combo Comparison
 * - Tab 2 (알림 내역): Triggered alert history with tap-to-chart
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesBacktestHubScreen(
    stocks: List<Stock>,
    dataManager: StockDataManager,
    rules: List<AlertRule>,
    histories: List<AlertHistory>,
    availableModules: List<ModularConditionSpec>,
    agentState: AgentGenerationState,
    geminiApiKey: String = "",
    onSaveGeminiApiKey: (String) -> Unit = {},
    onClearGeminiApiKey: () -> Unit = {},
    onBacktestCompleted: (BacktestResult) -> Unit = {},
    savedBacktestRuns: List<BacktestRunEntity> = emptyList(),
    onClearSavedBacktestRuns: () -> Unit = {},
    initialTab: Int = 0,
    initialStockSymbol: String? = null,
    onGenerateModuleWithAgent: (String) -> Unit,
    onClearAgentState: () -> Unit,
    onSaveRule: (AlertRule) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onSelectStock: (Stock) -> Unit,
    onMarkAsRead: (Long) -> Unit,
    onMarkAllAsRead: () -> Unit,
    onClearAllHistories: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    // Tab 0: Agent Rule Creation State
    var agentPrompt by remember { mutableStateOf("") }
    var waitingForAgent by remember { mutableStateOf(false) }
    var previewModule by remember { mutableStateOf<ModularConditionSpec?>(null) }
    var agentError by remember { mutableStateOf<String?>(null) }
    var showApiKeyPanel by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }

    // Tab 1: Multi-Rule Combination Backtest State
    var selectedBtSymbol by remember(stocks, initialStockSymbol) {
        mutableStateOf(
            initialStockSymbol?.takeIf { sym -> stocks.any { it.symbol == sym } }
                ?: stocks.find { it.symbol == "MSFT" }?.symbol
                ?: stocks.firstOrNull()?.symbol
                ?: "005930"
        )
    }
    var btSide by remember { mutableStateOf(TradeSide.LONG) }
    var btYears by remember { mutableIntStateOf(3) }
    var btCombinator by remember { mutableStateOf(LogicalCombinator.AND) }
    var btCostTier by remember { mutableIntStateOf(1) } // 0: 0%, 1: Std (0.015+0.05), 2: High (0.05+0.10)
    val selectedModuleIds = remember {
        mutableStateListOf<String>().apply {
            availableModules.take(2).forEach { add(it.id) }
        }
    }
    var isBtRunning by remember { mutableStateOf(false) }
    var btResult by remember { mutableStateOf<BacktestResult?>(null) }
    var comboComparisons by remember { mutableStateOf<List<ComboComparisonRow>>(emptyList()) }
    var btAnimKey by remember { mutableIntStateOf(0) }
    var comboRuleSavedBanner by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(agentState) {
        if (waitingForAgent && agentState is AgentGenerationState.Success) {
            previewModule = agentState.module
            agentError = null
            waitingForAgent = false
            onClearAgentState()
        } else if (waitingForAgent && agentState is AgentGenerationState.Error) {
            agentError = agentState.message
            waitingForAgent = false
        }
    }

    // Run real on-device Multi-Rule Combination Backtest whenever Tab 1 params change
    fun triggerComboBacktest() {
        val stock = stocks.find { it.symbol == selectedBtSymbol } ?: stocks.firstOrNull() ?: return
        val chosenModules = availableModules.filter { it.id in selectedModuleIds }
        if (chosenModules.isEmpty()) {
            btResult = null
            comboComparisons = emptyList()
            return
        }
        coroutineScope.launch {
            isBtRunning = true
            val candles = dataManager.ensureCandlesLoaded(
                symbol = stock.symbol,
                timeframe = ChartTimeframe.DAILY,
                lookbackYears = btYears
            )
            val (mainRes, comps) = withContext(Dispatchers.Default) {
                val avgTp = chosenModules.map { it.recommendedTakeProfitPct }.average().coerceIn(2.0, 20.0)
                val avgSl = chosenModules.map { it.recommendedStopLossPct }.average().coerceIn(1.0, 12.0)
                val (feePct, slipPct) = when (btCostTier) {
                    0 -> 0.0 to 0.0
                    2 -> 0.05 to 0.10
                    else -> 0.015 to 0.05
                }
                val baseConfig = BacktestConfig(
                    symbol = stock.symbol,
                    timeframe = ChartTimeframe.DAILY,
                    lookbackYears = btYears,
                    side = btSide,
                    ruleType = RuleType.CUSTOM_EXPRESSION,
                    takeProfitPct = avgTp,
                    stopLossPct = avgSl,
                    maxHoldBars = 20,
                    feeRatePct = feePct,
                    slippagePct = slipPct
                )
                val mainPipeline = AttachedModulePipeline(chosenModules, btCombinator)
                val primary = BacktestEngine.runBacktest(stock, candles, baseConfig, mainPipeline)

                val rows = mutableListOf<ComboComparisonRow>()
                if (chosenModules.size >= 2) {
                    val andRes = if (btCombinator == LogicalCombinator.AND) primary
                    else BacktestEngine.runBacktest(stock, candles, baseConfig, AttachedModulePipeline(chosenModules, LogicalCombinator.AND))
                    val orRes = if (btCombinator == LogicalCombinator.OR) primary
                    else BacktestEngine.runBacktest(stock, candles, baseConfig, AttachedModulePipeline(chosenModules, LogicalCombinator.OR))
                    rows.add(ComboComparisonRow("선택 ${chosenModules.size}개 AND 조합", btCombinator == LogicalCombinator.AND, andRes))
                    rows.add(ComboComparisonRow("선택 ${chosenModules.size}개 OR 조합", btCombinator == LogicalCombinator.OR, orRes))
                }
                chosenModules.take(3).forEach { mod ->
                    val singleRes = BacktestEngine.runBacktest(
                        stock, candles, baseConfig, AttachedModulePipeline(listOf(mod), LogicalCombinator.AND)
                    )
                    rows.add(ComboComparisonRow("[단독] ${mod.name}", chosenModules.size == 1, singleRes))
                }
                primary to rows
            }
            btResult = mainRes
            comboComparisons = comps
            btAnimKey++
            isBtRunning = false
            onBacktestCompleted(mainRes)
        }
    }

    LaunchedEffect(selectedTab, selectedBtSymbol, btSide, btYears, btCombinator, btCostTier, selectedModuleIds.toList()) {
        if (selectedTab == 1) {
            triggerComboBacktest()
        }
    }

    val pal = LocalExpressivePalette.current
    val unreadCount = histories.count { !it.isRead }
    val enabledRuleCount = rules.count { it.isEnabled }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("rules_backtest_hub_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Glacial Nordic Wide-Tracked Header (Ambitious Entrance)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .ambitiousEntrance(order = 0),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "△  RULES · BACKTEST",
                    style = GlacialMicroMono.copy(fontSize = 9.sp),
                    color = GlacialFrostLine.copy(alpha = 0.72f)
                )
                Text(
                    text = "알림 · 규칙 & 조합 검증",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.2.sp,
                    color = GlacialFrostLine
                )
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(0.8.dp, GlacialFrostLine.copy(alpha = 0.30f))
            ) {
                Text(
                    text = "활성 $enabledRuleCount · ${unreadCount}건",
                    style = GlacialMicroMono.copy(fontSize = 9.sp),
                    color = GlacialFrostLine,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // 3-Way Glacial Hairline Segmented Tabs (Ambitious Entrance)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .ambitiousEntrance(order = 1)
                .glacialCard(cornerRadius = 8.dp)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                0 to "규칙 생성",
                1 to "조합 백테스트",
                2 to if (unreadCount > 0) "알림 ($unreadCount)" else "알림 내역"
            ).forEach { (idx, title) ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (active) pal.accentPrimary else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 8.dp)
                        .testTag("rules_hub_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) pal.accentPrimaryInk else pal.textSub
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .ambitiousEntrance(order = 2, triggerKey = selectedTab)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            when (selectedTab) {
                // TAB 0: Agent Rule Creation + Saved Rules List
                0 -> {
                    val samplePrompts = listOf(
                        "RSI 30 이하이고 거래량 2배 돌파, 익절 7% 손절 3%",
                        "5일선 20일선 골든크로스 + MACD 상향",
                        "볼린저 하단 터치 또는 RSI 28 이하 매수"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .themedSurfaceCard(highlighted = true)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tokens = LocalAppTokens.current
                        val hasLiveKey = geminiApiKey.isNotBlank()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "AGENT RULE PROMPT",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = tokens.accent
                                )
                            }
                            Surface(
                                onClick = { showApiKeyPanel = !showApiKeyPanel },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (hasLiveKey) tokens.signalUpTint else tokens.surfaceElevated,
                                border = BorderStroke(tokens.borderWidth, if (hasLiveKey) tokens.signalUp else tokens.border)
                            ) {
                                Text(
                                    text = if (hasLiveKey) "GEMINI API ●" else "ON-DEVICE · KEY 설정",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasLiveKey) tokens.signalUp else tokens.textSecondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (showApiKeyPanel) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(tokens.controlRadius))
                                    .background(tokens.surfaceRecessed)
                                    .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Gemini API Key (미설정 시 온디바이스 파서로 자동 폴백)",
                                    fontSize = 9.5.sp,
                                    color = tokens.textSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(tokens.controlRadius))
                                            .background(tokens.surface)
                                            .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                                            .padding(horizontal = 8.dp, vertical = 7.dp)
                                    ) {
                                        BasicTextField(
                                            value = apiKeyDraft,
                                            onValueChange = { apiKeyDraft = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = tokens.textPrimary, fontSize = 11.sp),
                                            cursorBrush = SolidColor(tokens.accent),
                                            modifier = Modifier.fillMaxWidth(),
                                            decorationBox = { inner ->
                                                if (apiKeyDraft.isEmpty()) {
                                                    Text("AIzaSy... 키 입력", fontSize = 10.5.sp, color = tokens.textMuted)
                                                }
                                                inner()
                                            }
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            onSaveGeminiApiKey(apiKeyDraft)
                                            showApiKeyPanel = false
                                        },
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = tokens.accent
                                    ) {
                                        Text(
                                            "저장",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.accentInk,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        )
                                    }
                                    if (hasLiveKey) {
                                        Surface(
                                            onClick = {
                                                apiKeyDraft = ""
                                                onClearGeminiApiKey()
                                            },
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            color = tokens.surfaceElevated,
                                            border = BorderStroke(tokens.borderWidth, tokens.border)
                                        ) {
                                            Text(
                                                "해제",
                                                fontSize = 10.sp,
                                                color = tokens.textSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Unclipped BasicTextField prompt box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 64.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ClaySurfaceRecessed)
                                .border(1.dp, ClayBorder, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            BasicTextField(
                                value = agentPrompt,
                                onValueChange = {
                                    agentPrompt = it
                                    agentError = null
                                },
                                textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp),
                                cursorBrush = SolidColor(BrandPrimary),
                                modifier = Modifier.fillMaxWidth().testTag("hub_agent_prompt_input"),
                                decorationBox = { inner ->
                                    if (agentPrompt.isEmpty()) {
                                        Text(
                                            text = "원하는 알림·매매 규칙을 자연어로 입력하세요 (예: RSI 30 이하이고 거래량 2배 돌파, 익절 8% 손절 3%)",
                                            fontSize = 11.5.sp,
                                            color = TextMuted,
                                            lineHeight = 17.sp
                                        )
                                    }
                                    inner()
                                }
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            samplePrompts.forEach { sp ->
                                Surface(
                                    onClick = { agentPrompt = sp; agentError = null },
                                    shape = RoundedCornerShape(4.dp),
                                    color = ClaySurfaceBright,
                                    border = BorderStroke(1.dp, ClayBorder)
                                ) {
                                    Text(
                                        text = sp,
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        val isGenerating = agentState is AgentGenerationState.Generating
                        Surface(
                            onClick = {
                                if (!isGenerating) {
                                    val p = agentPrompt.trim().ifEmpty { samplePrompts.first() }
                                    agentPrompt = p
                                    agentError = null
                                    waitingForAgent = true
                                    onGenerateModuleWithAgent(p)
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = BrandPrimary,
                            modifier = Modifier.fillMaxWidth().testTag("hub_agent_generate_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isGenerating) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = PriceBadgeInk)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text((agentState as AgentGenerationState.Generating).stageLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PriceBadgeInk)
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PriceBadgeInk, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("에이전트로 규칙 생성", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = PriceBadgeInk)
                                }
                            }
                        }

                        if (agentError != null) {
                            Text(text = agentError!!, fontSize = 11.sp, color = NeonRed)
                        }

                        val mod = previewModule
                        if (mod != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ClayCanvas)
                                    .border(1.dp, BrandPrimary, RoundedCornerShape(6.dp))
                                    .padding(10.dp)
                                    .testTag("hub_agent_preview_card"),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(mod.name, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                    Surface(shape = RoundedCornerShape(3.dp), color = ClayMint) {
                                        Text("생성 완료", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = BrandPrimary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                Text(
                                    text = mod.entrySummary(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NeonGreen
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "익절 +%.1f%% · 손절 -%.1f%%".format(mod.recommendedTakeProfitPct, mod.recommendedStopLossPct),
                                        fontSize = 10.sp,
                                        color = TextSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            onClick = {
                                                onSaveRule(
                                                    AlertRule(
                                                        name = mod.name,
                                                        scope = RuleScope.ALL_KOSPI,
                                                        timeframe = ChartTimeframe.M5,
                                                        ruleType = RuleType.CUSTOM_EXPRESSION,
                                                        thresholdValue = mod.recommendedTakeProfitPct,
                                                        param1 = mod.entryClauses.size,
                                                        param2 = mod.recommendedMaxHoldBars,
                                                        cooldownMinutes = 30,
                                                        customExpressionJson = ModularStrategyStore.serializeSpecToJson(mod),
                                                        customExpressionSummary = mod.entrySummary()
                                                    )
                                                )
                                                previewModule = null
                                                agentPrompt = ""
                                            },
                                            shape = RoundedCornerShape(4.dp),
                                            color = ClaySurfaceBright,
                                            border = BorderStroke(1.dp, BrandPrimary)
                                        ) {
                                            Text("규칙 저장", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = BrandPrimary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                                        }
                                        Surface(
                                            onClick = {
                                                onSaveRule(
                                                    AlertRule(
                                                        name = mod.name,
                                                        scope = RuleScope.ALL_KOSPI,
                                                        timeframe = ChartTimeframe.M5,
                                                        ruleType = RuleType.CUSTOM_EXPRESSION,
                                                        thresholdValue = mod.recommendedTakeProfitPct,
                                                        param1 = mod.entryClauses.size,
                                                        param2 = mod.recommendedMaxHoldBars,
                                                        cooldownMinutes = 30,
                                                        customExpressionJson = ModularStrategyStore.serializeSpecToJson(mod),
                                                        customExpressionSummary = mod.entrySummary()
                                                    )
                                                )
                                                if (mod.id !in selectedModuleIds) selectedModuleIds.add(mod.id)
                                                previewModule = null
                                                agentPrompt = ""
                                                selectedTab = 1
                                            },
                                            shape = RoundedCornerShape(4.dp),
                                            color = BrandPrimary
                                        ) {
                                            Text("저장 + 백테스트 ›", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = PriceBadgeInk, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Saved Rules Library
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClaySurface)
                            .border(1.dp, ClayBorder, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("내 감시 규칙 (${rules.size})", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                            Surface(
                                onClick = { selectedTab = 1 },
                                shape = RoundedCornerShape(4.dp),
                                color = ClayMint,
                                border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.5f))
                            ) {
                                Text("조합 백테스트 ›", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BrandPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        HorizontalDivider(color = LocalAppTokens.current.border)
                        if (rules.isEmpty()) {
                            Text(
                                text = "등록된 규칙이 없습니다. 위 에이전트 프롬프트로 규칙을 생성해 보세요.",
                                fontSize = 11.5.sp,
                                color = TextMuted,
                                modifier = Modifier.padding(14.dp)
                            )
                        } else {
                            rules.forEachIndexed { idx, rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rule.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(rule.formattedSummary(), fontSize = 10.5.sp, color = NeonGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${rule.scope.displayName} · ${rule.timeframe.label} · 쿨다운 ${rule.cooldownMinutes}분", fontSize = 9.5.sp, color = TextMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Switch(
                                            checked = rule.isEnabled,
                                            onCheckedChange = { onToggleRule(rule.id, it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = PriceBadgeInk,
                                                checkedTrackColor = BrandPrimary
                                            )
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "삭제",
                                            tint = TextMuted,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { onDeleteRule(rule.id) }
                                        )
                                    }
                                }
                                if (idx < rules.lastIndex) HorizontalDivider(color = ClayBorder.copy(alpha = 0.6f))
                            }
                        }
                    }
                }

                // TAB 1: Multi-Rule Combination Backtest Simulator
                1 -> {
                    val activeStock = stocks.find { it.symbol == selectedBtSymbol } ?: stocks.firstOrNull()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClaySurface)
                            .border(1.dp, ClayBorder, RoundedCornerShape(8.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Stock selector horizontal chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            stocks.forEach { st ->
                                val active = st.symbol == selectedBtSymbol
                                Surface(
                                    onClick = { selectedBtSymbol = st.symbol },
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (active) BrandPrimary else ClayCanvas,
                                    border = BorderStroke(1.dp, if (active) BrandPrimary else ClayBorder)
                                ) {
                                    Text(
                                        text = st.name.substringBefore(" ("),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) PriceBadgeInk else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Direction (LONG/SHORT) + Lookback (1Y/3Y/5Y) + Combinator (AND/OR)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(TradeSide.LONG to "LONG", TradeSide.SHORT to "SHORT").forEach { (s, lbl) ->
                                    val active = btSide == s
                                    Surface(
                                        onClick = { btSide = s },
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (active) (if (s == TradeSide.LONG) BrandPrimary else NeonRed) else ClayCanvas,
                                        border = BorderStroke(1.dp, ClayBorder)
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (active) (if (s == TradeSide.LONG) PriceBadgeInk else Color.White) else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(1, 3, 5).forEach { yr ->
                                    val active = btYears == yr
                                    Surface(
                                        onClick = { btYears = yr },
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (active) ClaySky else ClayCanvas,
                                        border = BorderStroke(1.dp, if (active) BrandPrimary else ClayBorder)
                                    ) {
                                        Text(
                                            text = "${yr}Y",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) BrandPrimary else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(LogicalCombinator.AND to "AND", LogicalCombinator.OR to "OR").forEach { (comb, lbl) ->
                                    val active = btCombinator == comb
                                    Surface(
                                        onClick = { btCombinator = comb },
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (active) (if (comb == LogicalCombinator.AND) BrandPrimary else NeonCyan) else ClayCanvas,
                                        border = BorderStroke(1.dp, ClayBorder)
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (active) PriceBadgeInk else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Fee + Slippage Cost Model Selector
                        val btTokens = LocalAppTokens.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "수수료·슬리피지",
                                fontSize = 10.sp,
                                color = btTokens.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    0 to "0%",
                                    1 to "표준 0.065%",
                                    2 to "보수적 0.15%"
                                ).forEach { (tier, lbl) ->
                                    val active = btCostTier == tier
                                    Surface(
                                        onClick = { btCostTier = tier },
                                        shape = RoundedCornerShape(btTokens.controlRadius),
                                        color = if (active) btTokens.accent else btTokens.surfaceRecessed,
                                        border = BorderStroke(btTokens.borderWidth, if (active) btTokens.accent else btTokens.border)
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) btTokens.accentInk else btTokens.textSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = btTokens.border)

                        Text(
                            text = "조합할 규칙 선택 (${selectedModuleIds.size}개 선택됨)",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandPrimary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableModules.forEach { mod ->
                                val isPicked = mod.id in selectedModuleIds
                                Surface(
                                    onClick = {
                                        if (isPicked) {
                                            if (selectedModuleIds.size > 1) selectedModuleIds.remove(mod.id)
                                        } else {
                                            selectedModuleIds.add(mod.id)
                                        }
                                    },
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (isPicked) ClayMint else ClayCanvas,
                                    border = BorderStroke(1.dp, if (isPicked) BrandPrimary else ClayBorder),
                                    modifier = Modifier.testTag("bt_combo_chip_${mod.id}")
                                ) {
                                    Text(
                                        text = "${if (isPicked) "✓ " else "+ "}${mod.name}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPicked) BrandPrimary else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Equity Curve + KPI Card
                    val res = btResult
                    val eqAnim = remember { Animatable(0f) }
                    LaunchedEffect(btAnimKey) {
                        eqAnim.snapTo(0f)
                        eqAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClaySurface)
                            .border(1.dp, BrandPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isBtRunning) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = BrandPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("조합 백테스트 시뮬레이션 중...", fontSize = 11.5.sp, color = TextSecondary)
                            }
                        } else if (res != null) {
                            val btTokens = LocalAppTokens.current
                            val retCol = if (res.totalReturnPct >= 0.0) btTokens.signalUp else btTokens.signalDown
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeStock?.name?.substringBefore(" (") ?: ""} · ${selectedModuleIds.size}개 ${btCombinator.name} 결과",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = btTokens.textPrimary
                                )
                                Text(
                                    text = "%+.2f%%".format(res.totalReturnPct),
                                    style = TabularRateBadge.copy(fontSize = 14.sp, fontWeight = FontWeight.Black),
                                    color = retCol
                                )
                            }

                            // Drawing-Animated Equity Curve Canvas
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp)
                                    .clip(RoundedCornerShape(btTokens.controlRadius))
                                    .background(btTokens.surfaceRecessed)
                                    .border(btTokens.borderWidth, btTokens.border, RoundedCornerShape(btTokens.controlRadius))
                                    .padding(8.dp)
                            ) {
                                val pts = res.equityCurve
                                if (pts.size < 2) return@Canvas
                                val minE = minOf(res.initialCapital, pts.minOf { it.equity })
                                val maxE = maxOf(res.initialCapital, pts.maxOf { it.equity })
                                val span = (maxE - minE).coerceAtLeast(1.0)
                                fun yOf(v: Double): Float = size.height * (1f - ((v - minE) / span).toFloat())
                                val stepX = size.width / (pts.size - 1).coerceAtLeast(1)

                                val baseY = yOf(res.initialCapital)
                                drawLine(
                                    color = btTokens.border,
                                    start = Offset(0f, baseY),
                                    end = Offset(size.width, baseY),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )

                                val fullPath = Path().apply {
                                    pts.forEachIndexed { idx, pt ->
                                        val x = idx * stepX
                                        val y = yOf(pt.equity)
                                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                                    }
                                }
                                val pm = PathMeasure()
                                pm.setPath(fullPath, false)
                                val seg = Path()
                                pm.getSegment(0f, pm.length * eqAnim.value, seg, true)
                                drawPath(
                                    path = seg,
                                    color = retCol,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }

                            // Price Trajectory + Buy (▲) / Sell (▼) Trade Markers Canvas
                            if (res.candles.size >= 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "매매 타점 차트 (▲ 진입 · ▼ 청산)",
                                        fontSize = 9.5.sp,
                                        color = btTokens.textSecondary
                                    )
                                    Text(
                                        text = "총 ${res.trades.size}건 체결",
                                        style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                                        color = btTokens.accentSecondary
                                    )
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(btTokens.controlRadius))
                                        .background(btTokens.surfaceRecessed)
                                        .border(btTokens.borderWidth, btTokens.border, RoundedCornerShape(btTokens.controlRadius))
                                        .padding(8.dp)
                                ) {
                                    val cList = res.candles
                                    val minP = cList.minOf { it.candle.low }
                                    val maxP = cList.maxOf { it.candle.high }
                                    val spanP = (maxP - minP).coerceAtLeast(0.01)
                                    val stepX = size.width / (cList.size - 1).coerceAtLeast(1)
                                    fun py(price: Double): Float = size.height * (1f - ((price - minP) / spanP).toFloat())

                                    val pricePath = Path().apply {
                                        cList.forEachIndexed { i, c ->
                                            val x = i * stepX
                                            val y = py(c.candle.close)
                                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                                        }
                                    }
                                    drawPath(
                                        path = pricePath,
                                        color = btTokens.textSecondary.copy(alpha = 0.65f),
                                        style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
                                    )

                                    val r = 4.2.dp.toPx()
                                    res.trades.forEach { tr ->
                                        val ex = tr.entryIndex.coerceIn(0, cList.lastIndex) * stepX
                                        val ey = py(tr.entryPrice)
                                        val entryTri = Path().apply {
                                            moveTo(ex, ey - r)
                                            lineTo(ex - r * 0.85f, ey + r * 0.85f)
                                            lineTo(ex + r * 0.85f, ey + r * 0.85f)
                                            close()
                                        }
                                        drawPath(entryTri, color = btTokens.signalUp)

                                        val ox = tr.exitIndex.coerceIn(0, cList.lastIndex) * stepX
                                        val oy = py(tr.exitPrice)
                                        val exitTri = Path().apply {
                                            moveTo(ox, oy + r)
                                            lineTo(ox - r * 0.85f, oy - r * 0.85f)
                                            lineTo(ox + r * 0.85f, oy - r * 0.85f)
                                            close()
                                        }
                                        drawPath(exitTri, color = if (tr.isWin) btTokens.accent else btTokens.signalDown)
                                    }
                                }
                            }

                            // Institutional 6-KPI Quantitative Grid (2 rows x 3 cols)
                            val kpiItems = listOf(
                                Triple("승률", "%.1f%%".format(res.winRatePct), btTokens.signalUp),
                                Triple("MDD", "-%.1f%%".format(res.maxDrawdownPct), btTokens.signalDown),
                                Triple("샤프 지수", "%.2f".format(res.sharpeRatio), btTokens.accentSecondary),
                                Triple("손익비", "%.2f".format(res.payoffRatio), btTokens.accent),
                                Triple("PF", "%.2f".format(res.profitFactor), btTokens.textPrimary),
                                Triple("거래수", "${res.totalTrades}회", btTokens.textPrimary)
                            )
                            kpiItems.chunked(3).forEach { rowKpis ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowKpis.forEach { (k, v, col) ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(btTokens.controlRadius))
                                                .background(btTokens.surfaceRecessed)
                                                .border(btTokens.borderWidth, btTokens.border, RoundedCornerShape(btTokens.controlRadius))
                                                .padding(vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(k, fontSize = 9.sp, color = btTokens.textMuted)
                                            Text(v, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = col)
                                        }
                                    }
                                }
                            }

                            // One-Tap Save Combination Strategy directly as Live Alert Rule
                            val chosenForRule = availableModules.filter { it.id in selectedModuleIds }
                            if (chosenForRule.isNotEmpty() && activeStock != null) {
                                Surface(
                                    onClick = {
                                        val combinedClauses = chosenForRule.flatMap { it.entryClauses }
                                        val combinedSpec = ModularConditionSpec(
                                            id = "combo_${System.currentTimeMillis()}",
                                            name = "${activeStock.name.substringBefore(" (")} ${chosenForRule.size}개 ${btCombinator.name} 조합",
                                            description = chosenForRule.joinToString(" ${btCombinator.name} ") { it.name },
                                            sourceTag = ModuleSourceTag.USER_CUSTOM,
                                            iconEmoji = "⚡",
                                            entryCombinator = btCombinator,
                                            entryClauses = combinedClauses,
                                            exitCombinator = LogicalCombinator.OR,
                                            exitClauses = chosenForRule.flatMap { it.exitClauses }.take(3),
                                            recommendedTakeProfitPct = res.config.takeProfitPct,
                                            recommendedStopLossPct = res.config.stopLossPct,
                                            recommendedMaxHoldBars = res.config.maxHoldBars,
                                            exitOnOppositeSignal = true
                                        )
                                        val rule = AlertRule(
                                            name = combinedSpec.name,
                                            scope = RuleScope.SPECIFIC,
                                            targetSymbol = activeStock.symbol,
                                            targetSymbolName = activeStock.name,
                                            timeframe = ChartTimeframe.DAILY,
                                            ruleType = RuleType.CUSTOM_EXPRESSION,
                                            cooldownMinutes = 60,
                                            customExpressionJson = ModularStrategyStore.serializeSpecToJson(combinedSpec),
                                            customExpressionSummary = combinedSpec.entrySummary()
                                        )
                                        onSaveRule(rule)
                                        comboRuleSavedBanner = "✓ '${rule.name}' 실시간 감시 규칙 등록 완료!"
                                    },
                                    shape = RoundedCornerShape(btTokens.controlRadius),
                                    color = btTokens.accent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bt_save_combo_as_alert_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "⚡ 이 ${chosenForRule.size}개 ${btCombinator.name} 조합으로 실시간 알림 켜기",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = btTokens.accentInk
                                        )
                                    }
                                }
                                if (!comboRuleSavedBanner.isNullOrBlank()) {
                                    Text(
                                        text = comboRuleSavedBanner!!,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = btTokens.signalUp
                                    )
                                }
                            }
                        }
                    }

                    // Multi-Combination Side-by-Side Comparison Table
                    if (comboComparisons.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ClaySurface)
                                .border(1.dp, ClayBorder, RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("조합별 성과 비교", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LocalAppTokens.current.accentSecondary)
                                Text("수익률 · 승률 · MDD", fontSize = 10.sp, color = LocalAppTokens.current.textMuted)
                            }
                            HorizontalDivider(color = LocalAppTokens.current.border)
                            comboComparisons.forEachIndexed { idx, row ->
                                val col = if (row.result.totalReturnPct >= 0.0) NeonGreen else NeonRed
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (row.isHighlighted) ClayMint.copy(alpha = 0.6f) else Color.Transparent)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = row.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (row.isHighlighted) BrandPrimary else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("%+.1f%%".format(row.result.totalReturnPct), style = TabularRateBadge.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold), color = col)
                                        Text("%.0f%%".format(row.result.winRatePct), fontSize = 10.5.sp, color = TextSecondary)
                                        Text("-%.1f%%".format(row.result.maxDrawdownPct), fontSize = 10.sp, color = NeonRed)
                                    }
                                }
                                if (idx < comboComparisons.lastIndex) HorizontalDivider(color = ClayBorder.copy(alpha = 0.6f))
                            }
                        }
                    }

                    // Saved Backtest History Ranking (persisted in Room DB)
                    if (savedBacktestRuns.isNotEmpty()) {
                        val hTokens = LocalAppTokens.current
                        val runFmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.KOREA) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themedSurfaceCard()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "저장된 백테스트 이력 (${savedBacktestRuns.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = hTokens.accent
                                )
                                Text(
                                    text = "이력 비우기",
                                    fontSize = 10.sp,
                                    color = hTokens.textMuted,
                                    modifier = Modifier.clickable { onClearSavedBacktestRuns() }
                                )
                            }
                            HorizontalDivider(color = hTokens.border)
                            savedBacktestRuns.take(8).forEachIndexed { idx, run ->
                                val rCol = if (run.totalReturnPct >= 0.0) hTokens.signalUp else hTokens.signalDown
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedBtSymbol = run.symbol }
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${run.stockName.substringBefore(" (")} · ${run.strategyLabel}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = hTokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${runFmt.format(Date(run.executedAtMillis))} · 승률 %.0f%% · 샤프 %.2f · MDD -%.1f%%".format(
                                                run.winRatePct,
                                                run.sharpeRatio,
                                                run.maxDrawdownPct
                                            ),
                                            fontSize = 9.5.sp,
                                            color = hTokens.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "%+.1f%%".format(run.totalReturnPct),
                                        style = TabularRateBadge.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                        color = rCol
                                    )
                                }
                                if (idx < savedBacktestRuns.take(8).lastIndex) {
                                    HorizontalDivider(color = hTokens.border.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }

                // TAB 2: Triggered Alert History Feed
                else -> {
                    val fmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.KOREA) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("실시간 규칙 발동 내역 (${histories.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (unreadCount > 0) {
                                Text(
                                    text = "모두 읽음",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimary,
                                    modifier = Modifier.clickable { onMarkAllAsRead() }
                                )
                            }
                            if (histories.isNotEmpty()) {
                                Text(
                                    text = "전체 삭제",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMuted,
                                    modifier = Modifier.clickable { onClearAllHistories() }
                                )
                            }
                        }
                    }

                    if (histories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ClaySurface)
                                .border(1.dp, ClayBorder, RoundedCornerShape(8.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("아직 발동된 알림이 없습니다.", fontSize = 12.sp, color = TextMuted)
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ClaySurface)
                                .border(1.dp, ClayBorder, RoundedCornerShape(8.dp))
                        ) {
                            histories.forEachIndexed { idx, h ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onMarkAsRead(h.id)
                                            stocks.find { it.symbol == h.symbol }?.let(onSelectStock)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (!h.isRead) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(BrandPrimary))
                                            }
                                            Text(h.stockName, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                            Surface(shape = RoundedCornerShape(3.dp), color = ClayMint) {
                                                Text(h.ruleName, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = BrandPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(h.message, fontSize = 11.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(fmt.format(Date(h.timestamp)), fontSize = 9.5.sp, color = TextMuted)
                                }
                                if (idx < histories.lastIndex) HorizontalDivider(color = ClayBorder.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}
