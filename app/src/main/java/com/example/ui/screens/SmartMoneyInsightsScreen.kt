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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GuruPortfolio
import com.example.model.HoldingActionTag
import com.example.model.NasdaqFuturesPositioning
import com.example.model.SmartMoneyUiState
import com.example.model.TraderGroupPosition
import com.example.ui.components.ambitiousEntrance
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.GlacialWideSubtitle
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.themedSurfaceCard
import kotlin.math.abs

/**
 * Compact Home Preview Strip showing live Nasdaq-100 Futures (NQ=F) Long/Short % + Quick Entry to Guru 13F.
 */
@Composable
fun SmartMoneyHomeStrip(
    positioning: NasdaqFuturesPositioning?,
    onOpenFuturesTab: () -> Unit,
    onOpenGurusTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val longPct = positioning?.institutionalLongPct ?: 66.4
    val shortPct = 100.0 - longPct

    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurfaceCard()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("smart_money_home_strip"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenFuturesTab)
            ) {
                Icon(
                    imageVector = Icons.Filled.Insights,
                    contentDescription = null,
                    tint = tokens.accentSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Column {
                    Text(
                        text = "NQ=F 나스닥 선물 롱/숏 (CFTC)",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "스마트머니 롱 %.1f%% · 숏 %.1f%%".format(longPct, shortPct),
                        fontSize = 9.5.sp,
                        color = tokens.textSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(
                    onClick = onOpenFuturesTab,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceRecessed,
                    border = BorderStroke(tokens.borderWidth, tokens.border),
                    modifier = Modifier.testTag("home_open_futures_btn")
                ) {
                    Text(
                        text = "선물 COT",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = tokens.accentSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    onClick = onOpenGurusTab,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.accentTint,
                    border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                    modifier = Modifier.testTag("home_open_gurus_btn")
                ) {
                    Text(
                        text = "구루 13F ›",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Sleek Dual Long / Short Ratio Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(tokens.surfaceRecessed)
                .clickable(onClick = onOpenFuturesTab)
        ) {
            Box(
                modifier = Modifier
                    .weight((longPct / 100.0).toFloat().coerceIn(0.05f, 0.95f))
                    .fillMaxHeight()
                    .background(tokens.signalUp)
            )
            Spacer(modifier = Modifier.width(1.5.dp))
            Box(
                modifier = Modifier
                    .weight((shortPct / 100.0).toFloat().coerceIn(0.05f, 0.95f))
                    .fillMaxHeight()
                    .background(tokens.signalDown)
            )
        }
    }
}

/**
 * Full Smart Money Desk:
 * - Tab 0: E-Mini Nasdaq-100 Futures (NQ=F) CFTC Commitments of Traders Long/Short Ratio & 12W Net Chart
 * - Tab 1: Famous Investors (SEC 13F Superinvestors) Portfolios + Live Quotes + Copy to Watchlist Group
 */
@Composable
fun SmartMoneyInsightsScreen(
    state: SmartMoneyUiState,
    initialTab: Int = 0,
    onSelectGuru: (String) -> Unit,
    onRefreshAll: () -> Unit,
    onOpenStockChart: (symbol: String) -> Unit,
    onCopyGuruToGroup: (GuruPortfolio) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("smart_money_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .ambitiousEntrance(order = 0),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onNavigateBack,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surface,
                    border = BorderStroke(tokens.borderWidth, tokens.border),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "SMART MONEY // COT & 13F",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                        color = tokens.accentSecondary
                    )
                    Text(
                        text = "스마트머니 · 나스닥 선물",
                        style = GlacialWideSubtitle.copy(fontSize = 15.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.ExtraBold),
                        color = tokens.textPrimary
                    )
                }
            }

            Surface(
                onClick = onRefreshAll,
                shape = RoundedCornerShape(tokens.controlRadius),
                color = tokens.surface,
                border = BorderStroke(tokens.borderWidth, tokens.border)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "새로고침",
                        tint = tokens.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text("갱신", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                }
            }
        }

        // 2-Tab Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(tokens.controlRadius + 2.dp))
                .background(tokens.surfaceRecessed)
                .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius + 2.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                0 to "나스닥 선물 롱/숏 (COT)",
                1 to "유명 투자자 13F (${state.gurus.size})"
            ).forEach { (tabIdx, label) ->
                val active = selectedTab == tabIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(tokens.controlRadius))
                        .background(if (active) tokens.accent else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { selectedTab = tabIdx }
                        .padding(vertical = 8.dp)
                        .testTag("smart_money_tab_$tabIdx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (active) tokens.accentInk else tokens.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        if (state.isLoading && state.positioning == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(color = tokens.accent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    Text("CFTC 나스닥 선물 COT 및 13F 데이터 로드 중...", fontSize = 11.5.sp, color = tokens.textSecondary)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                if (selectedTab == 0) {
                    state.positioning?.let { cot ->
                        NasdaqFuturesCotSection(cot = cot)
                    }
                } else {
                    GuruPortfoliosSection(
                        gurus = state.gurus,
                        selectedGuru = state.selectedGuru,
                        isRefreshingQuotes = state.isRefreshingQuotes,
                        copiedNotice = copiedNotice,
                        onSelectGuru = {
                            copiedNotice = null
                            onSelectGuru(it)
                        },
                        onOpenStockChart = onOpenStockChart,
                        onCopyGuruToGroup = { guru ->
                            onCopyGuruToGroup(guru)
                            copiedNotice = "'${guru.investorName} 13F' 관심 그룹으로 복사 완료!"
                        }
                    )
                }
                Spacer(modifier = Modifier.height(92.dp))
            }
        }
    }
}

@Composable
private fun NasdaqFuturesCotSection(cot: NasdaqFuturesPositioning) {
    val tokens = LocalAppTokens.current
    val rateColor = if (cot.futuresChangeRate >= 0.0) tokens.signalUp else tokens.signalDown
    val barAnim = remember(cot.reportDate) { Animatable(0f) }
    LaunchedEffect(cot.reportDate) {
        barAnim.snapTo(0f)
        barAnim.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }

    // 1. NQ=F Live Price + Composite Institutional Long/Short Hero Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ambitiousEntrance(order = 1)
            .themedSurfaceCard(highlighted = true)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = "E-MINI NASDAQ-100 FUTURES (NQ=F)",
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = tokens.accentSecondary
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "%,.2f".format(cot.futuresPrice),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "%+.2f%%".format(cot.futuresChangeRate),
                        style = TabularRateBadge.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
                        color = rateColor,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (cot.isLiveCftc) tokens.signalUpTint else tokens.surfaceElevated,
                    border = BorderStroke(tokens.borderWidth, if (cot.isLiveCftc) tokens.signalUp else tokens.border)
                ) {
                    Text(
                        text = if (cot.isLiveCftc) "CFTC LIVE ●" else "CFTC CACHED",
                        style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = if (cot.isLiveCftc) tokens.signalUp else tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "기준일 ${cot.reportDate}",
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = tokens.textMuted
                )
            }
        }

        HorizontalDivider(color = tokens.border.copy(alpha = 0.55f))

        // Composite Smart Money (Leveraged + Asset Managers) Gauge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "스마트머니 종합 (헤지펀드+기관)",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textSecondary
            )
            Text(
                text = "미결제약정 %,d계약".format(cot.openInterest),
                style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                color = tokens.textMuted
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "LONG %.1f%%".format(cot.institutionalLongPct),
                style = TabularRateBadge.copy(fontSize = 13.sp, fontWeight = FontWeight.Black),
                color = tokens.signalUp
            )
            Text(
                text = "SHORT %.1f%%".format(cot.institutionalShortPct),
                style = TabularRateBadge.copy(fontSize = 13.sp, fontWeight = FontWeight.Black),
                color = tokens.signalDown
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(tokens.controlRadius))
                .background(tokens.surfaceRecessed)
        ) {
            val lRatio = ((cot.institutionalLongPct / 100.0).toFloat() * barAnim.value).coerceIn(0.02f, 0.98f)
            Box(
                modifier = Modifier
                    .weight(lRatio)
                    .fillMaxHeight()
                    .background(tokens.signalUp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Box(
                modifier = Modifier
                    .weight((1f - lRatio).coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .background(tokens.signalDown)
            )
        }
    }

    // 2. Trader Category Breakdown Cards
    listOf(
        cot.leveragedFunds,
        cot.assetManagers,
        cot.dealers,
        cot.retailNonReportable
    ).forEachIndexed { idx, group ->
        TraderGroupPositionCard(
            group = group,
            progress = barAnim.value,
            modifier = Modifier.ambitiousEntrance(order = 2 + idx)
        )
    }

    // 3. 12-Week Net Positioning Trend Canvas
    if (cot.history12w.size >= 2) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .ambitiousEntrance(order = 6)
                .themedSurfaceCard()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "최근 ${cot.history12w.size}주 헤지펀드 순포지션 추이",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "${cot.history12w.first().reportDate.drop(5)} ~ ${cot.history12w.last().reportDate.drop(5)}",
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = tokens.textMuted
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(tokens.controlRadius))
                    .background(tokens.surfaceRecessed)
                    .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                    .padding(10.dp)
            ) {
                val pts = cot.history12w
                val minVal = minOf(0L, pts.minOf { it.leveragedNet }).toDouble()
                val maxVal = maxOf(0L, pts.maxOf { it.leveragedNet }).toDouble()
                val span = (maxVal - minVal).coerceAtLeast(1000.0)
                fun yOf(v: Double): Float = size.height * (1f - ((v - minVal) / span).toFloat())
                val stepX = size.width / (pts.size - 1).coerceAtLeast(1)

                val zeroY = yOf(0.0)
                drawLine(
                    color = tokens.border,
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )

                val full = Path().apply {
                    pts.forEachIndexed { i, p ->
                        val x = i * stepX
                        val y = yOf(p.leveragedNet.toDouble())
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                val pm = PathMeasure()
                pm.setPath(full, false)
                val seg = Path()
                pm.getSegment(0f, pm.length * barAnim.value, seg, true)
                val lastNet = pts.last().leveragedNet
                val lineColor = if (lastNet >= 0L) tokens.signalUp else tokens.signalDown
                drawPath(
                    path = seg,
                    color = lineColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
private fun TraderGroupPositionCard(
    group: TraderGroupPosition,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val netColor = if (group.netContracts >= 0L) tokens.signalUp else tokens.signalDown

    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurfaceCard()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(group.label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = tokens.textPrimary)
                Text(group.subtitle, fontSize = 9.5.sp, color = tokens.textMuted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "순 %+,d계약".format(group.netContracts),
                    style = TabularRateBadge.copy(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold),
                    color = netColor
                )
                group.wowNetDelta?.let { delta ->
                    Text(
                        text = "전주比 %+,d".format(delta),
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                        color = if (delta >= 0L) tokens.signalUp else tokens.signalDown
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(tokens.controlRadius))
                .background(tokens.surfaceRecessed)
        ) {
            val lFrac = ((group.longPct / 100.0).toFloat() * progress).coerceIn(0.02f, 0.98f)
            Box(
                modifier = Modifier
                    .weight(lFrac)
                    .fillMaxHeight()
                    .background(tokens.signalUp)
            )
            Spacer(modifier = Modifier.width(1.5.dp))
            Box(
                modifier = Modifier
                    .weight((1f - lFrac).coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .background(tokens.signalDown)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "롱 %.1f%% (%,d)".format(group.longPct, group.longContracts),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.signalUp
            )
            Text(
                text = "숏 %.1f%% (%,d)".format(group.shortPct, group.shortContracts),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.signalDown
            )
        }
    }
}

@Composable
private fun GuruPortfoliosSection(
    gurus: List<GuruPortfolio>,
    selectedGuru: GuruPortfolio?,
    isRefreshingQuotes: Boolean,
    copiedNotice: String?,
    onSelectGuru: (String) -> Unit,
    onOpenStockChart: (String) -> Unit,
    onCopyGuruToGroup: (GuruPortfolio) -> Unit
) {
    val tokens = LocalAppTokens.current

    // Horizontal Guru Chips
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        gurus.forEach { guru ->
            val active = guru.id == selectedGuru?.id
            Surface(
                onClick = { onSelectGuru(guru.id) },
                shape = RoundedCornerShape(tokens.controlRadius + 2.dp),
                color = if (active) tokens.accent else tokens.surface,
                border = BorderStroke(tokens.borderWidth, if (active) tokens.accent else tokens.border),
                modifier = Modifier.testTag("guru_chip_${guru.id}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                    Text(
                        text = guru.investorName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (active) tokens.accentInk else tokens.textPrimary
                    )
                    Text(
                        text = guru.fundName.substringBefore(" "),
                        fontSize = 9.sp,
                        color = if (active) tokens.accentInk.copy(alpha = 0.78f) else tokens.textMuted
                    )
                }
            }
        }
    }

    if (selectedGuru == null) return

    val dailyAvg = selectedGuru.weightedDailyChangePct
    val dailyColor = if (dailyAvg >= 0.0) tokens.signalUp else tokens.signalDown

    // Guru Profile & Summary Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ambitiousEntrance(order = 1, triggerKey = selectedGuru.id)
            .themedSurfaceCard(highlighted = true)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.People, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${selectedGuru.investorName} · ${selectedGuru.fundName}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${selectedGuru.styleTag} · 운용규모 ${selectedGuru.aumLabel}",
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = tokens.accentSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "%+.2f%%".format(dailyAvg),
                    style = TabularRateBadge.copy(fontSize = 14.sp, fontWeight = FontWeight.Black),
                    color = dailyColor
                )
                Text(
                    text = if (isRefreshingQuotes) "13F · 시세 갱신 중" else "가중 일일 수익",
                    fontSize = 8.5.sp,
                    color = tokens.textMuted
                )
            }
        }

        Text(
            text = selectedGuru.philosophy,
            fontSize = 11.sp,
            color = tokens.textSecondary,
            lineHeight = 16.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (selectedGuru.isLiveSecFiling) tokens.signalUpTint else tokens.surfaceRecessed,
                        border = BorderStroke(
                            tokens.borderWidth,
                            if (selectedGuru.isLiveSecFiling) tokens.signalUp else tokens.border
                        )
                    ) {
                        Text(
                            text = if (selectedGuru.isLiveSecFiling) "LIVE SEC EDGAR" else "오프라인 캐시",
                            style = GlacialMicroMono.copy(fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold),
                            color = if (selectedGuru.isLiveSecFiling) tokens.signalUp else tokens.textMuted,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "CIK ${selectedGuru.cik}",
                        style = GlacialMicroMono.copy(fontSize = 7.5.sp),
                        color = tokens.textMuted
                    )
                }
                Text(
                    text = selectedGuru.latestFilingDate,
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                onClick = { onCopyGuruToGroup(selectedGuru) },
                shape = RoundedCornerShape(tokens.controlRadius),
                color = tokens.accent,
                modifier = Modifier.testTag("copy_guru_group_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        tint = tokens.accentInk,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "내 관심 그룹으로 복사",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accentInk
                    )
                }
            }
        }

        if (!copiedNotice.isNullOrBlank()) {
            Text(
                text = copiedNotice,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.signalUp
            )
        }

        // Stacked Top Holdings Weight Bar
        val sliceColors = tokens.donutSlices
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(tokens.surfaceRecessed)
        ) {
            selectedGuru.holdings.forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .weight(h.weightPct.toFloat().coerceAtLeast(1f))
                        .fillMaxHeight()
                        .background(sliceColors[idx % sliceColors.size])
                )
                if (idx < selectedGuru.holdings.lastIndex) {
                    Spacer(modifier = Modifier.width(1.dp))
                }
            }
        }
    }

    // Holdings List (Tap any holding to jump straight to Candlestick Chart)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ambitiousEntrance(order = 2, triggerKey = selectedGuru.id)
            .themedSurfaceCard()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "주요 보유 종목 TOP ${selectedGuru.holdings.size}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textPrimary
            )
            Text(
                text = "종목 탭 → 실시간 차트",
                style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                color = tokens.textMuted
            )
        }
        HorizontalDivider(color = tokens.border.copy(alpha = 0.55f))

        selectedGuru.holdings.forEachIndexed { idx, h ->
            val hColor = if (h.liveChangeRate >= 0.0) tokens.signalUp else tokens.signalDown
            val badgeColor = when (h.actionTag) {
                HoldingActionTag.NEW, HoldingActionTag.ADD -> tokens.signalUp
                HoldingActionTag.TRIM -> tokens.signalDown
                HoldingActionTag.HOLD -> tokens.textSecondary
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.controlRadius))
                    .clickable { onOpenStockChart(h.symbol) }
                    .padding(vertical = 4.dp),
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
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(tokens.donutSlices[idx % tokens.donutSlices.size])
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = h.symbol,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = tokens.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(0.6.dp, badgeColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = h.actionTag.label,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = "비중 %.1f%%".format(h.weightPct),
                                style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                                color = tokens.accentSecondary
                            )
                        }
                        Text(
                            text = "${h.name} · ${h.quarterChangeLabel}",
                            fontSize = 10.sp,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (h.livePrice > 0.0) "$%,.2f".format(h.livePrice) else "--",
                        style = TabularRateBadge.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (h.livePrice > 0.0) "%+.2f%%".format(h.liveChangeRate) else "",
                        style = TabularRateBadge.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = hColor
                    )
                }
            }
            if (idx < selectedGuru.holdings.lastIndex) {
                HorizontalDivider(color = tokens.border.copy(alpha = 0.35f))
            }
        }
    }
}
