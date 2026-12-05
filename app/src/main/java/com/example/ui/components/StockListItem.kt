package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MarketType
import com.example.model.Stock
import com.example.model.formatAssetPrice
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularPriceMedium
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Minimalist 4-element hairline row for high scan density (6-7 assets visible per screen, zero name truncation).
 * Secondary actions (Quick Trade, Add Alert, Favorite) are consolidated into the Stock Detail screen & Bottom Dock.
 */
@Composable
fun StockListItem(
    stock: Stock,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onQuickAddAlert: () -> Unit,
    onQuickTrade: (() -> Unit)? = null,
    sparkline: List<Double> = emptyList(),
    activeRuleCount: Int = 0,
    lastAlertTimestamp: Long? = null,
    modifier: Modifier = Modifier
) {
    val isUp = stock.isRising
    val trendColor = if (isUp) NeonGreen else if (stock.isFalling) NeonRed else TextMuted

    val (marketColor, marketLabel) = when (stock.market) {
        MarketType.KOSPI -> BrandPrimary to "KOSPI"
        MarketType.KOSDAQ -> NeonGreen to "KOSDAQ"
        MarketType.US -> NeonPurple to "US"
        MarketType.CRYPTO -> NeonAmber to "코인"
        else -> TextSecondary to stock.market.name
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("stock_item_${stock.symbol}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Full Stock Name & Symbol (never ellipsized)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (stock.isFavorite) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(AccentGold, CircleShape)
                        )
                    }
                    Text(
                        text = stock.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Clip
                    )
                    if (activeRuleCount > 0) {
                        Text(
                            text = "•$activeRuleCount",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("rule_count_badge_${stock.symbol}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = marketLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = marketColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "·",
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                    Text(
                        text = stock.symbol,
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 2. Clean Borderless Mini Sparkline
            Canvas(
                modifier = Modifier
                    .width(50.dp)
                    .height(22.dp)
            ) {
                val w = size.width
                val h = size.height
                val pts = if (sparkline.size >= 2) {
                    val minP = sparkline.minOrNull() ?: 0.0
                    val maxP = sparkline.maxOrNull() ?: 1.0
                    val range = (maxP - minP).takeIf { it > 0.0 } ?: 1.0
                    val stepX = w / (sparkline.size - 1).coerceAtLeast(1)
                    sparkline.mapIndexed { idx, price ->
                        val norm = ((price - minP) / range).toFloat().coerceIn(0f, 1f)
                        Offset(idx * stepX, h * 0.88f - norm * (h * 0.76f))
                    }
                } else if (isUp) {
                    listOf(
                        Offset(0f, h * 0.82f),
                        Offset(w * 0.4f, h * 0.58f),
                        Offset(w * 0.7f, h * 0.65f),
                        Offset(w, h * 0.18f)
                    )
                } else {
                    listOf(
                        Offset(0f, h * 0.20f),
                        Offset(w * 0.4f, h * 0.42f),
                        Offset(w * 0.7f, h * 0.34f),
                        Offset(w, h * 0.84f)
                    )
                }
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.lastIndex) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val mx = (p0.x + p1.x) / 2f
                        cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(path)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(trendColor.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
                drawPath(
                    path = path,
                    color = trendColor,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(color = trendColor, radius = 2.4.dp.toPx(), center = pts.last())
                drawCircle(color = Color.White, radius = 1.1.dp.toPx(), center = pts.last())
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 3. Live Price & Delta
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatAssetPrice(stock.currentPrice, stock.market),
                    style = TabularPriceMedium.copy(fontSize = 15.sp),
                    color = if (stock.currentPrice <= 0.0) TextMuted else TextPrimary,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(2.dp))
                val changeText = when {
                    stock.currentPrice <= 0.0 -> "--%"
                    stock.changeRate > 0.0 -> "+%.2f%%".format(stock.changeRate)
                    stock.changeRate < 0.0 -> "%.2f%%".format(stock.changeRate)
                    else -> "0.00%"
                }
                Text(
                    text = changeText,
                    style = TabularRateBadge.copy(fontSize = 11.5.sp),
                    color = trendColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = ClayBorder.copy(alpha = 0.55f)
        )
    }
}
