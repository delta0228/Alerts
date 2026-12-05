package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.LongShortAgentState
import com.example.ai.LongShortRecommendation
import com.example.ai.LongShortStrategyAgent
import com.example.ai.RecommendedPosition
import com.example.ai.StrategyContextOption
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.Stock
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.ChartVolumeAvg
import com.example.ui.theme.ChartVolumeTotal
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayButter
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PriceBadgeBg
import com.example.ui.theme.PriceBadgeInk
import com.example.ui.theme.TabularPriceMedium
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private data class IndicatorRowData(
    val name: String,
    val valueText: String,
    val verdictText: String,
    val sentiment: Int // -1 bearish, 0 neutral, +1 bullish
)

private data class PivotLevels(
    val r3: Double,
    val r2: Double,
    val r1: Double,
    val pivot: Double,
    val s1: Double,
    val s2: Double,
    val s3: Double
)

@Composable
fun GrowwTechnicalsOverviewTab(
    stock: Stock,
    candles: List<CalculatedCandle>,
    selectedTimeframe: ChartTimeframe,
    onTimeframeSelected: (ChartTimeframe) -> Unit,
    agentState: LongShortAgentState,
    onRunRecommendation: (Set<StrategyContextOption>) -> Unit,
    onApplyToBacktest: (LongShortRecommendation) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Vanilla (emptySet) by default — user can toggle indicator options at will
    var selectedOptions by remember(stock.symbol) {
        mutableStateOf<Set<StrategyContextOption>>(emptySet())
    }
    var showContextPreview by remember { mutableStateOf(false) }

    var summaryExpanded by remember { mutableStateOf(true) }
    var indicatorsExpanded by remember { mutableStateOf(true) }
    var supportResistanceExpanded by remember { mutableStateOf(true) }

    val isUS = stock.market.isUsdPriced
    val activeRec = (agentState as? LongShortAgentState.Success)
        ?.recommendation
        ?.takeIf { it.symbol == stock.symbol }

    val indicatorRows = remember(stock, candles) {
        buildIndicatorRows(stock, candles)
    }

    val (bearishCount, neutralCount, bullishCount) = remember(indicatorRows, activeRec) {
        val b = indicatorRows.count { it.sentiment < 0 }
        val n = indicatorRows.count { it.sentiment == 0 }
        val u = indicatorRows.count { it.sentiment > 0 }
        // If user ran an explicit recommendation, lightly weight it into visual counts if candles empty
        if (b + n + u == 0 && activeRec != null) {
            when (activeRec.position) {
                RecommendedPosition.SHORT -> Triple(7, 2, 1)
                RecommendedPosition.LONG -> Triple(1, 2, 7)
                RecommendedPosition.NEUTRAL -> Triple(3, 4, 3)
            }
        } else {
            Triple(b, n, u)
        }
    }

    val pivotLevels = remember(stock, candles) {
        computePivotLevels(stock, candles)
    }

    val contextPreview = remember(stock, selectedTimeframe, candles.size, selectedOptions) {
        LongShortStrategyAgent.buildPromptContext(stock, selectedTimeframe, candles, selectedOptions)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("groww_technicals_tab"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Summary Section + 25-Tick Segmented Sentiment Gauge + AI Vanilla/Options Agent
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GrowwSectionHeader(
                title = "요약 (Summary)",
                subtitle = "${selectedTimeframe.label} 데이터 기준",
                expanded = summaryExpanded,
                onToggle = { summaryExpanded = !summaryExpanded }
            )

            AnimatedVisibility(
                visible = summaryExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GrowwSentimentGaugeCard(
                        stock = stock,
                        bearishCount = bearishCount,
                        neutralCount = neutralCount,
                        bullishCount = bullishCount,
                        recommendation = activeRec
                    )

                    // Agent Vanilla / Optional Indicator Context Controls + Inline Result Panel
                    GrowwAgentControlPanel(
                        stock = stock,
                        selectedOptions = selectedOptions,
                        onSelectVanilla = { selectedOptions = emptySet() },
                        onToggleOption = { opt ->
                            selectedOptions = if (opt in selectedOptions) selectedOptions - opt else selectedOptions + opt
                        },
                        showContextPreview = showContextPreview,
                        onToggleContextPreview = { showContextPreview = !showContextPreview },
                        contextPreview = contextPreview,
                        agentState = agentState,
                        activeRec = activeRec,
                        onRun = { onRunRecommendation(selectedOptions) },
                        onApplyToBacktest = onApplyToBacktest
                    )
                }
            }
        }

        HorizontalDivider(color = ClayBorder)

        // 2. Indicators 3-Column Table (INDICATOR | VALUE | VERDICT)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GrowwSectionHeader(
                title = "지표 (Indicators)",
                expanded = indicatorsExpanded,
                onToggle = { indicatorsExpanded = !indicatorsExpanded }
            )

            AnimatedVisibility(
                visible = indicatorsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                GrowwIndicatorsTable(rows = indicatorRows)
            }
        }

        HorizontalDivider(color = ClayBorder)

        // 3. Support & Resistance Pivot Table (R3~R1 / PRICE pill + PIVOT / S1~S3)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GrowwSectionHeader(
                title = "지지선 · 저항선 (Support & Resistance)",
                expanded = supportResistanceExpanded,
                onToggle = { supportResistanceExpanded = !supportResistanceExpanded }
            )

            AnimatedVisibility(
                visible = supportResistanceExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                GrowwSupportResistanceTable(
                    currentPrice = stock.currentPrice,
                    pivots = pivotLevels,
                    isUS = isUS
                )
            }
        }

        HorizontalDivider(color = ClayBorder)

        // 4. Timeframe Pills + Last 5 Bars Grouped Volume Chart + Numbered AI Insights
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Outline Capsule Timeframe Pills (Daily | Weekly | Monthly | 5m)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    ChartTimeframe.DAILY to "일봉",
                    ChartTimeframe.WEEKLY to "주봉",
                    ChartTimeframe.MONTHLY to "월봉",
                    ChartTimeframe.M5 to "5분",
                    ChartTimeframe.H1 to "1시간"
                ).forEach { (tf, label) ->
                    GrowwOutlinePill(
                        label = label,
                        selected = selectedTimeframe == tf,
                        onClick = { onTimeframeSelected(tf) },
                        modifier = Modifier.testTag("groww_tf_${tf.name}")
                    )
                }
            }

            GrowwLast5VolumeCard(
                candles = candles,
                timeframe = selectedTimeframe
            )

            GrowwNumberedInsightsSection(
                stock = stock,
                candles = candles,
                recommendation = activeRec,
                isUS = isUS
            )
        }
    }
}

@Composable
private fun GrowwSectionHeader(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
        }
        Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (expanded) "접기" else "펼치기",
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun GrowwSentimentGaugeCard(
    stock: Stock,
    bearishCount: Int,
    neutralCount: Int,
    bullishCount: Int,
    recommendation: LongShortRecommendation?
) {
    val total = (bearishCount + neutralCount + bullishCount).coerceAtLeast(1)
    // Pointer position 0f (extreme bearish) .. 1f (extreme bullish)
    val gaugeFraction = if (recommendation != null) {
        val confNorm = ((recommendation.confidencePct - 50) / 45f).coerceIn(0f, 1f)
        when (recommendation.position) {
            RecommendedPosition.SHORT -> (0.38f - confNorm * 0.28f).coerceIn(0.08f, 0.42f)
            RecommendedPosition.LONG -> (0.62f + confNorm * 0.28f).coerceIn(0.58f, 0.92f)
            RecommendedPosition.NEUTRAL -> 0.50f
        }
    } else {
        val net = (bullishCount - bearishCount).toFloat() / total.toFloat()
        ((net + 1f) / 2f).coerceIn(0.08f, 0.92f)
    }

    val (verdictLabel, verdictColor) = when {
        recommendation != null -> when (recommendation.position) {
            RecommendedPosition.SHORT -> "Bearish · 숏 우세" to NeonRed
            RecommendedPosition.LONG -> "Bullish · 롱 우세" to NeonGreen
            RecommendedPosition.NEUTRAL -> "Neutral · 관망" to TextSecondary
        }
        bearishCount > bullishCount -> "Bearish · 약세 우위" to NeonRed
        bullishCount > bearishCount -> "Bullish · 강세 우위" to NeonGreen
        else -> "Neutral · 중립" to TextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 12.dp, baseColor = ClaySurface)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (recommendation != null) {
                        if (recommendation.isVanilla) "Vanilla (티커 단독) 에이전트 판정"
                        else "선택 지표 ${recommendation.usedOptions.size}개 기반 에이전트 판정"
                    } else {
                        "기술적 지표 종합 시그널"
                    },
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = verdictLabel,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = verdictColor
                )
            }

            if (recommendation != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ClaySurfaceBright,
                    border = BorderStroke(1.dp, ClayBorder)
                ) {
                    Text(
                        text = "신뢰도 ${recommendation.confidencePct}% · R:R 1:${"%.1f".format(recommendation.riskRewardRatio)}",
                        style = TabularRateBadge.copy(fontSize = 11.sp),
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 25-Tick Vertical Segmented Gauge with Left-to-Right Drawing Animation + Gliding Triangle Pointer
        val gaugeDrawProgress = remember(stock.symbol, recommendation?.position) { Animatable(0f) }
        LaunchedEffect(stock.symbol, recommendation?.position, bearishCount, bullishCount) {
            gaugeDrawProgress.snapTo(0f)
            gaugeDrawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        val anim = gaugeDrawProgress.value

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            val tickCount = 25
            val totalW = size.width
            val barW = 3.2.dp.toPx()
            val barH = 24.dp.toPx()
            val spacing = if (tickCount > 1) (totalW - tickCount * barW) / (tickCount - 1) else 0f

            for (i in 0 until tickCount) {
                val frac = i.toFloat() / (tickCount - 1)
                val barStart = frac * 0.65f
                val localP = ((anim - barStart) / 0.35f).coerceIn(0f, 1f)
                if (localP <= 0f) continue
                val barColor = when {
                    frac < 0.36f -> NeonRed.copy(alpha = (0.95f - frac * 0.45f) * localP)
                    frac < 0.64f -> Color(0xFF3E4652).copy(alpha = localP)
                    else -> NeonGreen.copy(alpha = (0.55f + (frac - 0.64f) * 1.25f) * localP)
                }
                val x = i * (barW + spacing)
                val drawH = barH * localP
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, barH - drawH),
                    size = Size(barW, drawH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            // White upward triangle indicator glides into position as gauge finishes drawing
            val animatedFrac = gaugeFraction * anim
            val pointerX = (animatedFrac * (totalW - barW) + barW / 2f).coerceIn(8.dp.toPx(), totalW - 8.dp.toPx())
            val triTopY = barH + 5.dp.toPx()
            val triH = 9.dp.toPx()
            val triHalfW = 5.5.dp.toPx()
            val triangle = Path().apply {
                moveTo(pointerX, triTopY)
                lineTo(pointerX - triHalfW, triTopY + triH)
                lineTo(pointerX + triHalfW, triTopY + triH)
                close()
            }
            drawPath(path = triangle, color = Color.White.copy(alpha = anim))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3-Column Sentiment Breakdown with Vertical Left Accent Bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SentimentCountColumn(
                label = "Bearish (숏)",
                count = bearishCount,
                accentColor = NeonRed,
                modifier = Modifier.weight(1f)
            )
            SentimentCountColumn(
                label = "Neutral (중립)",
                count = neutralCount,
                accentColor = TextMuted,
                modifier = Modifier.weight(1f)
            )
            SentimentCountColumn(
                label = "Bullish (롱)",
                count = bullishCount,
                accentColor = NeonGreen,
                modifier = Modifier.weight(1f)
            )
        }

        // If Agent Recommendation exists, display compact Entry / Target / Stop strip inside card
        if (recommendation != null) {
            val isUS = stock.market.isUsdPriced
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = ClayBorder)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CompactTargetStat("기준 진입", formatGrowwPrice(recommendation.entryPrice, isUS), TextPrimary, Modifier.weight(1f))
                CompactTargetStat(
                    "목표 (+${"%.1f".format(recommendation.takeProfitPct)}%)",
                    formatGrowwPrice(recommendation.targetPrice, isUS),
                    NeonGreen,
                    Modifier.weight(1f)
                )
                CompactTargetStat(
                    "손절 (-${"%.1f".format(recommendation.stopLossPct)}%)",
                    formatGrowwPrice(recommendation.stopLossPrice, isUS),
                    NeonRed,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SentimentCountColumn(
    label: String,
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .background(accentColor, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = label, fontSize = 11.sp, color = TextSecondary, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count",
                style = TabularPriceMedium.copy(fontSize = 15.sp),
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun CompactTargetStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(text = label, fontSize = 10.sp, color = TextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TabularPriceMedium.copy(fontSize = 13.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GrowwAgentControlPanel(
    stock: Stock,
    selectedOptions: Set<StrategyContextOption>,
    onSelectVanilla: () -> Unit,
    onToggleOption: (StrategyContextOption) -> Unit,
    showContextPreview: Boolean,
    onToggleContextPreview: () -> Unit,
    contextPreview: String,
    agentState: LongShortAgentState,
    activeRec: LongShortRecommendation?,
    onRun: () -> Unit,
    onApplyToBacktest: (LongShortRecommendation) -> Unit
) {
    val isVanilla = selectedOptions.isEmpty()
    val isAnalyzing = agentState is LongShortAgentState.Analyzing
    val optionsChangedSinceLastRun = activeRec != null && activeRec.usedOptions != selectedOptions

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 12.dp, baseColor = ClaySurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI 롱/숏 에이전트 입력 컨텍스트",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = if (isVanilla) "Vanilla 모드 · 티커(${stock.symbol})만 전달" else "티커 + 선택 지표 ${selectedOptions.size}개 전달",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            GrowwOutlinePill(
                label = if (showContextPreview) "입력닫기" else "입력보기",
                selected = showContextPreview,
                onClick = onToggleContextPreview,
                modifier = Modifier.testTag("toggle_ls_context_preview")
            )
        }

        // Groww-style Outline Pills for Vanilla & Optional Indicators
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            GrowwOutlinePill(
                label = "Vanilla (티커만)",
                selected = isVanilla,
                onClick = onSelectVanilla,
                modifier = Modifier.testTag("ls_opt_vanilla")
            )
            StrategyContextOption.entries.forEach { opt ->
                val checked = opt in selectedOptions
                GrowwOutlinePill(
                    label = if (checked) "✓ ${opt.shortLabel}" else "+ ${opt.shortLabel}",
                    selected = checked,
                    onClick = { onToggleOption(opt) },
                    modifier = Modifier.testTag("ls_opt_${opt.name}")
                )
            }
        }

        AnimatedVisibility(
            visible = showContextPreview,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayRecessed(cornerRadius = 10.dp, baseColor = ClaySurfaceRecessed)
                    .padding(10.dp)
            ) {
                Text(
                    text = contextPreview,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp,
                    color = TextSecondary
                )
            }
        }

        Surface(
            onClick = { if (!isAnalyzing) onRun() },
            shape = RoundedCornerShape(10.dp),
            color = ClaySurfaceBright,
            border = BorderStroke(1.dp, if (isAnalyzing) ClayBorder else BrandPrimary.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .testTag("run_long_short_agent_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        color = BrandPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val st = agentState as LongShortAgentState.Analyzing
                    Text(
                        text = st.stageLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = BrandPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val runLabel = when {
                        activeRec == null && isVanilla -> "Vanilla 롱/숏 전략 추천 실행"
                        activeRec == null -> "선택 지표(${selectedOptions.size}개) 롱/숏 추천 실행"
                        optionsChangedSinceLastRun && isVanilla -> "Vanilla 모드로 다시 추천 실행"
                        optionsChangedSinceLastRun -> "선택 지표(${selectedOptions.size}개)로 재분석 실행"
                        else -> "롱/숏 전략 다시 분석하기"
                    }
                    Text(
                        text = runLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }
        }

        if (agentState is LongShortAgentState.Error) {
            Text(
                text = agentState.message,
                fontSize = 11.sp,
                color = NeonRed
            )
        }

        // Inline AI Recommendation Result Panel immediately visible below the Execute button
        AnimatedVisibility(
            visible = activeRec != null && !isAnalyzing,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            activeRec?.let { rec ->
                val isUS = stock.market.isUsdPriced
                val (posColor, posBg, posLabel) = when (rec.position) {
                    RecommendedPosition.LONG -> Triple(NeonGreen, ClayMint, "LONG · 롱 추천")
                    RecommendedPosition.SHORT -> Triple(NeonRed, ClayCoral, "SHORT · 숏 추천")
                    RecommendedPosition.NEUTRAL -> Triple(NeonAmber, ClayButter, "NEUTRAL · 관망")
                }
                val modeLabel = if (rec.isVanilla) {
                    "Vanilla(티커만)"
                } else {
                    "선택 지표 ${rec.usedOptions.size}개"
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayRecessed(
                            cornerRadius = 11.dp,
                            baseColor = ClaySurfaceRecessed,
                            accentBorder = posColor.copy(alpha = 0.45f)
                        )
                        .padding(12.dp)
                        .testTag("ls_inline_result_card"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = posBg
                        ) {
                            Text(
                                text = posLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = posColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "$modeLabel · 신뢰도 ${rec.confidencePct}% · R:R 1:${"%.1f".format(rec.riskRewardRatio)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                    }

                    Text(
                        text = rec.strategyTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Text(
                        text = rec.summary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .claySurface(cornerRadius = 9.dp, baseColor = ClaySurface)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompactTargetStat(
                            label = "진입 기준가",
                            value = formatGrowwPrice(rec.entryPrice, isUS),
                            valueColor = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTargetStat(
                            label = "목표 (+${"%.1f".format(rec.takeProfitPct)}%)",
                            value = formatGrowwPrice(rec.targetPrice, isUS),
                            valueColor = NeonGreen,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTargetStat(
                            label = "손절 (-${"%.1f".format(rec.stopLossPct)}%)",
                            value = formatGrowwPrice(rec.stopLossPrice, isUS),
                            valueColor = NeonRed,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (rec.rationale.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rec.rationale.take(3).forEachIndexed { idx, line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = posColor
                                    )
                                    Text(
                                        text = line,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (rec.invalidationNote.isNotBlank()) {
                        Text(
                            text = "무효화 기준: ${rec.invalidationNote}",
                            fontSize = 11.sp,
                            color = NeonAmber,
                            lineHeight = 15.sp
                        )
                    }

                    Surface(
                        onClick = { onApplyToBacktest(rec) },
                        shape = RoundedCornerShape(8.dp),
                        color = posColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("ls_inline_apply_backtest_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val sideText = if (rec.position == RecommendedPosition.SHORT) "숏" else "롱"
                            Text(
                                text = "이 추천 전략으로 $sideText 백테스트 바로 실행",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowwIndicatorsTable(rows: List<IndicatorRowData>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 12.dp, baseColor = ClaySurface)
    ) {
        // Table Header Row (INDICATOR | VALUE | VERDICT)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "INDICATOR",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = TextMuted,
                modifier = Modifier.weight(1.3f)
            )
            Text(
                text = "VALUE",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = TextMuted,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.9f)
            )
            Text(
                text = "VERDICT",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = TextMuted,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.0f)
            )
        }

        HorizontalDivider(color = ClayBorder)

        rows.forEachIndexed { idx, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1.3f)
                )
                Text(
                    text = row.valueText,
                    style = TabularRateBadge.copy(fontSize = 13.sp),
                    color = TextPrimary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.9f)
                )
                Text(
                    text = row.verdictText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        row.sentiment > 0 -> NeonGreen
                        row.sentiment < 0 -> NeonRed
                        else -> TextSecondary
                    },
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.0f)
                )
            }
            if (idx < rows.lastIndex) {
                HorizontalDivider(
                    color = ClayBorder.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun GrowwSupportResistanceTable(
    currentPrice: Double,
    pivots: PivotLevels,
    isUS: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 12.dp, baseColor = ClaySurface)
            .padding(vertical = 12.dp)
    ) {
        // Resistance Levels (R3 -> R2 -> R1)
        PivotLevelRow("R3", formatGrowwPrice(pivots.r3, isUS))
        PivotLevelRow("R2", formatGrowwPrice(pivots.r2, isUS))
        PivotLevelRow("R1", formatGrowwPrice(pivots.r1, isUS))

        Spacer(modifier = Modifier.height(6.dp))

        // Signature Center Divider with Periwinkle-Lavender PRICE Pill + PIVOT Pill
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            HorizontalDivider(color = ClayBorder, thickness = 1.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PriceBadgeBg
                ) {
                    Text(
                        text = "PRICE ${formatGrowwPrice(currentPrice, isUS)}",
                        style = TabularRateBadge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = PriceBadgeInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ClaySurfaceBright,
                    border = BorderStroke(1.dp, ClayBorder)
                ) {
                    Text(
                        text = "PIVOT ${formatGrowwPrice(pivots.pivot, isUS)}",
                        style = TabularRateBadge.copy(fontSize = 10.sp),
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Support Levels (S1 -> S2 -> S3)
        PivotLevelRow("S1", formatGrowwPrice(pivots.s1, isUS))
        PivotLevelRow("S2", formatGrowwPrice(pivots.s2, isUS))
        PivotLevelRow("S3", formatGrowwPrice(pivots.s3, isUS))
    }
}

@Composable
private fun PivotLevelRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
        Text(
            text = value,
            style = TabularRateBadge.copy(fontSize = 13.sp),
            color = TextPrimary
        )
    }
}

@Composable
private fun GrowwLast5VolumeCard(
    candles: List<CalculatedCandle>,
    timeframe: ChartTimeframe
) {
    val last5 = remember(candles) { candles.takeLast(5) }
    val totalVol = remember(last5) { last5.sumOf { it.candle.volume } }
    val avgVolSum = remember(last5) {
        last5.sumOf { (it.indicators.volumeMa20 ?: it.candle.volume.toDouble()).toLong() }
    }
    val ratioPct = if (avgVolSum > 0L) (totalVol.toDouble() / avgVolSum.toDouble()) * 100.0 else 100.0
    val dateFmt = remember(timeframe) {
        SimpleDateFormat(if (timeframe.minutes >= 1440) "MM.dd" else "HH:mm", Locale.KOREA)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 12.dp, baseColor = ClaySurface)
            .padding(16.dp)
    ) {
        Text(
            text = "LAST 5 BARS · 거래량 추이",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.7.sp,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).background(ChartVolumeTotal, CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text("최근 5봉 총 거래량", fontSize = 12.sp, color = TextSecondary)
            }
            Text(
                text = "%,d".format(totalVol),
                style = TabularRateBadge.copy(fontSize = 13.sp),
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).background(ChartVolumeAvg, CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text("20봉 평균 기준량", fontSize = 12.sp, color = TextSecondary)
            }
            Text(
                text = "%,d".format(avgVolSum),
                style = TabularRateBadge.copy(fontSize = 13.sp),
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("평균 대비 거래 강도", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            Text(
                text = "%.1f%%".format(ratioPct),
                style = TabularPriceMedium.copy(fontSize = 14.sp),
                color = if (ratioPct >= 100.0) NeonGreen else TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grouped Dual Vertical Bar Chart (5 Pairs: Purple = Actual Volume, Cyan = 20-bar Avg)
        if (last5.isNotEmpty()) {
            val maxVol = remember(last5) {
                max(
                    1.0,
                    last5.maxOf { max(it.candle.volume.toDouble(), it.indicators.volumeMa20 ?: 0.0) }
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val w = size.width
                val h = size.height
                val slotW = w / last5.size
                val barW = 10.dp.toPx()
                val pairGap = 4.dp.toPx()

                last5.forEachIndexed { i, calc ->
                    val centerX = slotW * i + slotW / 2f
                    val actualH = ((calc.candle.volume.toDouble() / maxVol) * (h - 6.dp.toPx()))
                        .toFloat()
                        .coerceAtLeast(4.dp.toPx())
                    val avgVal = calc.indicators.volumeMa20 ?: (calc.candle.volume * 0.7)
                    val avgH = ((avgVal / maxVol) * (h - 6.dp.toPx()))
                        .toFloat()
                        .coerceAtLeast(4.dp.toPx())

                    drawRoundRect(
                        color = ChartVolumeTotal,
                        topLeft = Offset(centerX - pairGap / 2f - barW, h - actualH),
                        size = Size(barW, actualH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = ChartVolumeAvg,
                        topLeft = Offset(centerX + pairGap / 2f, h - avgH),
                        size = Size(barW, avgH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                last5.forEach { calc ->
                    Text(
                        text = dateFmt.format(Date(calc.candle.timestamp)),
                        fontSize = 10.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GrowwNumberedInsightsSection(
    stock: Stock,
    candles: List<CalculatedCandle>,
    recommendation: LongShortRecommendation?,
    isUS: Boolean
) {
    val insightItems = remember(stock, candles, recommendation) {
        if (recommendation != null) {
            buildList {
                addAll(recommendation.rationale)
                add("무효화 조건: ${recommendation.invalidationNote}")
            }.take(4)
        } else {
            val latest = candles.lastOrNull()
            val ind = latest?.indicators
            buildList {
                if (ind?.rsi14 != null) {
                    val state = when {
                        ind.rsi14 <= 30.0 -> "과매도 구간으로 기술적 반등(롱) 가능성이 높습니다."
                        ind.rsi14 >= 70.0 -> "과매수 구간으로 단기 차익실현(숏) 압력이 증가했습니다."
                        else -> "중립 대역에서 추세 방향성을 탐색 중입니다."
                    }
                    add("RSI(14) %.1f — %s".format(ind.rsi14, state))
                }
                if (ind?.ma5 != null && ind.ma20 != null) {
                    val rel = if (ind.ma5 > ind.ma20) "5이평이 20이평 상단 유지(상승 추세 우위)" else "5이평이 20이평 하회(단기 약세 압력)"
                    add("$rel · MA5 ${formatGrowwPrice(ind.ma5, isUS)} / MA20 ${formatGrowwPrice(ind.ma20, isUS)}")
                }
                add("상단 AI 에이전트에서 Vanilla(티커만) 또는 원하는 지표를 선택해 맞춤형 롱/숏 전략을 생성할 수 있습니다.")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 12.dp, baseColor = ClaySurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (recommendation != null) "INSIGHTS · ${recommendation.sourceLabel}" else "INSIGHTS",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = TextSecondary
            )
        }

        insightItems.forEachIndexed { idx, text ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "${idx + 1}",
                    style = TabularRateBadge.copy(fontSize = 12.sp),
                    color = TextMuted,
                    modifier = Modifier.width(20.dp)
                )
                Text(
                    text = text,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    lineHeight = 19.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (recommendation != null && recommendation.position == RecommendedPosition.SHORT && !stock.market.isUsdPriced) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ClayButter
            ) {
                Text(
                    text = "국내 주식은 공매도 제약이 있어 인버스 ETF·선물·비중 축소 참고 시나리오로 활용하세요.",
                    fontSize = 11.sp,
                    color = NeonAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun GrowwOutlinePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) ClaySurfaceBright else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) TextPrimary else ClayBorder),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) TextPrimary else TextSecondary,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
        )
    }
}

private fun buildIndicatorRows(stock: Stock, candles: List<CalculatedCandle>): List<IndicatorRowData> {
    val latest = candles.lastOrNull()
    val ind = latest?.indicators
    val isUS = stock.market.isUsdPriced
    val rows = mutableListOf<IndicatorRowData>()

    val rsi = ind?.rsi14
    rows.add(
        if (rsi != null) {
            val (v, s) = when {
                rsi <= 30.0 -> "Oversold (Bullish)" to 1
                rsi >= 70.0 -> "Overbought (Bearish)" to -1
                else -> "Neutral" to 0
            }
            IndicatorRowData("RSI (14)", "%.2f".format(rsi), v, s)
        } else {
            IndicatorRowData("RSI (14)", "--", "Loading", 0)
        }
    )

    val macd = ind?.macd
    val hist = ind?.macdHist
    rows.add(
        if (macd != null && hist != null) {
            val (v, s) = when {
                hist > 0.0 -> "Bullish" to 1
                hist < 0.0 -> "Bearish" to -1
                else -> "Neutral" to 0
            }
            IndicatorRowData("MACD (12,26,9)", "%+.2f".format(macd), v, s)
        } else {
            IndicatorRowData("MACD (12,26,9)", "--", "Loading", 0)
        }
    )

    val ma5 = ind?.ma5
    val ma20 = ind?.ma20
    rows.add(
        if (ma5 != null && ma20 != null) {
            val (v, s) = if (ma5 > ma20) "Bullish (정배열)" to 1 else "Bearish (역배열)" to -1
            IndicatorRowData("MA (5 / 20)", formatGrowwPrice(ma5, isUS), v, s)
        } else {
            IndicatorRowData("MA (5 / 20)", "--", "Loading", 0)
        }
    )

    val bbU = ind?.bollingerUpper
    val bbL = ind?.bollingerLower
    if (bbU != null && bbL != null && bbU > bbL) {
        val pct = (((latest!!.candle.close - bbL) / (bbU - bbL)) * 100.0).coerceIn(0.0, 100.0)
        val (v, s) = when {
            pct <= 20.0 -> "Lower Band (Bullish)" to 1
            pct >= 80.0 -> "Upper Band (Bearish)" to -1
            else -> "Mid Band" to 0
        }
        rows.add(IndicatorRowData("Bollinger (20,2)", "${pct.roundToInt()}%", v, s))
    }

    val volMa = ind?.volumeMa20
    if (volMa != null && volMa > 0.0) {
        val latestCandle = latest!!.candle
        val ratio = latestCandle.volume.toDouble() / volMa
        val (v, s) = when {
            ratio >= 1.5 && latestCandle.close >= latestCandle.open -> "Volume Surge (Bull)" to 1
            ratio >= 1.5 -> "Volume Surge (Bear)" to -1
            else -> "Normal" to 0
        }
        rows.add(IndicatorRowData("Volume Ratio", "%.2fx".format(ratio), v, s))
    }

    return rows
}

private fun computePivotLevels(stock: Stock, candles: List<CalculatedCandle>): PivotLevels {
    val slice = candles.takeLast(20)
    val high = slice.maxOfOrNull { it.candle.high } ?: stock.highPrice.takeIf { it > 0.0 } ?: stock.currentPrice
    val low = slice.minOfOrNull { it.candle.low } ?: stock.lowPrice.takeIf { it > 0.0 } ?: stock.currentPrice
    val close = slice.lastOrNull()?.candle?.close ?: stock.currentPrice
    val p = (high + low + close) / 3.0
    val range = (high - low).coerceAtLeast(p * 0.01)
    val r1 = 2 * p - low
    val s1 = 2 * p - high
    val r2 = p + range
    val s2 = p - range
    val r3 = high + 2 * (p - low)
    val s3 = low - 2 * (high - p)
    return PivotLevels(r3 = r3, r2 = r2, r1 = r1, pivot = p, s1 = s1, s2 = s2, s3 = s3)
}

private fun formatGrowwPrice(price: Double, isUS: Boolean): String {
    if (price <= 0.0) return "-"
    return if (isUS) {
        when {
            price < 1.0 -> "$%,.4f".format(price)
            price < 10.0 -> "$%,.3f".format(price)
            else -> "$%,.2f".format(price)
        }
    } else {
        "%,.0f원".format(price)
    }
}

/**
 * Minimalist 1-card summary signal bar shown on the primary StockDetail canvas.
 * Tapping it unfolds the full Drawing-Animated Technicals sheet (25-bar gauge, indicators, pivot S/R, volume).
 */
@Composable
fun GrowwCondensedSignalBar(
    stock: Stock,
    candles: List<CalculatedCandle>,
    recommendation: LongShortRecommendation?,
    onOpenTechnicals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUS = stock.market.isUsdPriced
    val rows = remember(stock, candles) { buildIndicatorRows(stock, candles) }
    val pivots = remember(stock, candles) { computePivotLevels(stock, candles) }
    val bearish = rows.count { it.sentiment < 0 }
    val bullish = rows.count { it.sentiment > 0 }
    val rsiText = candles.lastOrNull()?.indicators?.rsi14?.let { "%.1f".format(it) } ?: "--"

    val (verdictLabel, verdictColor, frac) = when {
        recommendation != null -> when (recommendation.position) {
            RecommendedPosition.LONG -> Triple("AI 롱 우세", NeonGreen, 0.78f)
            RecommendedPosition.SHORT -> Triple("AI 숏 우세", NeonRed, 0.22f)
            RecommendedPosition.NEUTRAL -> Triple("AI 관망", NeonAmber, 0.50f)
        }
        bullish > bearish -> Triple("강세 우위", NeonGreen, 0.72f)
        bearish > bullish -> Triple("약세 우위", NeonRed, 0.28f)
        else -> Triple("중립 탐색", TextSecondary, 0.50f)
    }

    val barProgress = remember(stock.symbol) { Animatable(0f) }
    LaunchedEffect(stock.symbol, verdictLabel) {
        barProgress.snapTo(0f)
        barProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ClaySurface)
            .drawingStrokeBorder(
                progress = barProgress.value,
                color = ClayBorder,
                cornerRadius = 12.dp,
                strokeWidth = 1.dp
            )
            .clickable(onClick = onOpenTechnicals)
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .testTag("condensed_signal_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(verdictColor, CircleShape)
                )
                Text(
                    text = "기술분석 요약 · $verdictLabel",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Text(
                text = "지표·피벗 열기 ›",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )
        }

        // Compact 15-bar drawing gauge preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val count = 15
            val barW = 3.dp.toPx()
            val spacing = (size.width - count * barW) / (count - 1).coerceAtLeast(1)
            val activeIdx = (frac * (count - 1)).roundToInt().coerceIn(0, count - 1)
            for (i in 0 until count) {
                val p = ((barProgress.value - i * 0.03f) / 0.55f).coerceIn(0f, 1f)
                if (p <= 0f) continue
                val c = when {
                    i < 5 -> NeonRed
                    i < 10 -> Color(0xFF3E4652)
                    else -> NeonGreen
                }
                val h = if (i == activeIdx) size.height * p else size.height * 0.62f * p
                val x = i * (barW + spacing)
                drawRoundRect(
                    color = if (i == activeIdx) Color.White else c.copy(alpha = 0.8f),
                    topLeft = Offset(x, (size.height - h) / 2f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RSI $rsiText",
                style = TabularRateBadge.copy(fontSize = 11.sp),
                color = TextSecondary
            )
            Text(
                text = "지지 ${formatGrowwPrice(pivots.s1, isUS)}",
                style = TabularRateBadge.copy(fontSize = 11.sp),
                color = TextSecondary
            )
            Text(
                text = "저항 ${formatGrowwPrice(pivots.r1, isUS)}",
                style = TabularRateBadge.copy(fontSize = 11.sp),
                color = TextSecondary
            )
        }
    }
}

/**
 * Dedicated AI Long/Short sheet content shown when the user taps 'AI 롱/숏' in the StockDetail bottom dock.
 */
@Composable
fun GrowwAiLongShortSheetContent(
    stock: Stock,
    candles: List<CalculatedCandle>,
    selectedTimeframe: ChartTimeframe,
    agentState: LongShortAgentState,
    onRunRecommendation: (Set<StrategyContextOption>) -> Unit,
    onApplyToBacktest: (LongShortRecommendation) -> Unit
) {
    var selectedOptions by remember(stock.symbol) {
        mutableStateOf<Set<StrategyContextOption>>(emptySet())
    }
    var showContextPreview by remember { mutableStateOf(false) }

    val activeRec = (agentState as? LongShortAgentState.Success)
        ?.recommendation
        ?.takeIf { it.symbol == stock.symbol }

    val contextPreview = remember(stock, selectedTimeframe, candles.size, selectedOptions) {
        LongShortStrategyAgent.buildPromptContext(stock, selectedTimeframe, candles, selectedOptions)
    }

    GrowwAgentControlPanel(
        stock = stock,
        selectedOptions = selectedOptions,
        onSelectVanilla = { selectedOptions = emptySet() },
        onToggleOption = { opt ->
            selectedOptions = if (opt in selectedOptions) selectedOptions - opt else selectedOptions + opt
        },
        showContextPreview = showContextPreview,
        onToggleContextPreview = { showContextPreview = !showContextPreview },
        contextPreview = contextPreview,
        agentState = agentState,
        activeRec = activeRec,
        onRun = { onRunRecommendation(selectedOptions) },
        onApplyToBacktest = onApplyToBacktest
    )
}
