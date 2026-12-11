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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AgentGenerationState
import com.example.ai.ConditionModuleAgent
import com.example.data.StockDataManager
import com.example.engine.BacktestEvaluationInput
import com.example.engine.ModularConditionSpec
import com.example.model.CalculatedCandle
import com.example.model.RuleType
import com.example.model.Stock
import com.example.model.formatAssetPrice
import com.example.ui.components.DrawingBranchConnector
import com.example.ui.components.ambitiousEntrance
import com.example.ui.components.glacialCard
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.themedSurfaceCard
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.GlacialWideSubtitle
import com.example.ui.theme.GlacialWideTitle
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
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

enum class ChecklistMetricType(val label: String, val defaultVal: String) {
    CHANGE_RATE("등락률(%)", "1.0"),
    RSI14("RSI(14)", "40"),
    VOLUME_RATIO("거래량 배수", "1.5"),
    MA5_VS_MA20("5일선 > 20일선", "0"),
    BOLLINGER_LOWER("볼린저 하단 터치", "0"),
    MACD_BULL("MACD > Signal", "0")
}

private data class ChecklistClauseItem(
    val id: String,
    val label: String,
    val metric: ChecklistMetricType,
    val isLte: Boolean,
    val threshold: Double,
    val enabled: Boolean,
    val isCustom: Boolean = false,
    val customSpec: ModularConditionSpec? = null
)

/**
 * STOCKY v2.0 — Condition Checklist Stock List (NO Treemap):
 * - Drawing-Animated '조건식 체크리스트' button selecting how many conditions to combine with AND
 * - Inline '+' custom condition creator (structured + Korean natural language)
 * - Pure stock-name list showing ONLY stocks satisfying ALL checked AND conditions
 * - Tapping any stock navigates straight to Chart Page with matched indicators visualized
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConditionScannerScreen(
    dataManager: StockDataManager,
    onSelectStock: (Stock) -> Unit,
    onAddAlertForRule: (Stock, RuleType) -> Unit = { _, _ -> },
    customModules: List<ModularConditionSpec> = emptyList(),
    agentState: AgentGenerationState = AgentGenerationState.Idle,
    onGenerateModuleWithAgent: (String) -> Unit = {},
    onClearAgentState: () -> Unit = {},
    onAddAlertForCustomModule: (Stock, ModularConditionSpec) -> Unit = { _, _ -> },
    onSelectStockWithIndicators: (
        stock: Stock,
        checkedLabels: List<String>,
        highlightBB: Boolean,
        highlightRsi: Boolean,
        highlightMacd: Boolean
    ) -> Unit = { s, _, _, _, _ -> onSelectStock(s) },
    modifier: Modifier = Modifier
) {
    val stocks by dataManager.stocks.collectAsStateWithLifecycle()
    val candleVersion by dataManager.candleVersion.collectAsStateWithLifecycle()

    val checklist = remember {
        mutableStateListOf(
            ChecklistClauseItem("c_ma", "5일 이평선 > 20일 이평선 (정배열)", ChecklistMetricType.MA5_VS_MA20, false, 0.0, enabled = false),
            ChecklistClauseItem("c_vol", "거래량 ≥ 20일 평균 1.5배", ChecklistMetricType.VOLUME_RATIO, false, 1.5, enabled = false),
            ChecklistClauseItem("c_rsi", "RSI(14) ≤ 35.0 (과매도)", ChecklistMetricType.RSI14, true, 35.0, enabled = false),
            ChecklistClauseItem("c_chg_up", "당일 등락률 ≥ +1.0%", ChecklistMetricType.CHANGE_RATE, false, 1.0, enabled = true),
            ChecklistClauseItem("c_bb", "볼린저 하단 밴드(-2σ) 터치", ChecklistMetricType.BOLLINGER_LOWER, true, 0.0, enabled = false),
            ChecklistClauseItem("c_macd", "MACD > Signal 상향 모멘텀", ChecklistMetricType.MACD_BULL, false, 0.0, enabled = false)
        )
    }

    var checklistOpen by remember { mutableStateOf(true) }
    var checklistAnimKey by remember { mutableIntStateOf(1) }
    var addFormOpen by remember { mutableStateOf(false) }

    var newMetric by remember { mutableStateOf(ChecklistMetricType.RSI14) }
    var newIsLte by remember { mutableStateOf(true) }
    var newThresholdText by remember { mutableStateOf("40") }
    var newNaturalText by remember { mutableStateOf("") }

    fun evaluateClause(stock: Stock, candles: List<CalculatedCandle>, clause: ChecklistClauseItem): Pair<Boolean, String> {
        if (clause.customSpec != null && candles.size >= 2) {
            val prev = candles[candles.lastIndex - 1]
            val curr = candles.last()
            val input = BacktestEvaluationInput(
                stock = stock,
                barIndex = candles.lastIndex,
                prev = prev,
                current = curr,
                lookbackCandles = candles,
                inPosition = false,
                entryPrice = 0.0,
                barsHeld = 0,
                unrealizedReturnPct = 0.0
            )
            val pass = clause.customSpec.evaluateEntry(input)
            return pass to clause.customSpec.name
        }
        val latest = candles.lastOrNull()
        val ind = latest?.indicators
        return when (clause.metric) {
            ChecklistMetricType.CHANGE_RATE -> {
                val cr = stock.changeRate
                val pass = if (clause.isLte) cr <= clause.threshold else cr >= clause.threshold
                pass to "%+.2f%%".format(cr)
            }
            ChecklistMetricType.RSI14 -> {
                val rsi = ind?.rsi14 ?: (50.0 + stock.changeRate * 3.2).coerceIn(15.0, 85.0)
                val pass = if (clause.isLte) rsi <= clause.threshold else rsi >= clause.threshold
                pass to "RSI %.1f".format(rsi)
            }
            ChecklistMetricType.VOLUME_RATIO -> {
                val avgV = ind?.volumeMa20
                val ratio = if (latest != null && avgV != null && avgV > 0.0) {
                    latest.candle.volume.toDouble() / avgV
                } else {
                    if (stock.volume > 0L) (1.0 + kotlin.math.abs(stock.changeRate) * 0.25) else 1.0
                }
                val pass = if (clause.isLte) ratio <= clause.threshold else ratio >= clause.threshold
                pass to "거래량 %.1f×".format(ratio)
            }
            ChecklistMetricType.MA5_VS_MA20 -> {
                val ma5 = ind?.ma5
                val ma20 = ind?.ma20
                val isBull = if (ma5 != null && ma20 != null) ma5 > ma20 else stock.changeRate > 0.0
                val pass = if (clause.isLte) !isBull else isBull
                pass to if (isBull) "정배열" else "역배열"
            }
            ChecklistMetricType.BOLLINGER_LOWER -> {
                val bbL = ind?.bollingerLower
                val touched = if (latest != null && bbL != null) latest.candle.close <= bbL * 1.01 else stock.changeRate <= -2.5
                touched to if (touched) "BB하단" else "밴드내"
            }
            ChecklistMetricType.MACD_BULL -> {
                val hist = ind?.macdHist
                val bull = if (hist != null) hist > 0.0 else stock.changeRate > 0.5
                val pass = if (clause.isLte) !bull else bull
                pass to if (bull) "MACD+" else "MACD-"
            }
        }
    }

    val checkedClauses = checklist.filter { it.enabled }

    val matchedEntries = remember(stocks, candleVersion, checklist.toList()) {
        stocks.mapNotNull { stock ->
            val candles = dataManager.getLatestCandlesForEvaluation(stock.symbol)
            if (checkedClauses.isEmpty()) {
                stock to "RSI/거래량 전체 표시"
            } else {
                val evals = checkedClauses.map { evaluateClause(stock, candles, it) }
                if (evals.all { it.first }) {
                    val summary = evals.take(3).joinToString(" · ") { it.second }
                    stock to summary
                } else {
                    null
                }
            }
        }
    }

    val pal = LocalExpressivePalette.current
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("condition_scanner_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Glacial Nordic Wide-Tracked Header (Ambitious Entrance)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .ambitiousEntrance(order = 0),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "△  AND SCANNER",
                    style = GlacialMicroMono.copy(fontSize = 9.sp),
                    color = GlacialFrostLine.copy(alpha = 0.72f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "조건식 종목 리스트",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.4.sp,
                    color = GlacialFrostLine
                )
                Text(
                    text = "선택한 AND 조건을 모두 충족하는 종목만 표시",
                    fontSize = 11.sp,
                    color = pal.textSub
                )
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(0.8.dp, GlacialFrostLine.copy(alpha = 0.30f))
            ) {
                Text(
                    text = "${matchedEntries.size} MATCHED",
                    style = GlacialMicroMono.copy(fontSize = 9.sp),
                    color = GlacialFrostLine,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Drawing-Animated Condition Checklist Trigger Button (Ambitious Entrance)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .ambitiousEntrance(order = 1)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glacialCard(cornerRadius = 8.dp, highlighted = checklistOpen)
                    .clickable {
                        checklistOpen = !checklistOpen
                        if (checklistOpen) checklistAnimKey++ else addFormOpen = false
                    }
                    .testTag("condition_checklist_toggle_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "조건식 체크리스트",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = BrandPrimary
                            ) {
                                Text(
                                    text = if (checkedClauses.isNotEmpty()) "${checkedClauses.size}개 AND" else "전체",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PriceBadgeInk,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (checkedClauses.isNotEmpty()) {
                                checkedClauses.joinToString(" · ") { it.label }
                            } else {
                                "조건 미선택 (전체 종목 표시)"
                            },
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (checklistOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = BrandPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Drawing Animation Expandable Checklist Drawer
            AnimatedVisibility(
                visible = checklistOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DrawingBranchConnector(triggerKey = checklistAnimKey, originXFraction = 0.5f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .themedSurfaceCard(highlighted = true)
                    ) {
                        // Checklist Toolbar + '+' Add Condition Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ClaySurface)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AND 조건 선택 (다중 결합)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = BrandPrimary
                            )
                            Surface(
                                onClick = { addFormOpen = !addFormOpen },
                                shape = RoundedCornerShape(4.dp),
                                color = BrandPrimary,
                                modifier = Modifier.testTag("checklist_add_condition_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (addFormOpen) Icons.Filled.Close else Icons.Filled.Add,
                                        contentDescription = "조건 추가",
                                        tint = PriceBadgeInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (addFormOpen) "닫기" else "조건 추가",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PriceBadgeInk
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = ClayBorder)

                        // Inline '+' Add Custom Condition Form
                        AnimatedVisibility(visible = addFormOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ClayCanvas)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    ChecklistMetricType.entries.forEach { m ->
                                        val active = newMetric == m
                                        Surface(
                                            onClick = {
                                                newMetric = m
                                                newThresholdText = m.defaultVal
                                                newIsLte = m == ChecklistMetricType.RSI14 || m == ChecklistMetricType.BOLLINGER_LOWER
                                            },
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (active) ClaySky else ClaySurface,
                                            border = BorderStroke(1.dp, if (active) BrandPrimary else ClayBorder)
                                        ) {
                                            Text(
                                                text = m.label,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) BrandPrimary else TextSecondary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { newIsLte = !newIsLte },
                                        shape = RoundedCornerShape(4.dp),
                                        color = ClaySurfaceBright,
                                        border = BorderStroke(1.dp, ClayBorder)
                                    ) {
                                        Text(
                                            text = if (newIsLte) "≤ 이하" else "≥ 이상",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(72.dp)
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(ClaySurfaceRecessed)
                                            .border(1.dp, ClayBorder, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        BasicTextField(
                                            value = newThresholdText,
                                            onValueChange = { newThresholdText = it },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                            cursorBrush = SolidColor(BrandPrimary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(ClaySurfaceRecessed)
                                            .border(1.dp, ClayBorder, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        BasicTextField(
                                            value = newNaturalText,
                                            onValueChange = { newNaturalText = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = TextPrimary, fontSize = 11.sp),
                                            cursorBrush = SolidColor(BrandPrimary),
                                            modifier = Modifier.fillMaxWidth().testTag("checklist_natural_input"),
                                            decorationBox = { inner ->
                                                if (newNaturalText.isEmpty()) {
                                                    Text("또는 자연어 (예: RSI 45 이하)", fontSize = 10.sp, color = TextMuted)
                                                }
                                                inner()
                                            }
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            val nat = newNaturalText.trim()
                                            if (nat.isNotEmpty()) {
                                                val spec = ConditionModuleAgent.buildOnDeviceConditionSpec(nat)
                                                checklist.add(
                                                    0,
                                                    ChecklistClauseItem(
                                                        id = "c_nat_${System.currentTimeMillis()}",
                                                        label = "${spec.name} (${spec.entrySummary()})",
                                                        metric = ChecklistMetricType.RSI14,
                                                        isLte = true,
                                                        threshold = 0.0,
                                                        enabled = true,
                                                        isCustom = true,
                                                        customSpec = spec
                                                    )
                                                )
                                                newNaturalText = ""
                                            } else {
                                                val v = newThresholdText.toDoubleOrNull() ?: 0.0
                                                val sym = if (newIsLte) "≤" else "≥"
                                                val lbl = when (newMetric) {
                                                    ChecklistMetricType.CHANGE_RATE -> "당일 등락률 $sym ${if (v >= 0) "+" else ""}$v%"
                                                    ChecklistMetricType.RSI14 -> "RSI(14) $sym $v"
                                                    ChecklistMetricType.VOLUME_RATIO -> "거래량 $sym 20일 평균 ${v}배"
                                                    ChecklistMetricType.MA5_VS_MA20 -> if (newIsLte) "5일선 < 20일선 (역배열)" else "5일선 > 20일선 (정배열)"
                                                    ChecklistMetricType.BOLLINGER_LOWER -> "볼린저 하단 밴드(-2σ) 터치"
                                                    ChecklistMetricType.MACD_BULL -> if (newIsLte) "MACD < Signal 하향" else "MACD > Signal 상향"
                                                }
                                                checklist.add(
                                                    0,
                                                    ChecklistClauseItem(
                                                        id = "c_usr_${System.currentTimeMillis()}",
                                                        label = lbl,
                                                        metric = newMetric,
                                                        isLte = newIsLte,
                                                        threshold = v,
                                                        enabled = true,
                                                        isCustom = true
                                                    )
                                                )
                                            }
                                            addFormOpen = false
                                        },
                                        shape = RoundedCornerShape(4.dp),
                                        color = BrandPrimary,
                                        modifier = Modifier.testTag("checklist_submit_add_btn")
                                    ) {
                                        Text(
                                            text = "추가",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = PriceBadgeInk,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = ClayBorder)
                            }
                        }

                        // Condition Checkboxes List
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 195.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            checklist.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            checklist[index] = item.copy(enabled = !item.enabled)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("checklist_row_${item.id}"),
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
                                                .size(17.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (item.enabled) BrandPrimary else ClayCanvas)
                                                .border(1.dp, if (item.enabled) BrandPrimary else ClayBorder, RoundedCornerShape(3.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.enabled) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = PriceBadgeInk,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (item.enabled) FontWeight.Bold else FontWeight.Medium,
                                            color = if (item.enabled) TextPrimary else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (item.enabled) {
                                            Surface(shape = RoundedCornerShape(3.dp), color = ClayMint) {
                                                Text(
                                                    text = "AND",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = BrandPrimary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        if (item.isCustom) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "삭제",
                                                tint = TextMuted,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clickable { checklist.removeAt(index) }
                                            )
                                        }
                                    }
                                }
                                if (index < checklist.lastIndex) {
                                    HorizontalDivider(color = ClayBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Matched Stocks Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("조건 모두 충족 종목", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ClayMint,
                    border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${matchedEntries.size}개 종목",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text("종목 탭 → 지표 시각화 차트", fontSize = 10.sp, color = TextMuted)
        }

        // Pure Filtered Stock-Names List (NO Treemap!)
        if (matchedEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ClaySurface)
                    .border(1.dp, ClayBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "선택한 ${checkedClauses.size}개 AND 조건을 모두 만족하는 종목이 없습니다.",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "위 조건식 체크리스트에서 일부 조건을 해제하거나 기준을 조정해 보세요.",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .ambitiousEntrance(order = 2)
                    .glacialCard(cornerRadius = 10.dp)
                    .testTag("condition_matched_stock_list"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 90.dp)
            ) {
                items(matchedEntries, key = { it.first.symbol }) { (stock, metSummary) ->
                    val isUp = stock.changeRate >= 0.0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val labels = checkedClauses.map { it.label }
                                val hasBB = checkedClauses.any { it.metric == ChecklistMetricType.BOLLINGER_LOWER }
                                val hasRsi = checkedClauses.any { it.metric == ChecklistMetricType.RSI14 }
                                val hasMacd = checkedClauses.any { it.metric == ChecklistMetricType.MACD_BULL }
                                onSelectStockWithIndicators(stock, labels, hasBB, hasRsi, hasMacd)
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .testTag("matched_stock_row_${stock.symbol}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stock.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(shape = RoundedCornerShape(3.dp), color = ClaySky) {
                                    Text(
                                        text = stock.market.name,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandPrimary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (checkedClauses.isNotEmpty()) {
                                    "✓ ${checkedClauses.size}/${checkedClauses.size} 충족 · $metSummary"
                                } else {
                                    metSummary
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = NeonGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (stock.currentPrice > 0.0) {
                                Text(
                                    text = formatAssetPrice(stock.currentPrice, stock.market),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "%+.2f%%".format(stock.changeRate),
                                style = TabularRateBadge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = if (isUp) NeonGreen else NeonRed
                            )
                        }
                    }
                    HorizontalDivider(color = ClayBorder.copy(alpha = 0.65f))
                }
            }
        }
    }
}
