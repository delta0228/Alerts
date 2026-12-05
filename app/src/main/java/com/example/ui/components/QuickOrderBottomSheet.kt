package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MarketType
import com.example.model.Stock
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClayOuterShadow
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.StockBlue
import com.example.ui.theme.StockRed
import com.example.ui.theme.TabularOrderBook
import com.example.ui.theme.TabularPriceLarge
import com.example.ui.theme.TabularPriceMedium
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class OrderSide {
    BUY, SELL
}

data class OrderBookLevel(
    val price: Double,
    val volume: Int,
    val ratio: Float,
    val isAsk: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickOrderBottomSheet(
    stock: Stock,
    onDismiss: () -> Unit,
    onExecuteOrder: (stock: Stock, side: OrderSide, price: Double, quantity: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var selectedSide by remember { mutableStateOf(OrderSide.BUY) }
    var orderPrice by remember { mutableDoubleStateOf(stock.currentPrice) }
    var orderQuantity by remember { mutableIntStateOf(10) }
    var orderExecuted by remember { mutableStateOf(false) }

    val orderBookLevels = remember(stock, orderPrice) {
        val basePrice = stock.currentPrice
        val step = when {
            stock.market.isUsdPriced && basePrice < 1.0 -> 0.005
            stock.market.isUsdPriced && basePrice < 10.0 -> 0.05
            stock.market.isUsdPriced -> 0.5
            basePrice > 100000 -> 500.0
            else -> 100.0
        }
        val asks = listOf(
            OrderBookLevel(basePrice + step * 5, 240, 0.45f, true),
            OrderBookLevel(basePrice + step * 4, 520, 0.75f, true),
            OrderBookLevel(basePrice + step * 3, 380, 0.60f, true),
            OrderBookLevel(basePrice + step * 2, 850, 0.95f, true),
            OrderBookLevel(basePrice + step * 1, 620, 0.80f, true)
        )
        val bids = listOf(
            OrderBookLevel(basePrice, 910, 1.0f, false),
            OrderBookLevel(basePrice - step * 1, 750, 0.85f, false),
            OrderBookLevel(basePrice - step * 2, 430, 0.55f, false),
            OrderBookLevel(basePrice - step * 3, 610, 0.70f, false),
            OrderBookLevel(basePrice - step * 4, 300, 0.40f, false)
        )
        asks to bids
    }

    val totalAmount = orderPrice * orderQuantity

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ClaySurface,
        scrimColor = TextPrimary.copy(alpha = 0.35f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(46.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ClayOuterShadow)
            )
        },
        modifier = modifier.testTag("quick_order_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header: Stock Info & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stock.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = ClaySky) {
                            Text(
                                text = stock.symbol,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "실시간 호가 기반 즉시 체결 주문",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .claySurface(cornerRadius = 18.dp, baseColor = ClaySurfaceBright, elevation = 4.dp)
                        .testTag("close_order_sheet_btn")
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "닫기", tint = TextMuted)
                }
            }

            // 2. 3D Segmented Buy / Sell Clay Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayRecessed(cornerRadius = 20.dp, baseColor = ClaySurfaceRecessed)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isBuy = selectedSide == OrderSide.BUY
                ClayChip(
                    selected = isBuy,
                    onClick = {
                        selectedSide = OrderSide.BUY
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    selectedColor = NeonGreen,
                    unselectedColor = Color.Transparent,
                    selectedContentColor = Color.White,
                    unselectedContentColor = TextSecondary,
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(1f).testTag("tab_buy")
                ) {
                    Text(text = "매수 (BUY)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                val isSell = selectedSide == OrderSide.SELL
                ClayChip(
                    selected = isSell,
                    onClick = {
                        selectedSide = OrderSide.SELL
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    selectedColor = NeonRed,
                    unselectedColor = Color.Transparent,
                    selectedContentColor = Color.White,
                    unselectedContentColor = TextSecondary,
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(1f).testTag("tab_sell")
                ) {
                    Text(text = "매도 (SELL)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            // 3. Recessed Clay Mini Order Book
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayRecessed(cornerRadius = 22.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.85f))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("호가 (매도잔량)", fontSize = 11.sp, color = TextMuted)
                    Text("수량 잔량 게이지", fontSize = 11.sp, color = TextMuted)
                    Text("호가 (매수잔량)", fontSize = 11.sp, color = TextMuted)
                }
                Spacer(modifier = Modifier.height(6.dp))

                orderBookLevels.first.takeLast(3).forEach { ask ->
                    OrderBookRow(
                        level = ask,
                        isSelected = orderPrice == ask.price,
                        onSelectPrice = {
                            orderPrice = ask.price
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .claySurface(cornerRadius = 12.dp, baseColor = ClaySurfaceBright, elevation = 3.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("현재가", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = com.example.model.formatAssetPrice(stock.currentPrice, stock.market),
                        style = TabularPriceMedium,
                        color = if (stock.isRising) NeonGreen else NeonRed
                    )
                    Text(
                        text = "%+,.2f%%".format(stock.changeRate),
                        style = TabularRateBadge,
                        color = if (stock.isRising) NeonGreen else NeonRed
                    )
                }

                orderBookLevels.second.take(3).forEach { bid ->
                    OrderBookRow(
                        level = bid,
                        isSelected = orderPrice == bid.price,
                        onSelectPrice = {
                            orderPrice = bid.price
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
            }

            // 4. Clay Price & Quantity Stepper Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCard(
                    modifier = Modifier.weight(1.2f),
                    cornerRadius = 20.dp,
                    baseColor = ClaySurfaceBright,
                    elevation = 5.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text("주문 단가", fontSize = 11.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val step = if (stock.market.isUsdPriced) (if (orderPrice < 1.0) 0.005 else if (orderPrice < 10.0) 0.05 else 0.5) else if (orderPrice > 100000) 500.0 else 100.0
                                orderPrice = (orderPrice - step).coerceAtLeast(if (stock.market.isUsdPriced) 0.0001 else 1.0)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .clayRecessed(cornerRadius = 15.dp, baseColor = ClaySurfaceRecessed)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "감소", tint = TextPrimary, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = com.example.model.formatAssetPrice(orderPrice, stock.market, includeUnit = stock.market.isUsdPriced),
                            style = TabularPriceMedium,
                            color = TextPrimary
                        )
                        IconButton(
                            onClick = {
                                val step = if (stock.market.isUsdPriced) (if (orderPrice < 1.0) 0.005 else if (orderPrice < 10.0) 0.05 else 0.5) else if (orderPrice > 100000) 500.0 else 100.0
                                orderPrice += step
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .clayRecessed(cornerRadius = 15.dp, baseColor = ClaySurfaceRecessed)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "증가", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                ClayCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    baseColor = ClaySurfaceBright,
                    elevation = 5.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text("주문 수량", fontSize = 11.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                orderQuantity = (orderQuantity - 5).coerceAtLeast(1)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "수량 감소", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "${orderQuantity}주",
                            style = TabularPriceMedium,
                            color = TextPrimary
                        )
                        IconButton(
                            onClick = {
                                orderQuantity += 5
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .clayRecessed(cornerRadius = 16.dp, baseColor = ClaySurfaceRecessed)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "수량 증가", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Quick Percentage Clay Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10 to "10%", 25 to "25%", 50 to "50%", 100 to "최대").forEach { (qty, label) ->
                    val isSelected = orderQuantity == qty
                    ClayChip(
                        selected = isSelected,
                        onClick = {
                            orderQuantity = qty
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        selectedColor = BrandPrimary,
                        unselectedColor = ClaySurfaceBright,
                        selectedContentColor = Color.White,
                        unselectedContentColor = TextSecondary,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Total Amount Display
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("총 체결 예상 금액", fontSize = 13.sp, color = TextSecondary)
                Text(
                    text = com.example.model.formatAssetPrice(totalAmount, stock.market),
                    style = TabularPriceLarge,
                    color = if (selectedSide == OrderSide.BUY) NeonGreen else NeonRed
                )
            }

            // 5. Claymorphic Slide-to-Execute Pill Track
            if (!orderExecuted) {
                SlideToExecuteSlider(
                    side = selectedSide,
                    onExecute = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        orderExecuted = true
                        onExecuteOrder(stock, selectedSide, orderPrice, orderQuantity)
                        scope.launch {
                            delay(1200)
                            sheetState.hide()
                            onDismiss()
                        }
                    }
                )
            } else {
                ClayCard(
                    cornerRadius = 22.dp,
                    baseColor = if (selectedSide == OrderSide.BUY) ClayMint else ClayCoral,
                    elevation = 5.dp,
                    accentBorder = if (selectedSide == OrderSide.BUY) NeonGreen else NeonRed,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth().height(58.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (selectedSide == OrderSide.BUY) NeonGreen else NeonRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stock.name} ${if (selectedSide == OrderSide.BUY) "매수" else "매도"} 체결 완료!",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderBookRow(
    level: OrderBookLevel,
    isSelected: Boolean,
    onSelectPrice: () -> Unit
) {
    val bgGaugeColor = if (level.isAsk) NeonRed.copy(alpha = 0.14f) else NeonGreen.copy(alpha = 0.14f)
    val textColor = if (level.isAsk) StockRed else StockBlue

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) ClaySurfaceBright else Color.Transparent)
            .clickable { onSelectPrice() }
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(level.ratio)
                .align(if (level.isAsk) Alignment.CenterEnd else Alignment.CenterStart)
                .clip(RoundedCornerShape(6.dp))
                .background(bgGaugeColor)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (level.isAsk) {
                Text(text = "%,.0f".format(level.price), style = TabularOrderBook, color = textColor)
                Text(text = "${level.volume}", fontSize = 11.sp, color = TextMuted)
                Text("-", fontSize = 11.sp, color = Color.Transparent)
            } else {
                Text("-", fontSize = 11.sp, color = Color.Transparent)
                Text(text = "${level.volume}", fontSize = 11.sp, color = TextMuted)
                Text(text = "%,.0f".format(level.price), style = TabularOrderBook, color = textColor)
            }
        }
    }
}

@Composable
fun SlideToExecuteSlider(
    side: OrderSide,
    onExecute: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    val primaryColor = if (side == OrderSide.BUY) NeonGreen else NeonRed
    val actionText = if (side == OrderSide.BUY) "밀어서 즉시 매수 실행" else "밀어서 즉시 매도 실행"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clayRecessed(cornerRadius = 30.dp, baseColor = ClaySurfaceRecessed, accentBorder = primaryColor.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(30.dp))
            .testTag("slide_to_execute_container")
    ) {
        val widthPx = with(density) { (maxWidth - 60.dp).toPx() }
        val progress = (offsetX / widthPx).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.14f), primaryColor.copy(alpha = 0.35f))
                    )
                )
        )

        Text(
            text = actionText,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = TextPrimary.copy(alpha = (1f - progress * 0.7f).coerceAtLeast(0.25f)),
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .size(60.dp)
                .padding(5.dp)
                .clayPill(color = primaryColor, cornerRadius = 25.dp, elevation = 6.dp)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        val newOffset = (offsetX + delta).coerceIn(0f, widthPx)
                        if (newOffset != offsetX) {
                            offsetX = newOffset
                        }
                    },
                    onDragStopped = {
                        if (offsetX >= widthPx * 0.85f) {
                            offsetX = widthPx
                            onExecute()
                        } else {
                            offsetX = 0f
                        }
                    }
                )
                .testTag("slide_handle_pill"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DoubleArrow,
                contentDescription = "밀어서 주문",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
