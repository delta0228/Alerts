package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StockDataManager
import com.example.model.RuleType
import com.example.model.Stock
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayIconSphere
import com.example.ui.components.ClayPillButton
import com.example.ui.components.RuleConditionBlueprintCanvas
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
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

@Composable
fun ConditionScannerScreen(
    dataManager: StockDataManager,
    onSelectStock: (Stock) -> Unit,
    onAddAlertForRule: (Stock, RuleType) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember {
        listOf(
            ScanPreset("p_elliott_3", "🌊 엘리엇 3파 급등 포착", "피보나치 1.618x 주도 상승 추진파 진입", Icons.Filled.TrendingUp, NeonGreen, RuleType.ELLIOTT_WAVE_3_IMPULSE, 0.0),
            ScanPreset("p_elliott_4", "🌊 엘리엇 4파 눌림목 매수", "1파 고점 상단 지지선 반등 준비", Icons.Filled.ShowChart, NeonCyan, RuleType.ELLIOTT_WAVE_4_PULLBACK, 0.0),
            ScanPreset("p1", "골든크로스 발생", "5일 이평선이 20일선 상향 돌파", Icons.Filled.TrendingUp, NeonGreen, RuleType.MA_GOLDEN_CROSS, 0.0, 5, 20),
            ScanPreset("p2", "RSI 30 이하 과매도", "단기 과매도 반등 유력 구간", Icons.Filled.Bolt, NeonAmber, RuleType.RSI_OVERSOLD, 35.0),
            ScanPreset("p3", "거래량 2배 폭증", "평균 대비 거래량 200% 급증", Icons.Filled.ElectricBolt, NeonCyan, RuleType.VOLUME_SURGE, 1.8),
            ScanPreset("p4", "볼린저밴드 하단 터치", "하단 지지선 저가 매수세 유입", Icons.Filled.FilterAlt, NeonCyan, RuleType.BOLLINGER_LOWER_TOUCH, 0.0),
            ScanPreset("p5", "당일 +2.5% 이상 급등", "강한 장중 모멘텀 급등 종목", Icons.Filled.TrendingUp, NeonGreen, RuleType.CHANGE_RATE_SURGE, 2.0),
            ScanPreset("p6", "데드크로스 경고", "5일선이 20일선 하향 이탈", Icons.Filled.Warning, NeonRed, RuleType.MA_DEAD_CROSS, 0.0, 5, 20)
        )
    }

    var selectedPreset by remember { mutableStateOf(presets.first()) }
    var scanResults by remember { mutableStateOf<List<Pair<Stock, String>>>(emptyList()) }
    val candleVersion by dataManager.candleVersion.collectAsStateWithLifecycle()

    LaunchedEffect(selectedPreset, candleVersion) {
        scanResults = dataManager.runPresetScan(
            selectedPreset.ruleType,
            selectedPreset.threshold,
            selectedPreset.param1,
            selectedPreset.param2
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCanvas)
            .padding(16.dp)
            .testTag("condition_scanner_screen")
    ) {
        Text(
            text = "실시간 온디바이스 조건 검색기",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = "선택한 패턴 도해를 기준으로 기기 내부에서 즉시 종목을 포착합니다.",
            fontSize = 12.sp,
            color = TextSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        // Presets Horizontal Carousel
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(presets) { preset ->
                val isSelected = preset.id == selectedPreset.id
                ClayCard(
                    modifier = Modifier
                        .width(184.dp)
                        .testTag("preset_card_${preset.id}"),
                    cornerRadius = 20.dp,
                    baseColor = if (isSelected) ClaySky else ClaySurface,
                    elevation = if (isSelected) 7.dp else 4.dp,
                    accentBorder = if (isSelected) BrandPrimary else null,
                    onClick = {
                        selectedPreset = preset
                        scanResults = dataManager.runPresetScan(
                            preset.ruleType,
                            preset.threshold,
                            preset.param1,
                            preset.param2
                        )
                    },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClayIconSphere(color = preset.iconColor, size = 28.dp) {
                            Icon(imageVector = preset.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = preset.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSelected) BrandPrimary else TextPrimary,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = preset.description,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Drawing UX: Visual Blueprint of Selected Scan Pattern
        ClayCard(
            cornerRadius = 20.dp,
            baseColor = ClaySurfaceBright,
            elevation = 5.dp,
            contentPadding = PaddingValues(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RuleConditionBlueprintCanvas(
                ruleType = selectedPreset.ruleType,
                thresholdValue = selectedPreset.threshold,
                param1 = selectedPreset.param1,
                param2 = selectedPreset.param2,
                modifier = Modifier.fillMaxWidth().height(72.dp)
            )
        }

        // Action & Scan Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "포착 결과 ", fontSize = 13.sp, color = TextSecondary)
                Surface(shape = RoundedCornerShape(10.dp), color = ClaySky) {
                    Text(
                        text = "${scanResults.size}개 종목",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            ClayPillButton(
                onClick = {
                    scanResults = dataManager.runPresetScan(
                        selectedPreset.ruleType,
                        selectedPreset.threshold,
                        selectedPreset.param1,
                        selectedPreset.param2
                    )
                },
                containerColor = BrandPrimary,
                contentColor = Color.White,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("refresh_scan_btn")
            ) {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("실시간 재스캔", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (scanResults.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                ClayCard(cornerRadius = 24.dp, baseColor = ClaySurfaceBright, elevation = 6.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                        ClayIconSphere(color = BrandPrimary, size = 48.dp) {
                            Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "현재 조건에 부합하는 종목이 없습니다.", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(text = "시세가 변동되면 자동으로 조건이 재검사됩니다.", fontSize = 12.sp, color = TextMuted)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(scanResults) { (stock, message) ->
                    ClayCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_result_item_${stock.symbol}"),
                        cornerRadius = 22.dp,
                        baseColor = ClaySurface,
                        elevation = 6.dp,
                        onClick = { onSelectStock(stock) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = stock.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(shape = RoundedCornerShape(8.dp), color = ClaySky) {
                                        Text(
                                            text = stock.market.name,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = message, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = NeonGreen)
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "%,.0f원".format(stock.currentPrice), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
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
                                    onClick = { onAddAlertForRule(stock, selectedPreset.ruleType) },
                                    containerColor = BrandPrimary,
                                    contentColor = Color.White,
                                    cornerRadius = 12.dp,
                                    elevation = 3.dp,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(imageVector = Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("알림 등록", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
