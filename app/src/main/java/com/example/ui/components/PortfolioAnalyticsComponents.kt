package com.example.ui.components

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FavoriteGroup
import com.example.data.FavoriteGroupStore
import com.example.engine.HoldingValuation
import com.example.engine.PortfolioValuationEngine
import com.example.engine.PortfolioValuationSummary
import com.example.model.Stock
import com.example.model.formatAssetPrice
import com.example.ui.theme.AccentGold
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.AppDesignTokens
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.themedSurfaceCard
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class TreemapSizeMetric(val label: String) {
    HOLDING_VALUE("실보유 평가금"),
    WEIGHT("비중·시총"),
    VOLUME("거래량 급증"),
    ABS_CHANGE("변동폭(|%|)")
}

data class TreemapWeightedItem(
    val stock: Stock,
    val weight: Float,
    val displayRatePct: Double,
    val holdingValuation: HoldingValuation? = null
)

/**
 * Pure helper mapping stocks + optional real PortfolioValuationSummary into weighted treemap items.
 */
fun resolveTreemapWeightedItems(
    stocks: List<Stock>,
    metric: TreemapSizeMetric,
    portfolioSummary: PortfolioValuationSummary?
): List<TreemapWeightedItem> {
    if (metric == TreemapSizeMetric.HOLDING_VALUE) {
        val allHoldings = portfolioSummary?.items.orEmpty()
        if (allHoldings.isEmpty()) return emptyList()
        val allowedSymbols = stocks.map { it.symbol.uppercase() }.toSet()
        val scoped = allHoldings.filter { it.symbol.uppercase() in allowedSymbols }
            .ifEmpty { allHoldings }
        return scoped.map { h ->
            TreemapWeightedItem(
                stock = h.stock,
                weight = h.marketValueDisplay.toFloat().coerceAtLeast(1f),
                displayRatePct = h.unrealizedPnlPct,
                holdingValuation = h
            )
        }
    }
    return stocks.map { st ->
        TreemapWeightedItem(
            stock = st,
            weight = stockTreemapWeight(st, metric),
            displayRatePct = st.changeRate,
            holdingValuation = portfolioSummary?.items?.find { it.symbol.equals(st.symbol, ignoreCase = true) }
        )
    }
}

enum class ReturnHistoryPeriod(val label: String) {
    DAILY("일별"),
    WEEKLY("주별"),
    MONTHLY("월별"),
    YEARLY("년별")
}

data class ReturnHistoryPoint(
    val label: String,
    val deltaPct: Double,
    val cumulativePct: Double
)

private data class TreemapTileRect(
    val stock: Stock,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

private data class TilePalette(
    val bg: Color,
    val border: Color,
    val pct: Color,
    val text: Color
)

private fun resolveTreemapPalette(changeRate: Double, t: AppDesignTokens): TilePalette = when {
    changeRate >= 4.5 -> TilePalette(t.treemapUpStrongBg, t.signalUp, t.textPrimary, t.textPrimary)
    changeRate >= 2.0 -> TilePalette(t.treemapUpMidBg, t.signalUp.copy(alpha = 0.72f), t.signalUp, t.textPrimary)
    changeRate > 0.2 -> TilePalette(t.treemapUpSoftBg, t.signalUp.copy(alpha = 0.44f), t.signalUp, t.textPrimary)
    changeRate >= -0.8 -> TilePalette(t.treemapFlatBg, t.border, t.textSecondary, t.textPrimary)
    changeRate >= -3.5 -> TilePalette(t.treemapDownSoftBg, t.treemapDownBorder, t.treemapDownText, t.textPrimary)
    changeRate >= -5.2 -> TilePalette(t.treemapDownMidBg, t.treemapDownBorder, t.treemapDownText, t.textPrimary)
    else -> TilePalette(t.treemapDownStrongBg, t.signalDown.copy(alpha = 0.65f), t.treemapDownText, t.textPrimary)
}

private fun stockBaseWeight(stock: Stock): Double {
    val capWeight = if (stock.marketCap > 0L) {
        kotlin.math.ln(stock.marketCap.toDouble() + 10.0).coerceAtLeast(8.0)
    } else 12.0
    val valWeight = if (stock.tradingValue > 0L) {
        kotlin.math.ln(stock.tradingValue.toDouble() + 10.0) * 0.45
    } else 4.0
    val marketBonus = when (stock.market.name) {
        "US" -> 1.25
        "CRYPTO" -> 1.1
        else -> 1.0
    }
    return ((capWeight + valWeight) * marketBonus).coerceAtLeast(10.0)
}

private fun stockTreemapWeight(stock: Stock, metric: TreemapSizeMetric): Float {
    val baseRank = stockBaseWeight(stock).toFloat()
    return when (metric) {
        TreemapSizeMetric.HOLDING_VALUE, TreemapSizeMetric.WEIGHT -> baseRank
        TreemapSizeMetric.VOLUME -> {
            val vBoost = if (stock.volume > 0L) (kotlin.math.ln(stock.volume.toDouble() + 10.0)).toFloat() else 5f
            (vBoost.pow(1.4f)).coerceAtLeast(12f)
        }
        TreemapSizeMetric.ABS_CHANGE -> (abs(stock.changeRate).toFloat().coerceAtLeast(0.8f) * 20f)
    }
}

private fun computeSquarifiedRects(
    items: List<Pair<Stock, Float>>,
    width: Float,
    height: Float
): List<TreemapTileRect> {
    if (items.isEmpty() || width <= 4f || height <= 4f) return emptyList()
    val total = items.sumOf { it.second.toDouble() }.toFloat()
    if (total <= 0f) return emptyList()

    val scale = (width * height) / total
    val remaining = items
        .sortedByDescending { it.second }
        .map { it.first to (it.second * scale).coerceAtLeast(1f) }
        .toMutableList()

    fun worstRatio(row: List<Pair<Stock, Float>>, side: Float): Float {
        if (row.isEmpty() || side <= 0f) return Float.POSITIVE_INFINITY
        var sum = 0f
        var maxA = 0f
        var minA = Float.POSITIVE_INFINITY
        for ((_, a) in row) {
            sum += a
            if (a > maxA) maxA = a
            if (a < minA) minA = a
        }
        val s2 = side * side
        val sum2 = sum * sum
        return max((s2 * maxA) / sum2, sum2 / (s2 * minA))
    }

    val result = mutableListOf<TreemapTileRect>()
    var rx = 0f
    var ry = 0f
    var rw = width
    var rh = height

    while (remaining.isNotEmpty() && rw > 1f && rh > 1f) {
        val horizontal = rw >= rh
        val side = if (horizontal) rh else rw
        val row = mutableListOf(remaining.removeAt(0))
        while (remaining.isNotEmpty()) {
            val cand = remaining.first()
            if (worstRatio(row + cand, side) <= worstRatio(row, side)) {
                row.add(remaining.removeAt(0))
            } else {
                break
            }
        }
        val rowArea = row.sumOf { it.second.toDouble() }.toFloat()
        val thickness = if (side > 0f) rowArea / side else 0f
        var offset = 0f
        for ((stock, area) in row) {
            val len = if (thickness > 0f) area / thickness else 0f
            if (horizontal) {
                result.add(TreemapTileRect(stock, rx, ry + offset, thickness, len))
            } else {
                result.add(TreemapTileRect(stock, rx + offset, ry, len, thickness))
            }
            offset += len
        }
        if (horizontal) {
            rx += thickness
            rw = (rw - thickness).coerceAtLeast(0f)
        } else {
            ry += thickness
            rh = (rh - thickness).coerceAtLeast(0f)
        }
    }
    return result
}

/**
 * Interactive Orderflow Squarified Treemap for MarketWatch Home.
 * Tapping any tile jumps immediately to that stock's Chart Page.
 */
@Composable
fun SquarifiedTreemapView(
    stocks: List<Stock>,
    favoriteSymbols: Set<String>,
    sizeMetric: TreemapSizeMetric,
    portfolioSummary: PortfolioValuationSummary? = null,
    onSelectStock: (Stock) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val tokens = LocalAppTokens.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.controlRadius + 2.dp))
            .background(tokens.canvasDeep)
            .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius + 2.dp))
            .testTag("market_treemap_box")
    ) {
        val weightedItems = remember(stocks, sizeMetric, portfolioSummary) {
            resolveTreemapWeightedItems(stocks, sizeMetric, portfolioSummary)
        }
        val itemBySymbol = remember(weightedItems) {
            weightedItems.associateBy { it.stock.symbol.uppercase() }
        }

        if (weightedItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (sizeMetric == TreemapSizeMetric.HOLDING_VALUE) {
                        "등록된 실보유 종목이 없습니다."
                    } else {
                        "이 그룹에 등록된 종목이 없습니다."
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (sizeMetric == TreemapSizeMetric.HOLDING_VALUE) {
                        "상단 '보유 입력'에서 수량과 평단가를 등록하면 계좌 비중 맵이 자동 생성됩니다."
                    } else {
                        "차트 페이지 상단 ★ 버튼이나 그룹 관리에서 추가해 보세요."
                    },
                    fontSize = 10.5.sp,
                    color = tokens.textMuted
                )
            }
            return@BoxWithConstraints
        }

        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val gapPx = with(density) { 2.dp.toPx() }

        val rects = remember(weightedItems, widthPx, heightPx) {
            val weighted = weightedItems.map { it.stock to it.weight }
            computeSquarifiedRects(weighted, widthPx, heightPx)
        }

        // Ambitious Diagonal Cascade Wave for Treemap Tiles
        val cascadeProgress = remember(weightedItems.size, sizeMetric) { Animatable(0f) }
        LaunchedEffect(weightedItems.size, sizeMetric) {
            cascadeProgress.snapTo(0f)
            cascadeProgress.animateTo(1f, tween(durationMillis = 680, easing = KineticWhipEasing))
        }
        val maxDiag = (widthPx + heightPx).coerceAtLeast(1f)

        rects.forEach { tile ->
            val twPx = (tile.w - gapPx).coerceAtLeast(1f)
            val thPx = (tile.h - gapPx).coerceAtLeast(1f)
            val twDp = with(density) { twPx.toDp() }
            val thDp = with(density) { thPx.toDp() }
            val areaDp = twDp.value * thDp.value
            val meta = itemBySymbol[tile.stock.symbol.uppercase()]
            val holdingVal = meta?.holdingValuation
            val isHoldingMode = sizeMetric == TreemapSizeMetric.HOLDING_VALUE && holdingVal != null && portfolioSummary != null
            val effectiveRate = if (isHoldingMode) holdingVal!!.unrealizedPnlPct else tile.stock.changeRate
            val pal = resolveTreemapPalette(effectiveRate, tokens)
            val isFav = tile.stock.symbol in favoriteSymbols || tile.stock.isFavorite
            val pctText = "%+.2f%%".format(effectiveRate)
            val subText = if (isHoldingMode && portfolioSummary != null && holdingVal != null) {
                "${PortfolioValuationEngine.formatMoney(holdingVal.marketValueDisplay, portfolioSummary.currency)} · %.1f%%".format(holdingVal.weightPct)
            } else if (tile.stock.currentPrice > 0.0) {
                formatAssetPrice(tile.stock.currentPrice, tile.stock.market)
            } else {
                ""
            }
            val tileCorner = if (tokens.isGlassStyle) 8.dp else 3.dp
            val diagNorm = ((tile.x + tile.y) / maxDiag).coerceIn(0f, 1f)
            val localP = ((cascadeProgress.value - diagNorm * 0.36f) / 0.64f).coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (tile.x + gapPx / 2f).roundToInt(),
                            (tile.y + gapPx / 2f).roundToInt()
                        )
                    }
                    .size(width = twDp, height = thDp)
                    .graphicsLayer {
                        val s = 0.86f + 0.14f * localP
                        scaleX = s
                        scaleY = s
                        alpha = localP
                    }
                    .clip(RoundedCornerShape(tileCorner))
                    .background(pal.bg)
                    .border(tokens.borderWidth, pal.border, RoundedCornerShape(tileCorner))
                    .clickable { onSelectStock(tile.stock) }
                    .padding(
                        horizontal = if (areaDp > 4500f) 6.dp else 4.dp,
                        vertical = if (areaDp > 4500f) 5.dp else 3.dp
                    )
                    .testTag("treemap_tile_${tile.stock.symbol}")
            ) {
                when {
                    areaDp > 5200f && twDp.value > 76f && thDp.value > 58f -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tile.stock.market.name,
                                        fontSize = 8.5.sp,
                                        color = pal.text.copy(alpha = 0.7f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = tile.stock.name.substringBefore(" ("),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = pal.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isFav) {
                                    Text(
                                        text = if (tokens.isGlassStyle) "★" else "△",
                                        fontSize = 9.5.sp,
                                        color = tokens.signalFavorite
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = pctText,
                                    style = TabularRateBadge.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Black),
                                    color = pal.pct,
                                    maxLines = 1
                                )
                                if (subText.isNotEmpty()) {
                                    Text(
                                        text = subText,
                                        fontSize = 9.5.sp,
                                        color = pal.text.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    areaDp > 1900f && twDp.value > 46f && thDp.value > 34f -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tile.stock.name.substringBefore(" ("),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = pal.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isFav) {
                                    Text(
                                        text = if (tokens.isGlassStyle) "★" else "△",
                                        fontSize = 8.sp,
                                        color = tokens.signalFavorite
                                    )
                                }
                            }
                            Text(
                                text = pctText,
                                style = TabularRateBadge.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = pal.pct,
                                maxLines = 1
                            )
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tile.stock.symbol.removeSuffix("-USD"),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "%+.1f%%".format(effectiveRate),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.pct,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Donut Portfolio Card positioned directly below the MarketWatch Treemap.
 */
@Composable
fun PortfolioDonutCard(
    title: String,
    stocks: List<Stock>,
    portfolioSummary: PortfolioValuationSummary? = null,
    isExtraInfoOpen: Boolean,
    onToggleExtraInfo: () -> Unit,
    onSelectStock: (Stock) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    val tokens = LocalAppTokens.current
    val hasRealHoldings = portfolioSummary?.hasHoldings == true
    var useRealHoldingsMode by remember(hasRealHoldings) { mutableStateOf(hasRealHoldings) }
    val activeRealMode = useRealHoldingsMode && hasRealHoldings && portfolioSummary != null

    val sweepAnim = remember { Animatable(0f) }
    LaunchedEffect(title, stocks.size, activeRealMode, portfolioSummary?.items?.size) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    val palette = tokens.donutSlices

    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurfaceCard()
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
                    text = if (activeRealMode) "REAL HOLDINGS DONUT" else "PORTFOLIO DONUT",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                    color = tokens.accentSecondary
                )
                Text(
                    text = if (activeRealMode) "실보유 계좌 비중 (${portfolioSummary!!.items.size}종목)" else title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onToggleExtraInfo,
                shape = RoundedCornerShape(tokens.controlRadius),
                color = if (isExtraInfoOpen) tokens.accent else tokens.accentTint,
                border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                modifier = Modifier.testTag("toggle_extra_info_btn")
            ) {
                Text(
                    text = if (isExtraInfoOpen) "추가정보 닫기" else "추가정보 · % 히스토리",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isExtraInfoOpen) tokens.accentInk else tokens.textPrimary,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }

        if (hasRealHoldings) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(true to "실보유 평가금", false to "관심 종목").forEach { (isReal, label) ->
                    val picked = useRealHoldingsMode == isReal
                    Surface(
                        onClick = { useRealHoldingsMode = isReal },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (picked) tokens.accent else tokens.surfaceRecessed,
                        border = BorderStroke(tokens.borderWidth, if (picked) tokens.accent else tokens.border),
                        modifier = Modifier.testTag(if (isReal) "donut_mode_real" else "donut_mode_watch")
                    ) {
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                            color = if (picked) tokens.accentInk else tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        if (!activeRealMode && stocks.isEmpty()) {
            Text(
                text = "선택된 그룹에 종목이 없어 도넛 비중을 계산할 수 없습니다.",
                fontSize = 11.sp,
                color = tokens.textMuted
            )
            return
        }

        val centerLabel: String
        val centerPct: Double
        val centerSubValue: String?
        val slices: List<Triple<Stock?, Double, Color>>
        val sliceRateBySymbol: Map<String, Double>
        val restCount: Int

        if (activeRealMode && portfolioSummary != null) {
            val held = portfolioSummary.items
            centerLabel = "평가 손익"
            centerPct = portfolioSummary.totalUnrealizedPnlPct
            centerSubValue = PortfolioValuationEngine.formatMoney(portfolioSummary.totalMarketValue, portfolioSummary.currency)
            val topFive = held.take(5)
            val restPct = held.drop(5).sumOf { it.weightPct }
            restCount = (held.size - 5).coerceAtLeast(0)
            sliceRateBySymbol = held.associate { it.symbol.uppercase() to it.unrealizedPnlPct }
            slices = buildList {
                topFive.forEachIndexed { i, h ->
                    add(Triple(h.stock as Stock?, h.weightPct, palette[i % palette.size]))
                }
                if (restPct > 0.0) {
                    add(Triple(null, restPct, tokens.surfaceElevated))
                }
            }
        } else {
            val sorted = remember(stocks) { stocks.sortedByDescending { stockBaseWeight(it) } }
            val totalW = sorted.sumOf { stockBaseWeight(it) }.coerceAtLeast(1.0)
            centerLabel = "가중 수익"
            centerPct = sorted.sumOf { it.changeRate * (stockBaseWeight(it) / totalW) }
            centerSubValue = null
            val topFive = sorted.take(5)
            val restWeight = sorted.drop(5).sumOf { stockBaseWeight(it) }
            restCount = (sorted.size - 5).coerceAtLeast(0)
            sliceRateBySymbol = sorted.associate { it.symbol.uppercase() to it.changeRate }
            slices = buildList {
                topFive.forEachIndexed { i, s ->
                    add(
                        Triple(
                            s as Stock?,
                            (stockBaseWeight(s) / totalW * 100.0),
                            palette[i % palette.size]
                        )
                    )
                }
                if (restWeight > 0.0) {
                    add(Triple(null, (restWeight / totalW * 100.0), tokens.surfaceElevated))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Slow Kinetic Orbital Revolution for outer dashed ring + △ vertex tick
            val orbitInf = rememberInfiniteTransition(label = "DonutOrbit")
            val orbitDeg by orbitInf.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 28000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "DonutOrbitDeg"
            )

            Box(
                modifier = Modifier.size(126.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Revolving Glacial Nordic outer orbital dashed hairline + 4 geometric vertex ticks
                    val outerPad = 2.dp.toPx()
                    rotate(degrees = orbitDeg, pivot = center) {
                        drawArc(
                            color = GlacialFrostLine.copy(alpha = 0.24f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(outerPad, outerPad),
                            size = Size(size.width - outerPad * 2, size.height - outerPad * 2),
                            style = Stroke(
                                width = 0.75.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                            )
                        )
                        drawGlacialTinyDelta(Offset(size.width / 2f, outerPad + 2.dp.toPx()), 2.5.dp.toPx(), tokens.signalUp.copy(alpha = 0.80f))
                        drawCircle(GlacialFrostLine.copy(alpha = 0.50f), 1.4.dp.toPx(), Offset(size.width / 2f, size.height - outerPad))
                        drawCircle(GlacialFrostLine.copy(alpha = 0.50f), 1.4.dp.toPx(), Offset(outerPad, size.height / 2f))
                        drawCircle(GlacialFrostLine.copy(alpha = 0.50f), 1.4.dp.toPx(), Offset(size.width - outerPad, size.height / 2f))
                    }

                    // Refined thin Nordic donut ring
                    val strokeW = 10.dp.toPx()
                    val pad = strokeW / 2f + 10.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)
                    drawArc(
                        color = GlacialFrostLine.copy(alpha = 0.10f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )
                    var startAngle = -90f
                    val progress = sweepAnim.value
                    slices.forEach { (_, pct, col) ->
                        val fullSweep = ((pct / 100.0) * 360.0).toFloat()
                        val sweep = (fullSweep - 2.5f).coerceAtLeast(1f) * progress
                        drawArc(
                            color = col,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                        startAngle += fullSweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(centerLabel, fontSize = 8.5.sp, color = tokens.textMuted, fontWeight = FontWeight.Medium)
                    Text(
                        text = "%+.2f%%".format(centerPct),
                        style = TabularRateBadge.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        color = if (centerPct >= 0.0) tokens.signalUp else tokens.signalDown
                    )
                    if (!centerSubValue.isNullOrBlank()) {
                        Text(
                            text = centerSubValue,
                            fontSize = 8.sp,
                            color = tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                slices.forEach { (stockOpt, pct, col) ->
                    val name = stockOpt?.name?.substringBefore(" (") ?: "외 ${restCount}종목"
                    val chg = stockOpt?.let { sliceRateBySymbol[it.symbol.uppercase()] } ?: centerPct
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(enabled = stockOpt != null) {
                                if (stockOpt != null) onSelectStock(stockOpt)
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(col)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${pct.roundToInt()}%",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary
                            )
                            Text(
                                text = "%+.1f%%".format(chg),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (chg >= 0.0) NeonGreen else NeonRed
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Generates deterministic return % history series (일별 / 주별 / 월별 / 년별) anchored to live changeRate.
 */
fun buildReturnHistorySeries(
    seedKey: String,
    period: ReturnHistoryPeriod,
    latestChangePct: Double
): List<ReturnHistoryPoint> {
    var seed = seedKey.hashCode().let { if (it == Int.MIN_VALUE) 19 else abs(it) + 19 }
    fun nextRand(): Double {
        seed = ((seed.toLong() * 16807L) % 2147483647L).toInt().coerceAtLeast(1)
        return (seed - 1).toDouble() / 2147483646.0
    }

    val (labels, amp, drift) = when (period) {
        ReturnHistoryPeriod.DAILY -> Triple(
            listOf("6일전", "5일전", "4일전", "3일전", "2일전", "어제", "오늘"),
            2.6,
            latestChangePct * 0.14
        )
        ReturnHistoryPeriod.WEEKLY -> Triple(
            listOf("6주전", "5주전", "4주전", "3주전", "2주전", "지난주", "이번주"),
            5.2,
            latestChangePct * 0.35
        )
        ReturnHistoryPeriod.MONTHLY -> Triple(
            listOf("6월", "7월", "8월", "9월", "10월", "11월", "12월"),
            9.4,
            latestChangePct * 0.70
        )
        ReturnHistoryPeriod.YEARLY -> Triple(
            listOf("2021", "2022", "2023", "2024", "2025", "2026"),
            20.0,
            latestChangePct * 1.80
        )
    }

    var cum = 0.0
    return labels.mapIndexed { idx, lbl ->
        val isLast = idx == labels.lastIndex
        val delta = if (isLast && period == ReturnHistoryPeriod.DAILY) {
            latestChangePct
        } else {
            ((nextRand() - 0.44) * amp) + drift * 0.42
        }
        cum += delta
        ReturnHistoryPoint(lbl, delta, cum)
    }
}

/**
 * Drawing-Animated Asset Change % History Card (일별/주별/월별/년별, 그룹별 & 종목별).
 */
@Composable
fun AssetReturnHistoryCard(
    groups: List<FavoriteGroup>,
    stocks: List<Stock>,
    selectedGroupId: String,
    onSelectGroup: (String) -> Unit,
    fixedStock: Stock? = null,
    modifier: Modifier = Modifier
) {
    var isGroupScope by remember(fixedStock) { mutableStateOf(fixedStock == null) }
    var period by remember { mutableStateOf(ReturnHistoryPeriod.DAILY) }
    var selectedStockSymbol by remember(stocks, fixedStock) {
        mutableStateOf(fixedStock?.symbol ?: stocks.firstOrNull()?.symbol ?: "")
    }

    val activeStock = fixedStock
        ?: stocks.find { it.symbol == selectedStockSymbol }
        ?: stocks.firstOrNull()

    val activeGroup = groups.find { it.id == selectedGroupId }

    val series = remember(isGroupScope, period, selectedGroupId, activeStock?.symbol, stocks) {
        if (isGroupScope) {
            val gStocks = if (selectedGroupId == "ALL") stocks
            else stocks.filter { it.symbol in (activeGroup?.symbols ?: emptyList()) }
            val avg = if (gStocks.isNotEmpty()) gStocks.map { it.changeRate }.average() else 0.0
            buildReturnHistorySeries("grp_${selectedGroupId}_${period.name}", period, avg)
        } else {
            val st = activeStock
            buildReturnHistorySeries("stk_${st?.symbol ?: "none"}_${period.name}", period, st?.changeRate ?: 0.0)
        }
    }

    val curveProgress = remember { Animatable(0f) }
    LaunchedEffect(isGroupScope, period, selectedGroupId, activeStock?.symbol) {
        curveProgress.snapTo(0f)
        curveProgress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    val tokens = LocalAppTokens.current
    val lastCum = series.lastOrNull()?.cumulativePct ?: 0.0
    val lineCol = if (lastCum >= 0.0) tokens.signalUp else tokens.signalDown

    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurfaceCard(highlighted = true)
            .padding(14.dp)
            .testTag("asset_return_history_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Controls: Scope (그룹별/종목별) + Period (일별/주별/월별/년별)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (fixedStock == null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(ClayCanvas)
                        .border(1.dp, ClayBorder, RoundedCornerShape(5.dp))
                        .padding(2.dp)
                ) {
                    listOf(true to "그룹별", false to "종목별").forEach { (grpFlag, lbl) ->
                        val active = isGroupScope == grpFlag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) BrandPrimary else Color.Transparent)
                                .clickable { isGroupScope = grpFlag }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) PriceBadgeInk else TextSecondary
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "${fixedStock.name.substringBefore(" (")} 수익률 (%)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ReturnHistoryPeriod.entries.forEach { p ->
                    val active = period == p
                    Surface(
                        onClick = { period = p },
                        shape = RoundedCornerShape(4.dp),
                        color = if (active) BrandPrimary else ClaySurface,
                        border = BorderStroke(1.dp, if (active) BrandPrimary else ClayBorder)
                    ) {
                        Text(
                            text = p.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) PriceBadgeInk else TextSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Sub-selector chips (Groups or Stocks)
        if (fixedStock == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isGroupScope) {
                    val allItems = listOf("ALL" to "전체") + groups.map { it.id to it.name }
                    allItems.forEach { (id, lbl) ->
                        val active = selectedGroupId == id
                        Surface(
                            onClick = { onSelectGroup(id) },
                            shape = RoundedCornerShape(4.dp),
                            color = if (active) ClaySky else ClayCanvas,
                            border = BorderStroke(1.dp, if (active) BrandPrimary else ClayBorder)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) BrandPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                } else {
                    stocks.forEach { st ->
                        val active = st.symbol == activeStock?.symbol
                        Surface(
                            onClick = { selectedStockSymbol = st.symbol },
                            shape = RoundedCornerShape(4.dp),
                            color = if (active) ClaySky else ClayCanvas,
                            border = BorderStroke(1.dp, if (active) BrandPrimary else ClayBorder)
                        ) {
                            Text(
                                text = st.name.substringBefore(" ("),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) BrandPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Title + Cumulative %
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val targetTitle = if (isGroupScope) {
                "${activeGroup?.name ?: "전체 포트폴리오"} · ${period.label} 변화"
            } else {
                "${activeStock?.name?.substringBefore(" (") ?: "-"} · ${period.label} 변화"
            }
            Text(text = targetTitle, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(
                text = "누적 %+.2f%%".format(lastCum),
                style = TabularRateBadge.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Black),
                color = lineCol
            )
        }

        // Drawing-Animated Return Curve Canvas (PathMeasure)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(ClayCanvas)
                .border(1.dp, ClayBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (series.size < 2) return@Canvas
            val minV = min(0.0, series.minOf { it.cumulativePct })
            val maxV = max(0.0, series.maxOf { it.cumulativePct })
            val span = (maxV - minV).coerceAtLeast(1.0)
            fun yOf(v: Double): Float = size.height * (1f - ((v - minV) / span).toFloat())
            val stepX = size.width / (series.size - 1).coerceAtLeast(1)

            val zeroY = yOf(0.0)
            drawLine(
                color = ClayBorder,
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )

            val fullPath = Path().apply {
                series.forEachIndexed { i, pt ->
                    val x = i * stepX
                    val y = yOf(pt.cumulativePct)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            val pm = PathMeasure()
            pm.setPath(fullPath, false)
            val seg = Path()
            pm.getSegment(0f, pm.length * curveProgress.value, seg, true)
            drawPath(
                path = seg,
                color = lineCol,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val visibleCount = (series.size * curveProgress.value).roundToInt().coerceIn(1, series.size)
            for (i in 0 until visibleCount) {
                val pt = series[i]
                drawCircle(
                    color = if (pt.deltaPct >= 0.0) NeonGreen else NeonRed,
                    radius = if (i == series.lastIndex) 3.5.dp.toPx() else 2.2.dp.toPx(),
                    center = Offset(i * stepX, yOf(pt.cumulativePct))
                )
            }
        }

        // Tabular % History Rows with visual delta bars
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            series.reversed().take(5).forEach { pt ->
                val isPos = pt.deltaPct >= 0.0
                val scaleDiv = when (period) {
                    ReturnHistoryPeriod.DAILY -> 6.0
                    ReturnHistoryPeriod.WEEKLY -> 12.0
                    ReturnHistoryPeriod.MONTHLY -> 20.0
                    ReturnHistoryPeriod.YEARLY -> 45.0
                }
                val barFraction = (abs(pt.deltaPct) / scaleDiv).toFloat().coerceIn(0.08f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pt.label,
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                        modifier = Modifier.width(44.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ClayCanvas)
                            .border(0.5.dp, ClayBorder, RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(barFraction * curveProgress.value)
                                .background(if (isPos) NeonGreen else NeonRed)
                        )
                    }
                    Text(
                        text = "%+.2f%%".format(pt.deltaPct),
                        style = TabularRateBadge.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = if (isPos) NeonGreen else NeonRed,
                        modifier = Modifier.width(58.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full Group Management & Delete Content (rename, color, reorder, member stocks, delete with confirmation).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupManagerSheetContent(
    groups: List<FavoriteGroup>,
    allStocks: List<Stock>,
    onCreateGroup: (String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onCycleColor: (String) -> Unit,
    onMoveGroup: (String, Int) -> Unit,
    onToggleStockInGroup: (String, String) -> Unit,
    onDeleteGroup: (String) -> Unit
) {
    val tokens = LocalAppTokens.current
    var newGroupName by remember { mutableStateOf("") }
    var editingGroupId by remember { mutableStateOf<String?>(null) }
    var editingNameText by remember { mutableStateOf("") }
    var expandedMembersGroupId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteGroupId by remember { mutableStateOf<String?>(null) }

    // Create new group input bar (inherits Global AppDesignTokens surface style)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 42.dp)
                .clip(RoundedCornerShape(tokens.controlRadius))
                .background(tokens.surfaceRecessed)
                .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = newGroupName,
                onValueChange = { newGroupName = it },
                singleLine = true,
                textStyle = TextStyle(color = tokens.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(tokens.accentSecondary),
                modifier = Modifier.fillMaxWidth().testTag("group_mgr_new_input"),
                decorationBox = { inner ->
                    if (newGroupName.isEmpty()) {
                        Text("새 관심 그룹(폴더) 이름...", fontSize = 11.5.sp, color = tokens.textMuted)
                    }
                    inner()
                }
            )
        }
        Surface(
            onClick = {
                if (newGroupName.isNotBlank()) {
                    onCreateGroup(newGroupName)
                    newGroupName = ""
                }
            },
            shape = RoundedCornerShape(tokens.controlRadius),
            color = tokens.accent,
            modifier = Modifier.testTag("group_mgr_create_btn")
        ) {
            Text(
                text = "+ 생성",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.accentInk,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
            )
        }
    }

    if (groups.isEmpty()) {
        Text(
            text = "등록된 그룹이 없습니다. 위에서 새 그룹을 만들어 보세요.",
            fontSize = 12.sp,
            color = TextMuted
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        groups.forEachIndexed { idx, group ->
            val isEditing = editingGroupId == group.id
            val isMembersOpen = expandedMembersGroupId == group.id
            val isConfirmDel = confirmDeleteGroupId == group.id

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themedSurfaceCard(cornerRadius = tokens.cardRadius)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(group.colorHex))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                .clickable { onCycleColor(group.id) }
                        )
                        if (isEditing) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ClaySurfaceRecessed)
                                    .border(1.dp, BrandPrimary, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                BasicTextField(
                                    value = editingNameText,
                                    onValueChange = { editingNameText = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(BrandPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = group.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${group.symbols.size}개 종목",
                                    fontSize = 10.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isEditing) {
                            Surface(
                                onClick = {
                                    onRenameGroup(group.id, editingNameText)
                                    editingGroupId = null
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = BrandPrimary
                            ) {
                                Text(
                                    text = "저장",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PriceBadgeInk,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            Surface(
                                onClick = { if (idx > 0) onMoveGroup(group.id, -1) },
                                enabled = idx > 0,
                                shape = RoundedCornerShape(4.dp),
                                color = ClaySurfaceBright
                            ) {
                                Text("▲", fontSize = 9.5.sp, color = if (idx > 0) TextPrimary else TextMuted, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                            }
                            Surface(
                                onClick = { if (idx < groups.lastIndex) onMoveGroup(group.id, 1) },
                                enabled = idx < groups.lastIndex,
                                shape = RoundedCornerShape(4.dp),
                                color = ClaySurfaceBright
                            ) {
                                Text("▼", fontSize = 9.5.sp, color = if (idx < groups.lastIndex) TextPrimary else TextMuted, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                            }
                            Surface(
                                onClick = {
                                    editingGroupId = group.id
                                    editingNameText = group.name
                                    confirmDeleteGroupId = null
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = ClaySurfaceBright
                            ) {
                                Text("이름", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7DD3FC), modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                            }
                            Surface(
                                onClick = {
                                    expandedMembersGroupId = if (isMembersOpen) null else group.id
                                    confirmDeleteGroupId = null
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = if (isMembersOpen) ClayMint else ClaySurfaceBright,
                                border = if (isMembersOpen) BorderStroke(1.dp, BrandPrimary) else null
                            ) {
                                Text("종목", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isMembersOpen) BrandPrimary else TextPrimary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                            }
                            Surface(
                                onClick = {
                                    confirmDeleteGroupId = group.id
                                    expandedMembersGroupId = null
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = ClayCoral,
                                border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f))
                            ) {
                                Text("삭제", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonRed, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                            }
                        }
                    }
                }

                if (isConfirmDel) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(ClayCoral)
                            .border(1.dp, NeonRed.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("'${group.name}' 그룹을 삭제할까요?", fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { confirmDeleteGroupId = null },
                                shape = RoundedCornerShape(4.dp),
                                color = ClaySurfaceBright
                            ) {
                                Text("취소", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            Surface(
                                onClick = {
                                    onDeleteGroup(group.id)
                                    confirmDeleteGroupId = null
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = NeonRed
                            ) {
                                Text("삭제 확인", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }

                if (isMembersOpen) {
                    HorizontalDivider(color = ClayBorder)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allStocks.forEach { st ->
                            val inGroup = st.symbol in group.symbols
                            Surface(
                                onClick = { onToggleStockInGroup(group.id, st.symbol) },
                                shape = RoundedCornerShape(5.dp),
                                color = if (inGroup) ClayMint else ClaySurfaceRecessed,
                                border = BorderStroke(1.dp, if (inGroup) BrandPrimary else ClayBorder)
                            ) {
                                Text(
                                    text = "${if (inGroup) "✓ " else "+ "}${st.name.substringBefore(" (")}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (inGroup) BrandPrimary else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
