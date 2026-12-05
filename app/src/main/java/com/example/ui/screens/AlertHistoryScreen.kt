package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlertHistory
import com.example.model.MarketType
import com.example.model.Stock
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayChip
import com.example.ui.components.ClayIconSphere
import com.example.ui.components.clayRecessed
import com.example.ui.components.claySurface
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularPriceMedium
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FILTER_ALL = "__ALL__"
private const val FILTER_UNREAD = "__UNREAD__"

@Composable
fun AlertHistoryScreen(
    histories: List<AlertHistory>,
    stocks: List<Stock>,
    onSelectStock: (Stock) -> Unit,
    onMarkAsRead: (Long) -> Unit,
    onMarkAllAsRead: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(FILTER_ALL) }
    val dateFormatter = remember { SimpleDateFormat("MM.dd HH:mm", Locale.KOREA) }
    val stockBySymbol = remember(stocks) { stocks.associateBy { it.symbol } }

    // Distinct stocks present in alert history ordered by frequency
    val stockFilterEntries = remember(histories) {
        histories.groupBy { it.symbol }
            .map { (symbol, list) ->
                Triple(symbol, list.first().stockName, list.size)
            }
            .sortedByDescending { it.third }
    }

    val filteredHistories = remember(histories, selectedFilter) {
        when (selectedFilter) {
            FILTER_ALL -> histories
            FILTER_UNREAD -> histories.filter { !it.isRead }
            else -> histories.filter { it.symbol == selectedFilter }
        }
    }

    val unreadCount = remember(histories) { histories.count { !it.isRead } }

    // Post-alert price performance statistics across filtered alerts
    val trackingStats = remember(filteredHistories, stockBySymbol) {
        val changes = filteredHistories.mapNotNull { alert ->
            val livePrice = stockBySymbol[alert.symbol]?.currentPrice
            if (livePrice != null && livePrice > 0.0 && alert.triggeredPrice > 0.0) {
                ((livePrice - alert.triggeredPrice) / alert.triggeredPrice) * 100.0
            } else null
        }
        val upCount = changes.count { it > 0.0 }
        val downCount = changes.count { it < 0.0 }
        val flatCount = changes.size - upCount - downCount
        val avgChange = if (changes.isNotEmpty()) changes.average() else 0.0
        AlertTrackingStats(
            trackedCount = changes.size,
            avgPostAlertChangePct = avgChange,
            upCount = upCount,
            downCount = downCount,
            flatCount = flatCount
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCanvas)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("alert_history_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "발동 알림 내역 & 성과 추적",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "총 ${histories.size}건 (미확인 ${unreadCount}건)",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (unreadCount > 0) {
                    IconButton(
                        onClick = onMarkAllAsRead,
                        modifier = Modifier
                            .size(38.dp)
                            .claySurface(cornerRadius = 19.dp, baseColor = ClaySky, elevation = 4.dp)
                            .testTag("mark_all_read_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "모두 읽음",
                            tint = BrandPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (histories.isNotEmpty()) {
                    IconButton(
                        onClick = onClearAll,
                        modifier = Modifier
                            .size(38.dp)
                            .claySurface(cornerRadius = 19.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                            .testTag("clear_history_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "전체 삭제",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (histories.isEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ClayCard(
                    cornerRadius = 26.dp,
                    baseColor = ClaySurfaceBright,
                    elevation = 7.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ClayIconSphere(color = BrandPrimary, size = 56.dp) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "아직 발동된 알림 내역이 없습니다.",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "설정한 온디바이스 조건이 충족되면 발동 시점 주가와 이후 변화가 자동 기록됩니다.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))

            // Post-Alert Tracking Summary Card
            if (trackingStats.trackedCount > 0) {
                AlertPerformanceSummaryCard(stats = trackingStats)
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Filter Chips: All / Unread / Per-Stock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayChip(
                    selected = selectedFilter == FILTER_ALL,
                    onClick = { selectedFilter = FILTER_ALL },
                    selectedColor = BrandPrimary,
                    unselectedColor = ClaySurfaceBright,
                    cornerRadius = 13.dp,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("history_filter_all")
                ) {
                    Text("전체 (${histories.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (unreadCount > 0) {
                    ClayChip(
                        selected = selectedFilter == FILTER_UNREAD,
                        onClick = { selectedFilter = FILTER_UNREAD },
                        selectedColor = NeonAmber,
                        unselectedColor = ClaySurfaceBright,
                        cornerRadius = 13.dp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("history_filter_unread")
                    ) {
                        Text("미확인 ($unreadCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                stockFilterEntries.forEach { (symbol, stockName, count) ->
                    ClayChip(
                        selected = selectedFilter == symbol,
                        onClick = { selectedFilter = symbol },
                        selectedColor = BrandSecondary,
                        unselectedColor = ClaySurfaceBright,
                        cornerRadius = 13.dp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("history_filter_$symbol")
                    ) {
                        Text(
                            text = "$stockName ($count)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredHistories.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "선택한 필터에 해당하는 알림 내역이 없습니다.",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredHistories, key = { it.id }) { alert ->
                        val dateStr = dateFormatter.format(Date(alert.timestamp))
                        val relativeStr = formatHistoryRelativeTime(alert.timestamp)
                        val relatedStock = stockBySymbol[alert.symbol]
                        val isUS = relatedStock?.market?.isUsdPriced == true
                        val livePrice = relatedStock?.currentPrice?.takeIf { it > 0.0 }
                        val postAlertChangePct = if (livePrice != null && alert.triggeredPrice > 0.0) {
                            ((livePrice - alert.triggeredPrice) / alert.triggeredPrice) * 100.0
                        } else null

                        ClayCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_item_${alert.id}"),
                            cornerRadius = 22.dp,
                            baseColor = if (!alert.isRead) ClaySurfaceBright else ClaySurface,
                            elevation = if (!alert.isRead) 8.dp else 5.dp,
                            accentBorder = if (!alert.isRead) BrandPrimary else null,
                            onClick = {
                                onMarkAsRead(alert.id)
                                if (relatedStock != null) onSelectStock(relatedStock)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (!alert.isRead) {
                                        Box(modifier = Modifier.size(9.dp).background(NeonAmber, CircleShape))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = alert.stockName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(shape = RoundedCornerShape(8.dp), color = ClaySky) {
                                        Text(
                                            text = alert.ruleName,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "$relativeStr · $dateStr",
                                    fontSize = 10.sp,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = alert.message,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Post-Alert Price Tracking Strip
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clayRecessed(
                                        cornerRadius = 14.dp,
                                        baseColor = ClaySurfaceRecessed.copy(alpha = 0.72f)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "발동가 ${formatAlertPrice(alert.triggeredPrice, isUS)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextSecondary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (alert.changeRate >= 0) ClayMint else ClayCoral
                                        ) {
                                            Text(
                                                text = "%+,.2f%%".format(alert.changeRate),
                                                style = TabularRateBadge,
                                                color = if (alert.changeRate >= 0) NeonGreen else NeonRed,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "상세 차트",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandPrimary
                                    )
                                }

                                if (livePrice != null && postAlertChangePct != null) {
                                    val isPositive = postAlertChangePct > 0.005
                                    val isNegative = postAlertChangePct < -0.005
                                    val postColor = when {
                                        isPositive -> NeonGreen
                                        isNegative -> NeonRed
                                        else -> TextSecondary
                                    }
                                    val postBg = when {
                                        isPositive -> ClayMint
                                        isNegative -> ClayCoral
                                        else -> ClaySurfaceBright
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "현재가 ${formatAlertPrice(livePrice, isUS)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = postBg
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isNegative) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                                                    contentDescription = null,
                                                    tint = postColor,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "발동 후 %+,.2f%%".format(postAlertChangePct),
                                                    style = TabularRateBadge,
                                                    color = postColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class AlertTrackingStats(
    val trackedCount: Int,
    val avgPostAlertChangePct: Double,
    val upCount: Int,
    val downCount: Int,
    val flatCount: Int
)

@Composable
private fun AlertPerformanceSummaryCard(stats: AlertTrackingStats) {
    val isAvgPositive = stats.avgPostAlertChangePct >= 0.0
    val avgColor = if (isAvgPositive) NeonGreen else NeonRed
    val upRatioPct = if (stats.trackedCount > 0) {
        (stats.upCount * 100) / stats.trackedCount
    } else 0

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alert_performance_summary_card"),
        cornerRadius = 22.dp,
        baseColor = ClaySurfaceBright,
        elevation = 6.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClayIconSphere(color = BrandPrimary, size = 32.dp) {
                    Icon(
                        imageVector = Icons.Filled.Insights,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "알림 발동 후 주가 추적 (${stats.trackedCount}건)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "상승 ${stats.upCount} · 보합 ${stats.flatCount} · 하락 ${stats.downCount} (상승률 ${upRatioPct}%)",
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "평균 변화",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
                Text(
                    text = "%+,.2f%%".format(stats.avgPostAlertChangePct),
                    style = TabularPriceMedium.copy(fontSize = 16.sp),
                    color = avgColor
                )
            }
        }
    }
}

private fun formatAlertPrice(price: Double, isUS: Boolean): String {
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

private fun formatHistoryRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "방금 전"
        diffSec < 3600L -> "${diffSec / 60L}분 전"
        diffSec < 86400L -> "${diffSec / 3600L}시간 전"
        else -> "${diffSec / 86400L}일 전"
    }
}
