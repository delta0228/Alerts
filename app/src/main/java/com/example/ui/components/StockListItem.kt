package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.ClayButter
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularPriceMedium
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val badgeBg = if (isUp) ClayMint else if (stock.isFalling) ClayCoral else ClaySurfaceRecessed

    val (marketBg, marketText, marketBadgeLabel) = when (stock.market) {
        MarketType.KOSPI -> Triple(ClaySky, BrandPrimary, "KOSPI")
        MarketType.KOSDAQ -> Triple(ClayMint, NeonGreen, "KOSDAQ")
        MarketType.US -> Triple(ClayLavender, NeonPurple, "US")
        MarketType.CRYPTO -> Triple(ClayButter, NeonAmber, "코인")
        else -> Triple(ClaySurfaceRecessed, TextSecondary, stock.market.name)
    }

    ClayCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_item_${stock.symbol}"),
        cornerRadius = 14.dp,
        baseColor = ClaySurface,
        elevation = 0.dp,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
    ) {
        // Row 1: Full Stock Identity (never ellipsized) + Live Price & Delta
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(33.dp)
                        .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite)
                        .testTag("fav_btn_${stock.symbol}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (stock.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "관심종목 토글",
                        tint = if (stock.isFavorite) AccentGold else TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Spacer(modifier = Modifier.width(9.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stock.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 19.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Clip
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = marketBg
                        ) {
                            Text(
                                text = marketBadgeLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = marketText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stock.symbol,
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatAssetPrice(stock.currentPrice, stock.market),
                    style = TabularPriceMedium.copy(fontSize = 15.sp),
                    color = if (stock.currentPrice <= 0.0) TextMuted else TextPrimary,
                    maxLines = 1,
                    softWrap = false
                )

                Spacer(modifier = Modifier.height(3.dp))

                val changeText = when {
                    stock.currentPrice <= 0.0 -> "--%"
                    stock.changeRate > 0.0 -> "▲ %+,.2f%%".format(stock.changeRate)
                    stock.changeRate < 0.0 -> "▼ %+,.2f%%".format(stock.changeRate)
                    else -> "0.00%"
                }
                Box(
                    modifier = Modifier
                        .background(badgeBg, RoundedCornerShape(7.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = changeText,
                        style = TabularRateBadge.copy(fontSize = 11.sp),
                        color = trendColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Row 2: Compact Sparkline + Active Rules/Last Alert Metadata + Compact Action Buttons (-5% sizing)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(54.dp)
                        .height(26.dp)
                        .clayRecessed(cornerRadius = 8.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.7f))
                        .padding(horizontal = 5.dp, vertical = 4.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
                        val w = size.width
                        val h = size.height
                        val pts = if (sparkline.size >= 2) {
                            val minP = sparkline.minOrNull() ?: 0.0
                            val maxP = sparkline.maxOrNull() ?: 1.0
                            val range = (maxP - minP).takeIf { it > 0.0 } ?: 1.0
                            val stepX = w / (sparkline.size - 1).coerceAtLeast(1)
                            sparkline.mapIndexed { idx, price ->
                                val norm = ((price - minP) / range).toFloat().coerceIn(0f, 1f)
                                Offset(idx * stepX, h * 0.86f - norm * (h * 0.72f))
                            }
                        } else if (isUp) {
                            listOf(
                                Offset(0f, h * 0.85f),
                                Offset(w * 0.35f, h * 0.60f),
                                Offset(w * 0.65f, h * 0.70f),
                                Offset(w, h * 0.16f)
                            )
                        } else {
                            listOf(
                                Offset(0f, h * 0.18f),
                                Offset(w * 0.35f, h * 0.40f),
                                Offset(w * 0.65f, h * 0.28f),
                                Offset(w, h * 0.86f)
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
                                colors = listOf(trendColor.copy(alpha = 0.22f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = path,
                            color = trendColor,
                            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(color = ClaySurfaceBright, radius = 2.6.dp.toPx(), center = pts.last())
                        drawCircle(color = trendColor, radius = 1.7.dp.toPx(), center = pts.last())
                    }
                }

                if (activeRuleCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = ClaySky.copy(alpha = 0.85f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = BrandPrimary,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "조건 ${activeRuleCount}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (lastAlertTimestamp != null) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = ClayButter.copy(alpha = 0.85f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = NeonAmber,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = formatCompactRelativeTime(lastAlertTimestamp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonAmber,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onQuickTrade != null) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clayPill(color = ClaySky, cornerRadius = 9.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(onClick = onQuickTrade)
                            .testTag("quick_trade_btn_${stock.symbol}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "퀵 주문",
                            tint = NeonCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Box(modifier = Modifier.size(35.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clayPill(color = ClaySurfaceBright, cornerRadius = 9.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(onClick = onQuickAddAlert)
                            .testTag("quick_alert_btn_${stock.symbol}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "알림 설정",
                            tint = BrandPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (activeRuleCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(15.dp)
                                .background(BrandPrimary, CircleShape)
                                .testTag("rule_count_badge_${stock.symbol}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (activeRuleCount > 9) "9+" else "$activeRuleCount",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatCompactRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "방금 전"
        diffSec < 3600L -> "${diffSec / 60L}분 전"
        diffSec < 86400L -> "${diffSec / 3600L}시간 전"
        diffSec < 86400L * 7 -> "${diffSec / 86400L}일 전"
        else -> SimpleDateFormat("MM.dd", Locale.KOREA).format(Date(timestampMs))
    }
}
