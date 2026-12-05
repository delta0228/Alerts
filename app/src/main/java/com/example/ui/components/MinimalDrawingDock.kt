package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MarketIndex
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCanvasDeep
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Draws a rounded-rectangle border progressively around its perimeter using PathMeasure
 * whenever `progress` advances from 0f to 1f.
 */
fun Modifier.drawingStrokeBorder(
    progress: Float,
    color: Color,
    cornerRadius: Dp = 12.dp,
    strokeWidth: Dp = 1.2.dp
): Modifier = this.drawWithContent {
    drawContent()
    val clamped = progress.coerceIn(0f, 1f)
    if (clamped <= 0f) return@drawWithContent

    val sw = strokeWidth.toPx()
    val radius = cornerRadius.toPx()
    val fullPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(sw * 0.5f, sw * 0.5f, size.width - sw * 0.5f, size.height - sw * 0.5f),
                cornerRadius = CornerRadius(radius, radius)
            )
        )
    }
    val measure = PathMeasure()
    measure.setPath(fullPath, false)
    val segment = Path()
    measure.getSegment(0f, measure.length * clamped, segment, true)
    drawPath(
        path = segment,
        color = color,
        style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Ultra-minimal consolidated 3-slot bottom command dock:
 *   [ 시세 ]   [ ✦ 통합 허브 ]   [ 알림 ]
 */
@Composable
fun MinimalBottomCommandDock(
    isMarketSelected: Boolean,
    isAlertsSelected: Boolean,
    isHubExpanded: Boolean,
    unreadCount: Int,
    activeRuleCount: Int,
    onSelectMarket: () -> Unit,
    onToggleHub: () -> Unit,
    onSelectAlerts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hubRotation by animateFloatAsState(
        targetValue = if (isHubExpanded) 45f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "HubRotate"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ClayCanvasDeep)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("main_bottom_nav_bar")
    ) {
        HorizontalDivider(thickness = 1.dp, color = ClayBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Market Watch
            MinimalDockTabButton(
                label = "시세",
                icon = Icons.AutoMirrored.Filled.ShowChart,
                selected = isMarketSelected && !isHubExpanded,
                onClick = onSelectMarket,
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_item_market")
            )

            // Center: Sharp Architectural Desk Command Trigger (no generic AI sparkle/glow pill)
            Surface(
                onClick = onToggleHub,
                shape = RoundedCornerShape(4.dp),
                color = if (isHubExpanded) ClaySurfaceBright else BrandPrimary,
                border = BorderStroke(
                    width = 1.dp,
                    color = BrandPrimary
                ),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("nav_item_hub")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "통합 데스크 허브",
                        tint = if (isHubExpanded) BrandPrimary else Color(0xFF041210),
                        modifier = Modifier
                            .size(15.dp)
                            .rotate(hubRotation)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isHubExpanded) "CLOSE" else "DESK",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp,
                        color = if (isHubExpanded) TextPrimary else Color(0xFF041210)
                    )
                }
            }

            // Right: Unified Alerts (History + Rules)
            MinimalDockTabButton(
                label = if (activeRuleCount > 0) "알림·$activeRuleCount" else "알림",
                icon = Icons.Filled.Notifications,
                selected = isAlertsSelected && !isHubExpanded,
                badgeCount = unreadCount,
                onClick = onSelectAlerts,
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_item_alerts")
            )
        }
    }
}

@Composable
private fun MinimalDockTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) BrandPrimary else TextMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .background(NeonRed, CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}

private data class HubActionSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

/**
 * Full Drawing-Animation Consolidated Hub Overlay that blooms from the bottom dock.
 * Draws animated Bezier branch lines from the bottom center hub node to the 2x3 action cards,
 * draws each card's border via PathMeasure, and draws live index sparklines left-to-right.
 */
@Composable
fun DrawingHubOverlay(
    visible: Boolean,
    isMonitoring: Boolean,
    activeRuleCount: Int,
    marketIndices: List<MarketIndex>,
    onDismiss: () -> Unit,
    onOpenBacktest: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenRuleBuilder: () -> Unit,
    onOpenRulesList: () -> Unit,
    onToggleMonitoring: () -> Unit,
    onRefreshMarket: () -> Unit,
    onOpenDocs: () -> Unit
) {
    val drawProgress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        } else {
            drawProgress.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        val progress = drawProgress.value
        val actions = listOf(
            HubActionSpec(
                id = "hub_backtest",
                title = "롱/숏 백테스트",
                subtitle = "1~20년 전략 검증",
                icon = Icons.Filled.AutoGraph,
                accent = NeonCyan,
                onClick = { onDismiss(); onOpenBacktest() }
            ),
            HubActionSpec(
                id = "hub_scanner",
                title = "조건 스캐너",
                subtitle = "RSI·이평·파동 포착",
                icon = Icons.Filled.Bolt,
                accent = NeonAmber,
                onClick = { onDismiss(); onOpenScanner() }
            ),
            HubActionSpec(
                id = "hub_new_rule",
                title = "새 알림 규칙",
                subtitle = "주식·코인 조건 추가",
                icon = Icons.Filled.NotificationsActive,
                accent = NeonGreen,
                onClick = { onDismiss(); onOpenRuleBuilder() }
            ),
            HubActionSpec(
                id = "hub_rules_list",
                title = "감시 규칙 (${activeRuleCount})",
                subtitle = "규칙 On/Off · 삭제",
                icon = Icons.AutoMirrored.Filled.ListAlt,
                accent = NeonPurple,
                onClick = { onDismiss(); onOpenRulesList() }
            ),
            HubActionSpec(
                id = "hub_monitor",
                title = if (isMonitoring) "감시 일시정지" else "감시 재개",
                subtitle = if (isMonitoring) "실시간 감시 활성" else "현재 일시정지됨",
                icon = Icons.Filled.Refresh,
                accent = if (isMonitoring) BrandPrimary else TextSecondary,
                onClick = { onToggleMonitoring(); onRefreshMarket() }
            ),
            HubActionSpec(
                id = "hub_docs",
                title = "아키텍처 명세",
                subtitle = "엔진·데이터 구조",
                icon = Icons.Filled.Description,
                accent = TextPrimary,
                onClick = { onDismiss(); onOpenDocs() }
            )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("drawing_hub_overlay")
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Live Index Mini Sparklines drawn via PathMeasure
                if (marketIndices.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ClaySurface)
                            .drawingStrokeBorder(
                                progress = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f),
                                color = ClayBorder,
                                cornerRadius = 6.dp
                            )
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        marketIndices.take(4).forEach { idx ->
                            DrawingIndexMiniItem(
                                index = idx,
                                drawProgress = progress,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 2. Consolidated 2x3 Tool Nodes with Drawing Border Reveal
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    actions.chunked(2).forEachIndexed { rowIdx, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEachIndexed { colIdx, item ->
                                val order = rowIdx * 2 + colIdx
                                val nodeStart = order * 0.08f
                                val localProgress = ((progress - nodeStart) / 0.55f).coerceIn(0f, 1f)
                                DrawingHubToolNode(
                                    spec = item,
                                    drawProgress = localProgress,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 3. Animated Vector Bezier Branch Tree radiating from Bottom Dock Center
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    val origin = Offset(size.width * 0.5f, size.height)
                    val targets = listOf(
                        Offset(size.width * 0.16f, 0f) to NeonCyan,
                        Offset(size.width * 0.38f, 0f) to NeonGreen,
                        Offset(size.width * 0.62f, 0f) to NeonAmber,
                        Offset(size.width * 0.84f, 0f) to NeonPurple
                    )
                    targets.forEachIndexed { i, (dst, col) ->
                        val p = ((progress - i * 0.05f) / 0.65f).coerceIn(0f, 1f)
                        if (p > 0f) {
                            val branch = Path().apply {
                                moveTo(origin.x, origin.y)
                                cubicTo(
                                    origin.x, size.height * 0.42f,
                                    dst.x, size.height * 0.58f,
                                    dst.x, dst.y
                                )
                            }
                            val pm = PathMeasure()
                            pm.setPath(branch, false)
                            val partial = Path()
                            pm.getSegment(0f, pm.length * p, partial, true)
                            drawPath(
                                path = partial,
                                color = col.copy(alpha = 0.72f),
                                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val tip = pm.getPosition(pm.length * p)
                            drawCircle(color = col, radius = 2.6.dp.toPx(), center = tip)
                        }
                    }
                    // Origin glow pulse dot
                    drawCircle(
                        color = BrandPrimary.copy(alpha = 0.28f * progress),
                        radius = 7.dp.toPx(),
                        center = origin
                    )
                    drawCircle(
                        color = BrandPrimary,
                        radius = 3.dp.toPx(),
                        center = origin
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawingHubToolNode(
    spec: HubActionSpec,
    drawProgress: Float,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .alpha(drawProgress.coerceIn(0.05f, 1f))
            .clip(RoundedCornerShape(6.dp))
            .background(ClaySurface)
            .drawingStrokeBorder(
                progress = drawProgress,
                color = spec.accent.copy(alpha = 0.65f),
                cornerRadius = 6.dp,
                strokeWidth = 1.dp
            )
            .clickable(onClick = spec.onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp)
            .testTag(spec.id)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(spec.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = spec.title,
                tint = spec.accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = spec.title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = spec.subtitle,
                fontSize = 10.5.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DrawingIndexMiniItem(
    index: MarketIndex,
    drawProgress: Float,
    modifier: Modifier = Modifier
) {
    val lineColor = if (index.isUp) NeonGreen else NeonRed
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = index.title,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary,
            maxLines = 1
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val pts = index.sparkline.takeIf { it.size >= 2 } ?: listOf(1.0, 1.0)
            val minV = pts.minOrNull() ?: 0.0
            val maxV = pts.maxOrNull() ?: 1.0
            val range = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
            val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
            val fullPath = Path().apply {
                pts.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = size.height * 0.85f - (((v - minV) / range).toFloat() * size.height * 0.7f)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            val pm = PathMeasure()
            pm.setPath(fullPath, false)
            val seg = Path()
            pm.getSegment(0f, pm.length * drawProgress.coerceIn(0f, 1f), seg, true)
            drawPath(
                path = seg,
                color = lineColor,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Text(
            text = "%+,.2f%%".format(index.changeRate),
            style = TabularRateBadge.copy(fontSize = 10.sp),
            color = lineColor,
            maxLines = 1
        )
    }
}

/**
 * Reusable Drawing-Animated Modal Sheet Overlay used by StockDetailScreen
 * to reveal consolidated Technicals, AI Long/Short, and Alert Rules on demand.
 */
@Composable
fun DrawingRevealBottomSheet(
    visible: Boolean,
    title: String,
    subtitle: String? = null,
    accentColor: Color = BrandPrimary,
    onDismiss: () -> Unit,
    testTag: String = "drawing_reveal_sheet",
    content: @Composable ColumnScope.() -> Unit
) {
    val strokeProgress = remember { Animatable(0f) }

    LaunchedEffect(visible, title) {
        if (visible) {
            strokeProgress.snapTo(0f)
            strokeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        } else {
            strokeProgress.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag(testTag)
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(180)
                ) + fadeOut(tween(140)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(ClayCanvas)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    // Animated Drawing Accent Line sweeping from center outward along top edge
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    ) {
                        val half = size.width * 0.5f * strokeProgress.value
                        val cx = size.width * 0.5f
                        drawLine(
                            color = accentColor,
                            start = Offset(cx - half, size.height * 0.5f),
                            end = Offset(cx + half, size.height * 0.5f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Sheet Drag Handle + Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(34.dp)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(ClayBorder)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Surface(
                                onClick = onDismiss,
                                shape = CircleShape,
                                color = ClaySurface,
                                border = BorderStroke(1.dp, ClayBorder),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "닫기",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ClayBorder)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        content = content
                    )
                }
            }
        }
    }
}
