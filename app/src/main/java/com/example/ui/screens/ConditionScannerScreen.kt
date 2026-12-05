package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AgentGenerationState
import com.example.data.StockDataManager
import com.example.engine.ModularConditionSpec
import com.example.model.RuleType
import com.example.model.Stock
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayIconSphere
import com.example.ui.components.ClayPillButton
import com.example.ui.components.RuleConditionBlueprintCanvas
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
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
import com.example.ui.theme.PriceBadgeInk
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class ScanPreset(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val iconColor: Color,
    val ruleType: RuleType,
    val threshold: Double,
    val param1: Int = 5,
    val param2: Int = 20
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConditionScannerScreen(
    dataManager: StockDataManager,
    onSelectStock: (Stock) -> Unit,
    onAddAlertForRule: (Stock, RuleType) -> Unit,
    customModules: List<ModularConditionSpec> = emptyList(),
    agentState: AgentGenerationState = AgentGenerationState.Idle,
    onGenerateModuleWithAgent: (String) -> Unit = {},
    onClearAgentState: () -> Unit = {},
    onAddAlertForCustomModule: (Stock, ModularConditionSpec) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val presets = remember {
        listOf(
            ScanPreset("p_elliott_3", "엘리엇 3파 급등 포착", "피보나치 1.618x 주도 상승 추진파 진입", Icons.Filled.TrendingUp, NeonGreen, RuleType.ELLIOTT_WAVE_3_IMPULSE, 0.0),
            ScanPreset("p_elliott_4", "엘리엇 4파 눌림목 매수", "1파 고점 상단 지지선 반등 준비", Icons.Filled.ShowChart, NeonCyan, RuleType.ELLIOTT_WAVE_4_PULLBACK, 0.0),
            ScanPreset("p1", "골든크로스 발생", "5일 이평선이 20일선 상향 돌파", Icons.Filled.TrendingUp, NeonGreen, RuleType.MA_GOLDEN_CROSS, 0.0, 5, 20),
            ScanPreset("p2", "RSI 30 이하 과매도", "단기 과매도 반등 유력 구간", Icons.Filled.Bolt, NeonAmber, RuleType.RSI_OVERSOLD, 35.0),
            ScanPreset("p3", "거래량 2배 폭증", "평균 대비 거래량 200% 급증", Icons.Filled.ElectricBolt, NeonCyan, RuleType.VOLUME_SURGE, 1.8),
            ScanPreset("p4", "볼린저밴드 하단 터치", "하단 지지선 저가 매수세 유입", Icons.Filled.FilterAlt, NeonCyan, RuleType.BOLLINGER_LOWER_TOUCH, 0.0),
            ScanPreset("p5", "당일 +2.5% 이상 급등", "강한 장중 모멘텀 급등 종목", Icons.Filled.TrendingUp, NeonGreen, RuleType.CHANGE_RATE_SURGE, 2.0),
            ScanPreset("p6", "데드크로스 경고", "5일선이 20일선 하향 이탈", Icons.Filled.Warning, NeonRed, RuleType.MA_DEAD_CROSS, 0.0, 5, 20)
        )
    }

    var selectedPreset by remember { mutableStateOf(presets.first()) }
    var selectedCustomModule by remember { mutableStateOf<ModularConditionSpec?>(null) }
    var showAgentCreator by remember { mutableStateOf(false) }
    var scannerAgentPrompt by remember { mutableStateOf("") }
    var waitingForScannerAgent by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    var scanResults by remember { mutableStateOf<List<Pair<Stock, String>>>(emptyList()) }
    val candleVersion by dataManager.candleVersion.collectAsStateWithLifecycle()

    fun runActiveScan() {
        val activeCustom = selectedCustomModule
        scanResults = if (activeCustom != null) {
            dataManager.runCustomModuleScan(activeCustom)
        } else {
            dataManager.runPresetScan(
                selectedPreset.ruleType,
                selectedPreset.threshold,
                selectedPreset.param1,
                selectedPreset.param2
            )
        }
    }

    LaunchedEffect(selectedPreset, selectedCustomModule, candleVersion) {
        runActiveScan()
    }

    LaunchedEffect(agentState) {
        if (waitingForScannerAgent && agentState is AgentGenerationState.Success) {
            selectedCustomModule = agentState.module
            showAgentCreator = false
            scannerAgentPrompt = ""
            localError = null
            waitingForScannerAgent = false
            onClearAgentState()
        } else if (waitingForScannerAgent && agentState is AgentGenerationState.Error) {
            waitingForScannerAgent = false
        }
    }

    val quickExamples = remember {
        listOf(
            "RSI 40 이하 + 양봉",
            "거래량 1.5배 이상 돌파",
            "20일선 위 + MACD 상승"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCanvas)
            .padding(16.dp)
            .testTag("condition_scanner_screen")
    ) {
        // Header + Inline Agent Condition Creator Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "실시간 조건 스캐너",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "기본 패턴 및 내 에이전트 조건식으로 즉시 종목을 포착합니다.",
                    fontSize = 11.5.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (showAgentCreator) BrandPrimary else ClaySurfaceBright,
                border = BorderStroke(1.dp, if (showAgentCreator) BrandPrimary else BrandPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clickable {
                        showAgentCreator = !showAgentCreator
                        localError = null
                    }
                    .testTag("scanner_toggle_agent_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = if (showAgentCreator) Icons.Filled.Close else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (showAgentCreator) PriceBadgeInk else BrandPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showAgentCreator) "닫기" else "+ 에이전트 조건식",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showAgentCreator) PriceBadgeInk else BrandPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Collapsible Inline Agent Condition Generator
        AnimatedVisibility(visible = showAgentCreator) {
            ClayCard(
                cornerRadius = 8.dp,
                baseColor = ClaySurface,
                elevation = 0.dp,
                accentBorder = BrandPrimary.copy(alpha = 0.55f),
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Text(
                    text = "AGENT SCAN EXPRESSION",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = BrandPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ClaySurfaceRecessed)
                        .border(1.dp, ClayBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    BasicTextField(
                        value = scannerAgentPrompt,
                        onValueChange = {
                            scannerAgentPrompt = it
                            localError = null
                        },
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp
                        ),
                        cursorBrush = SolidColor(BrandPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_agent_prompt_input"),
                        decorationBox = { innerTextField ->
                            if (scannerAgentPrompt.isEmpty()) {
                                Text(
                                    text = "예: RSI 35 이하이고 거래량 1.5배 이상 돌파",
                                    fontSize = 12.sp,
                                    color = TextMuted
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
                    quickExamples.forEach { ex ->
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = ClaySurfaceBright,
                            border = BorderStroke(1.dp, ClayBorder),
                            modifier = Modifier.clickable {
                                scannerAgentPrompt = ex
                                localError = null
                            }
                        ) {
                            Text(
                                text = ex,
                                fontSize = 10.5.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val isGenerating = agentState is AgentGenerationState.Generating
                ClayPillButton(
                    onClick = {
                        if (scannerAgentPrompt.isBlank()) {
                            localError = "스캔할 조건 설명을 입력해 주세요."
                        } else if (!isGenerating) {
                            localError = null
                            waitingForScannerAgent = true
                            onGenerateModuleWithAgent(scannerAgentPrompt.trim())
                        }
                    },
                    containerColor = BrandPrimary,
                    contentColor = PriceBadgeInk,
                    cornerRadius = 6.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_agent_generate_btn")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = PriceBadgeInk
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = (agentState as AgentGenerationState.Generating).stageLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("조건식 생성 후 즉시 스캔", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                val errMsg = localError ?: (agentState as? AgentGenerationState.Error)?.message
                if (errMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = errMsg, fontSize = 11.sp, color = NeonRed)
                }
            }
        }

        // User's Custom Agent Condition Modules (shared with Backtest & RuleBuilder)
        if (customModules.isNotEmpty()) {
            Text(
                text = "내 에이전트 조건식 (${customModules.size})",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = BrandPrimary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(customModules.reversed()) { mod ->
                    val isSelected = selectedCustomModule?.id == mod.id
                    ClayCard(
                        modifier = Modifier
                            .width(196.dp)
                            .testTag("scanner_custom_card_${mod.id}"),
                        cornerRadius = 8.dp,
                        baseColor = if (isSelected) ClayMint else ClaySurface,
                        elevation = 0.dp,
                        accentBorder = if (isSelected) BrandPrimary else ClayBorder,
                        onClick = { selectedCustomModule = mod },
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = BrandPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = mod.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSelected) BrandPrimary else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mod.entrySummary(),
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Built-in Presets Horizontal Carousel
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(presets) { preset ->
                val isSelected = selectedCustomModule == null && preset.id == selectedPreset.id
                ClayCard(
                    modifier = Modifier
                        .width(176.dp)
                        .testTag("preset_card_${preset.id}"),
                    cornerRadius = 8.dp,
                    baseColor = if (isSelected) ClaySky else ClaySurface,
                    elevation = 0.dp,
                    accentBorder = if (isSelected) BrandPrimary else null,
                    onClick = {
                        selectedCustomModule = null
                        selectedPreset = preset
                    },
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClayIconSphere(color = preset.iconColor, size = 24.dp) {
                            Icon(imageVector = preset.icon, contentDescription = null, tint = PriceBadgeInk, modifier = Modifier.size(13.dp))
                        }
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = preset.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (isSelected) BrandPrimary else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = preset.description,
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Visual Blueprint of Active Scan Condition
        val activeCustom = selectedCustomModule
        ClayCard(
            cornerRadius = 8.dp,
            baseColor = ClaySurfaceBright,
            elevation = 0.dp,
            contentPadding = PaddingValues(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RuleConditionBlueprintCanvas(
                ruleType = if (activeCustom != null) RuleType.CUSTOM_EXPRESSION else selectedPreset.ruleType,
                thresholdValue = activeCustom?.recommendedTakeProfitPct ?: selectedPreset.threshold,
                param1 = activeCustom?.entryClauses?.size ?: selectedPreset.param1,
                param2 = activeCustom?.recommendedMaxHoldBars ?: selectedPreset.param2,
                modifier = Modifier.fillMaxWidth().height(64.dp)
            )
            if (activeCustom != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${activeCustom.name}: ${activeCustom.entrySummary()}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NeonGreen,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Action & Scan Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "포착 결과 ", fontSize = 12.5.sp, color = TextSecondary)
                Surface(shape = RoundedCornerShape(5.dp), color = ClaySky) {
                    Text(
                        text = "${scanResults.size}개 종목",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            ClayPillButton(
                onClick = { runActiveScan() },
                containerColor = BrandPrimary,
                contentColor = PriceBadgeInk,
                cornerRadius = 6.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                modifier = Modifier.testTag("refresh_scan_btn")
            ) {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("실시간 재스캔", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }

        if (scanResults.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                ClayCard(cornerRadius = 10.dp, baseColor = ClaySurface, elevation = 0.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(14.dp)) {
                        ClayIconSphere(color = BrandPrimary, size = 40.dp) {
                            Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, tint = PriceBadgeInk, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "현재 조건에 부합하는 종목이 없습니다.", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(text = "시세가 변동되면 자동으로 조건이 재검사됩니다.", fontSize = 11.5.sp, color = TextMuted)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(scanResults) { (stock, message) ->
                    ClayCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_result_item_${stock.symbol}"),
                        cornerRadius = 8.dp,
                        baseColor = ClaySurface,
                        elevation = 0.dp,
                        onClick = { onSelectStock(stock) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = stock.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(shape = RoundedCornerShape(4.dp), color = ClaySky) {
                                        Text(
                                            text = stock.market.name,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandPrimary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = message, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = NeonGreen)
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                val priceStr = if (stock.market.isUsdPriced) {
                                    "$%,.2f".format(stock.currentPrice)
                                } else {
                                    "%,.0f원".format(stock.currentPrice)
                                }
                                Text(text = priceStr, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TextPrimary)
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (stock.isRising) ClayMint else ClayCoral
                                ) {
                                    Text(
                                        text = "%+,.2f%%".format(stock.changeRate),
                                        style = TabularRateBadge,
                                        color = if (stock.isRising) NeonGreen else NeonRed,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                ClayPillButton(
                                    onClick = {
                                        val mod = selectedCustomModule
                                        if (mod != null) {
                                            onAddAlertForCustomModule(stock, mod)
                                        } else {
                                            onAddAlertForRule(stock, selectedPreset.ruleType)
                                        }
                                    },
                                    containerColor = BrandPrimary,
                                    contentColor = PriceBadgeInk,
                                    cornerRadius = 6.dp,
                                    elevation = 0.dp,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(imageVector = Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("알림 등록", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
