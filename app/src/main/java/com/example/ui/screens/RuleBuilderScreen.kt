package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StockDataManager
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
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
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
    onSaveRule: (AlertRule) -> Unit,
    onOpenBacktest: (Stock?, RuleType?) -> Unit = { _, _ -> },
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var ruleName by remember {
        mutableStateOf(
            if (initialStock != null && initialRuleType != null) {
                "${initialStock.name} ${initialRuleType.title}"
            } else if (initialStock != null) {
                "${initialStock.name} 온디바이스 알림"
            } else {
                "맞춤형 기술 지표 알림"
            }
        )
    }

    var selectedScope by remember {
        mutableStateOf(if (initialStock != null) RuleScope.SPECIFIC else RuleScope.ALL_KOSPI)
    }

    var selectedStock by remember { mutableStateOf(initialStock ?: stocks.firstOrNull()) }
    var selectedTimeframe by remember { mutableStateOf(ChartTimeframe.M5) }
    var selectedCategory by remember {
        mutableStateOf(initialRuleType?.category ?: RuleCategory.MOVING_AVERAGE)
    }
    var selectedRuleType by remember {
        mutableStateOf(initialRuleType ?: RuleType.MA_GOLDEN_CROSS)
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

    Scaffold(
        containerColor = ClayCanvas,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "온디바이스 알림 규칙 빌더",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .claySurface(cornerRadius = 18.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                            .testTag("rule_builder_back_btn")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onOpenBacktest(selectedStock, selectedRuleType) },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .claySurface(cornerRadius = 18.dp, baseColor = ClaySky, elevation = 4.dp)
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
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .claySurface(cornerRadius = 24.dp, baseColor = ClaySurfaceBright, elevation = 8.dp)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayPillButton(
                        onClick = {
                            testScanResults = dataManager.runPresetScan(
                                ruleType = selectedRuleType,
                                threshold = thresholdValue,
                                param1 = param1,
                                param2 = param2
                            )
                        },
                        containerColor = ClayButter,
                        contentColor = TextPrimary,
                        cornerRadius = 16.dp,
                        modifier = Modifier.weight(1f).testTag("test_rule_btn")
                    ) {
                        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("조건 테스트", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    ClayPillButton(
                        onClick = {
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
                        },
                        containerColor = BrandPrimary,
                        contentColor = Color.White,
                        cornerRadius = 16.dp,
                        modifier = Modifier.weight(1.3f).testTag("save_rule_submit_btn")
                    ) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("규칙 저장 및 활성화", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySurfaceRecessed)
            ) {
                OutlinedTextField(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    label = { Text("알림 규칙 이름", color = TextSecondary) },
                    placeholder = { Text("예: 삼성전자 5일선 골든크로스", color = TextMuted) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("rule_name_input"),
                    singleLine = true
                )
            }

            ClaySectionCard(title = "1. 감시 대상 범위 (Target Scope)") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleScope.values().forEach { scope ->
                        val isSelected = selectedScope == scope
                        ClayChip(
                            selected = isSelected,
                            onClick = { selectedScope = scope },
                            selectedColor = BrandPrimary,
                            unselectedColor = ClaySurfaceBright,
                            selectedContentColor = Color.White,
                            unselectedContentColor = TextSecondary,
                            cornerRadius = 14.dp,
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
                                    if (selectedRuleType == RuleType.PRICE_ABOVE || selectedRuleType == RuleType.PRICE_BELOW) {
                                        thresholdValue = stock.currentPrice
                                    }
                                },
                                selectedColor = BrandPrimary,
                                unselectedColor = ClaySurfaceBright,
                                selectedContentColor = Color.White,
                                unselectedContentColor = TextSecondary,
                                cornerRadius = 12.dp,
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
                    ChartTimeframe.values().forEach { tf ->
                        val isSelected = selectedTimeframe == tf
                        ClayChip(
                            selected = isSelected,
                            onClick = { selectedTimeframe = tf },
                            selectedColor = BrandPrimary,
                            unselectedColor = ClaySurfaceBright,
                            selectedContentColor = Color.White,
                            unselectedContentColor = TextSecondary,
                            cornerRadius = 12.dp,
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

            ClaySectionCard(title = "3. 발동 조건 유형 (Trigger Condition)") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleCategory.values().forEach { cat ->
                        val isSelected = selectedCategory == cat
                        ClayChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategory = cat
                                val firstInCat = RuleType.values().firstOrNull { it.category == cat }
                                if (firstInCat != null) selectedRuleType = firstInCat
                            },
                            selectedColor = ClaySky,
                            unselectedColor = ClaySurfaceBright,
                            selectedContentColor = BrandPrimary,
                            unselectedContentColor = TextSecondary,
                            cornerRadius = 14.dp,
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

                val availableTypes = RuleType.values().filter { it.category == selectedCategory }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableTypes.forEach { type ->
                        val isSelected = selectedRuleType == type
                        ClayCard(
                            modifier = Modifier.fillMaxWidth().testTag("rule_type_card_${type.name}"),
                            cornerRadius = 16.dp,
                            baseColor = if (isSelected) ClaySky else ClaySurfaceBright,
                            elevation = if (isSelected) 5.dp else 3.dp,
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
                                .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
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
                                    .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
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
                                    .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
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
                                .clayRecessed(cornerRadius = 14.dp, baseColor = ClaySky.copy(alpha = 0.65f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "🌊 온디바이스 엘리엇 파동 3대 원칙 및 피보나치(1.618x / 38.2%) 공식을 실시간으로 적용합니다.",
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

            ClaySectionCard(title = "5. 중복 알림 방지 쿨다운 (Cooldown)") {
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
                            selectedContentColor = Color.White,
                            unselectedContentColor = TextSecondary,
                            cornerRadius = 12.dp,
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
                    cornerRadius = 20.dp,
                    baseColor = ClayButter,
                    elevation = 6.dp,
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
private fun ClaySectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    ClayCard(
        cornerRadius = 22.dp,
        baseColor = ClaySurface,
        elevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}
