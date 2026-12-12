package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.HoldingEntity
import com.example.engine.DisplayCurrency
import com.example.engine.MarketSessionHelper
import com.example.engine.PortfolioValuationEngine
import com.example.engine.PortfolioValuationSummary
import com.example.model.MarketType
import com.example.model.Stock
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.themedSurfaceCard

/**
 * Compact live market session status strip (KR · US Pre/Regular/After · Crypto 24H) + FX rate badge.
 */
@Composable
fun MarketSessionBadgeStrip(
    usdKrwRate: Double,
    displayCurrency: DisplayCurrency,
    onToggleCurrency: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val now = remember { System.currentTimeMillis() }
    val krSession = remember(now) { MarketSessionHelper.currentSession(MarketType.KOSPI, now) }
    val usSession = remember(now) { MarketSessionHelper.currentSession(MarketType.US, now) }
    val cryptoSession = remember(now) { MarketSessionHelper.currentSession(MarketType.CRYPTO, now) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            "KR" to krSession,
            "US" to usSession,
            "CRYPTO" to cryptoSession
        ).forEach { (label, status) ->
            val dotColor = if (status.isLiveTrading) tokens.signalUp else tokens.textMuted
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = tokens.surface,
                border = BorderStroke(tokens.borderWidth, if (status.isLiveTrading) tokens.borderHighlight.copy(alpha = 0.45f) else tokens.border)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = "$label ${status.label}",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                        color = if (status.isLiveTrading) tokens.textPrimary else tokens.textMuted
                    )
                }
            }
        }

        // USD/KRW FX Rate & Currency Toggle Pill
        Surface(
            onClick = onToggleCurrency,
            shape = RoundedCornerShape(tokens.controlRadius),
            color = tokens.accentTint,
            border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
            modifier = Modifier.testTag("currency_toggle_pill")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CurrencyExchange,
                    contentDescription = "통화 전환",
                    tint = tokens.accent,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "${displayCurrency.code} · ₩%,.0f".format(usdKrwRate),
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = tokens.accent
                )
            }
        }
    }
}

/**
 * Real Portfolio Holdings & Unrealized P&L Card (supports KRW <-> USD conversion).
 */
@Composable
fun RealPortfolioPnlCard(
    summary: PortfolioValuationSummary,
    onToggleCurrency: () -> Unit,
    onOpenHoldingEditor: (Stock?) -> Unit,
    onSelectStock: (Stock) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurfaceCard(highlighted = summary.hasHoldings)
            .padding(12.dp)
            .testTag("real_portfolio_pnl_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "실보유 포트폴리오 (${summary.items.size})",
                    style = GlacialMicroMono.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onToggleCurrency,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceRecessed,
                    border = BorderStroke(tokens.borderWidth, tokens.border)
                ) {
                    Text(
                        text = if (summary.currency == DisplayCurrency.KRW) "₩ KRW" else "$ USD",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = tokens.accentSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    onClick = { onOpenHoldingEditor(null) },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.accent,
                    modifier = Modifier.testTag("add_holding_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "보유 추가",
                            tint = tokens.accentInk,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "보유 입력",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.accentInk
                        )
                    }
                }
            }
        }

        if (!summary.hasHoldings) {
            Text(
                text = "보유 수량과 평단가를 등록하면 실시간 환율(₩%,.0f/$) 기준으로 총 평가손익과 수익률을 자동 집계합니다.".format(summary.usdKrwRate),
                fontSize = 10.5.sp,
                color = tokens.textSecondary,
                lineHeight = 15.sp
            )
        } else {
            val pnlColor = if (summary.totalUnrealizedPnl >= 0.0) tokens.signalUp else tokens.signalDown
            val dailyColor = if (summary.totalDailyPnl >= 0.0) tokens.signalUp else tokens.signalDown

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "총 평가금액",
                        fontSize = 9.5.sp,
                        color = tokens.textMuted
                    )
                    Text(
                        text = PortfolioValuationEngine.formatMoney(summary.totalMarketValue, summary.currency),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = tokens.textPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${PortfolioValuationEngine.formatMoney(summary.totalUnrealizedPnl, summary.currency, signed = true)} (%+.2f%%)".format(summary.totalUnrealizedPnlPct),
                        style = TabularRateBadge.copy(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold),
                        color = pnlColor
                    )
                    Text(
                        text = "일간 ${PortfolioValuationEngine.formatMoney(summary.totalDailyPnl, summary.currency, signed = true)} (%+.2f%%)".format(summary.totalDailyPnlPct),
                        fontSize = 9.5.sp,
                        color = dailyColor
                    )
                }
            }

            HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))

            summary.items.take(6).forEachIndexed { idx, item ->
                val itemColor = if (item.unrealizedPnlDisplay >= 0.0) tokens.signalUp else tokens.signalDown
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectStock(item.stock) }
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = item.stock.name.substringBefore(" ("),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "%.1f%%".format(item.weightPct),
                                style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                                color = tokens.textMuted
                            )
                        }
                        val qtyStr = if (item.quantity % 1.0 == 0.0) "%,.0f".format(item.quantity) else "%,.3f".format(item.quantity)
                        val avgStr = if (item.stock.market.isUsdPriced) "$%,.2f".format(item.avgBuyPriceNative) else "%,.0f원".format(item.avgBuyPriceNative)
                        Text(
                            text = "${qtyStr}주 · 평단 $avgStr",
                            fontSize = 9.5.sp,
                            color = tokens.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = PortfolioValuationEngine.formatMoney(item.marketValueDisplay, summary.currency),
                                style = TabularRateBadge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "%+.2f%%".format(item.unrealizedPnlPct),
                                style = TabularRateBadge.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = itemColor
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "수정",
                            tint = tokens.textMuted,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { onOpenHoldingEditor(item.stock) }
                        )
                    }
                }
                if (idx < summary.items.take(6).lastIndex) {
                    HorizontalDivider(color = tokens.border.copy(alpha = 0.35f))
                }
            }
        }
    }
}

/**
 * Bottom sheet form content for creating/editing/deleting a real stock holding.
 */
@Composable
fun HoldingEditorSheetContent(
    stocks: List<Stock>,
    existingHoldings: List<HoldingEntity>,
    initialStock: Stock?,
    onSaveHolding: (symbol: String, quantity: Double, avgBuyPrice: Double, memo: String) -> Unit,
    onDeleteHolding: (symbol: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppTokens.current
    var selectedSymbol by remember(initialStock, stocks) {
        mutableStateOf(initialStock?.symbol ?: stocks.firstOrNull()?.symbol ?: "005930")
    }
    val selectedStock = remember(selectedSymbol, stocks) {
        stocks.find { it.symbol == selectedSymbol } ?: stocks.firstOrNull()
    }
    val existing = remember(selectedSymbol, existingHoldings) {
        existingHoldings.find { it.symbol.equals(selectedSymbol, ignoreCase = true) }
    }

    var qtyText by remember(selectedSymbol, existing) {
        mutableStateOf(existing?.quantity?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
    }
    var avgPriceText by remember(selectedSymbol, existing, selectedStock) {
        mutableStateOf(
            existing?.avgBuyPrice?.let { "%.2f".format(it).removeSuffix(".00") }
                ?: selectedStock?.currentPrice?.takeIf { it > 0.0 }?.let { "%.2f".format(it).removeSuffix(".00") }
                ?: ""
        )
    }
    var memoText by remember(selectedSymbol, existing) { mutableStateOf(existing?.memo.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("종목 선택", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tokens.textSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stocks.forEach { st ->
                val active = st.symbol == selectedSymbol
                Surface(
                    onClick = { selectedSymbol = st.symbol },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (active) tokens.accent else tokens.surfaceRecessed,
                    border = BorderStroke(tokens.borderWidth, if (active) tokens.accent else tokens.border)
                ) {
                    Text(
                        text = st.name.substringBefore(" ("),
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) tokens.accentInk else tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        val unitHint = if (selectedStock?.market?.isUsdPriced == true) "USD ($)" else "KRW (원)"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("보유 수량", fontSize = 10.5.sp, color = tokens.textSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.controlRadius))
                        .background(tokens.surfaceRecessed)
                        .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    BasicTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; errorMsg = null },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(tokens.accent),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (qtyText.isEmpty()) Text("예: 10", fontSize = 12.sp, color = tokens.textMuted)
                            inner()
                        }
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("평균 매수가 ($unitHint)", fontSize = 10.5.sp, color = tokens.textSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.controlRadius))
                        .background(tokens.surfaceRecessed)
                        .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    BasicTextField(
                        value = avgPriceText,
                        onValueChange = { avgPriceText = it; errorMsg = null },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(tokens.accent),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (avgPriceText.isEmpty()) Text("예: 72000", fontSize = 12.sp, color = tokens.textMuted)
                            inner()
                        }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("메모 (선택)", fontSize = 10.5.sp, color = tokens.textSecondary)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.controlRadius))
                    .background(tokens.surfaceRecessed)
                    .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                BasicTextField(
                    value = memoText,
                    onValueChange = { memoText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = tokens.textPrimary, fontSize = 12.sp),
                    cursorBrush = SolidColor(tokens.accent),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (memoText.isEmpty()) Text("예: 장기 적립식, 분할매수 1차", fontSize = 11.sp, color = tokens.textMuted)
                        inner()
                    }
                )
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            Text(errorMsg!!, fontSize = 11.sp, color = tokens.signalDown)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (existing != null) {
                Surface(
                    onClick = {
                        onDeleteHolding(selectedSymbol)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceElevated,
                    border = BorderStroke(tokens.borderWidth, tokens.border)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = tokens.signalDown, modifier = Modifier.size(15.dp))
                        Text("삭제", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = tokens.signalDown)
                    }
                }
            }
            Surface(
                onClick = {
                    val qty = qtyText.replace(",", "").toDoubleOrNull()
                    val avg = avgPriceText.replace(",", "").toDoubleOrNull()
                    if (qty == null || qty <= 0.0) {
                        errorMsg = "보유 수량을 0보다 크게 입력해 주세요."
                    } else if (avg == null || avg <= 0.0) {
                        errorMsg = "평균 매수가를 0보다 크게 입력해 주세요."
                    } else {
                        onSaveHolding(selectedSymbol, qty, avg, memoText)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(tokens.controlRadius),
                color = tokens.accent,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                ) {
                    Text(
                        text = if (existing != null) "보유 정보 저장" else "포트폴리오에 추가",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accentInk
                    )
                }
            }
        }
    }
}
