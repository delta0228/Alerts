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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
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
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PriceBadgeInk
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
    cornerRadius: Dp = 8.dp,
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
 * Monochrome 4-point Gemini Sparkle vector rendered via Canvas.
 */
@Composable
fun GeminiSparkleIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val path = Path().apply {
            moveTo(cx, h * 0.06f)
            cubicTo(cx + w * 0.02f, cy - h * 0.14f, cx + w * 0.14f, cy - h * 0.02f, w * 0.94f, cy)
            cubicTo(cx + w * 0.14f, cy + h * 0.02f, cx + w * 0.02f, cy + h * 0.14f, cx, h * 0.94f)
            cubicTo(cx - w * 0.02f, cy + h * 0.14f, cx - w * 0.14f, cy + h * 0.02f, w * 0.06f, cy)
            cubicTo(cx - w * 0.14f, cy - h * 0.02f, cx - w * 0.02f, cy - h * 0.14f, cx, h * 0.06f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

/**
 * Reusable PathMeasure branching line Drawing Animation used above expanded drawers
 * (Group Selector, Condition Checklist, Asset Return History).
 */
@Composable
fun DrawingBranchConnector(
    triggerKey: Any,
    originXFraction: Float = 0.5f,
    accentColor: Color = BrandPrimary,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(16.dp)
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
    }
    Canvas(modifier = modifier) {
        val p = progress.value
        val ox = size.width * originXFraction
        val midY = size.height * 0.5f
        val leftPath = Path().apply {
            moveTo(ox, 0f)
            lineTo(ox, midY)
            lineTo(14.dp.toPx(), midY)
            lineTo(14.dp.toPx(), size.height)
        }
        val rightPath = Path().apply {
            moveTo(ox, 0f)
            lineTo(ox, midY)
            lineTo(size.width - 14.dp.toPx(), midY)
            lineTo(size.width - 14.dp.toPx(), size.height)
        }
        listOf(leftPath, rightPath).forEach { branch ->
            val pm = PathMeasure()
            pm.setPath(branch, false)
            val seg = Path()
            pm.getSegment(0f, pm.length * p, seg, true)
            drawPath(
                path = seg,
                color = accentColor,
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        drawCircle(color = accentColor, radius = 2.6.dp.toPx(), center = Offset(ox, midY))
    }
}

/**
 * Minimal Single-Center Monochrome Gemini Sparkle Bottom Bar.
 * All navigation (시세 홈, 조건식 리스트, 알림·규칙·백테스트, 종목 차트) + 30s Cooldown Refresh
 * live unified inside the DrawingHubOverlay triggered by this single icon.
 */
@Composable
fun MinimalBottomCommandDock(
    isHubExpanded: Boolean,
    unreadCount: Int,
    refreshCooldownSeconds: Int,
    onToggleHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hubRotation by animateFloatAsState(
        targetValue = if (isHubExpanded) 45f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "GeminiHubRotate"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ClayCanvasDeep)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("main_bottom_nav_bar")
    ) {
        HorizontalDivider(thickness = 1.dp, color = ClayBorder)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleHub)
                    .testTag("nav_item_hub")
            ) {
                GeminiSparkleIcon(
                    tint = if (isHubExpanded) BrandPrimary else TextPrimary,
                    modifier = Modifier
                        .size(27.dp)
                        .rotate(hubRotation)
                )
                if (unreadCount > 0 && !isHubExpanded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(7.dp)
                            .background(NeonRed, CircleShape)
                    )
                }
            }

            if (refreshCooldownSeconds > 0 && !isHubExpanded) {
                Text(
                    text = "${refreshCooldownSeconds}s",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 18.dp)
                )
            }
        }
    }
}

private data class HubNavSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val isActive: Boolean,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

/**
 * Unified Gemini Drawing-Animation Navigation Hub.
 * - Scrim is rendered as a sibling BEHIND the hub content so every card is 100% clickable immediately.
 * - Includes all 4 equal destinations (시세 홈, 조건식 리스트, 알림·규칙·백테스트, 종목 차트·검색)
 *   PLUS the Chart & Quote Refresh button with a 30-second cooldown indicator.
 */
@Composable
fun DrawingHubOverlay(
    visible: Boolean,
    activeRouteKey: String, // "market" | "scanner" | "alerts" | "chart"
    unreadCount: Int,
    activeRuleCount: Int,
    stockCount: Int,
    refreshCooldownSeconds: Int,
    isRefreshing: Boolean,
    marketIndices: List<MarketIndex>,
    onDismiss: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenAlertsHub: () -> Unit,
    onOpenChart: () -> Unit,
    onRefreshChartAndMarket: () -> Unit
) {
    val drawProgress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        } else {
            drawProgress.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(130))
    ) {
        val progress = drawProgress.value
        val actions = listOf(
            HubNavSpec(
                id = "hub_market",
                title = "시세 홈",
                subtitle = "트리맵 · 도넛 · 그룹",
                badge = "${stockCount}종목",
                isActive = activeRouteKey == "market",
                icon = Icons.Filled.GridView,
                accent = NeonGreen,
                onClick = { onDismiss(); onOpenMarket() }
            ),
            HubNavSpec(
                id = "hub_scanner",
                title = "조건식 리스트",
                subtitle = "AND 체크리스트 필터",
                badge = "AND 필터",
                isActive = activeRouteKey == "scanner",
                icon = Icons.Filled.Bolt,
                accent = NeonAmber,
                onClick = { onDismiss(); onOpenScanner() }
            ),
            HubNavSpec(
                id = "hub_alerts",
                title = "알림 · 백테스트",
                subtitle = "Agent 규칙 · 조합 검증",
                badge = if (unreadCount > 0) "${unreadCount}건" else "규칙 $activeRuleCount",
                isActive = activeRouteKey == "alerts",
                icon = Icons.Filled.NotificationsActive,
                accent = NeonCyan,
                onClick = { onDismiss(); onOpenAlertsHub() }
            ),
            HubNavSpec(
                id = "hub_chart",
                title = "종목 차트 · 검색",
                subtitle = "검색 · 관심 ★ · 지표",
                badge = "차트",
                isActive = activeRouteKey == "chart",
                icon = Icons.AutoMirrored.Filled.ShowChart,
                accent = NeonPurple,
                onClick = { onDismiss(); onOpenChart() }
            )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("drawing_hub_overlay")
        ) {
            // Sibling Scrim Layer (sits behind hub content so cards never lose touch events)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )

            // Interactive Hub Content anchored at BottomCenter
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Live Index Mini Sparklines drawn via PathMeasure
                if (marketIndices.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClaySurface)
                            .drawingStrokeBorder(
                                progress = ((progress - 0.1f) / 0.9f).coerceIn(0f, 1f),
                                color = ClayBorder,
                                cornerRadius = 8.dp
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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

                // 2. Unified 2x2 Navigation Cards (100% clickable immediately!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    actions.chunked(2).forEachIndexed { rowIdx, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEachIndexed { colIdx, item ->
                                val order = rowIdx * 2 + colIdx
                                val nodeStart = order * 0.06f
                                val localProgress = ((progress - nodeStart) / 0.55f).coerceIn(0.25f, 1f)
                                DrawingHubToolNode(
                                    spec = item,
                                    drawProgress = localProgress,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 3. Chart & Market Refresh Action Button with 30-Second Cooldown
                val isOnCooldown = refreshCooldownSeconds > 0
                val canRefresh = !isOnCooldown && !isRefreshing
                val cooldownProgress = if (isOnCooldown) (30 - refreshCooldownSeconds) / 30f else 1f

                Surface(
                    onClick = {
                        if (canRefresh) {
                            onRefreshChartAndMarket()
                        }
                    },
                    enabled = canRefresh,
                    shape = RoundedCornerShape(8.dp),
                    color = if (canRefresh) ClayMint else ClaySurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canRefresh) BrandPrimary else ClayBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("hub_refresh_btn")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (isOnCooldown) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(cooldownProgress.coerceIn(0f, 1f))
                                    .background(BrandPrimary.copy(alpha = 0.14f))
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "차트·시세 갱신",
                                    tint = if (canRefresh) BrandPrimary else TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isRefreshing -> "차트 · 시세 갱신 중..."
                                        isOnCooldown -> "차트 · 시세 갱신 대기 (${refreshCooldownSeconds}초)"
                                        else -> "차트 · 시세 즉시 갱신"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canRefresh) BrandPrimary else TextSecondary
                                )
                            }
                            Text(
                                text = if (isOnCooldown) "쿨타임 30초" else "30s 쿨타임",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canRefresh) BrandPrimary.copy(alpha = 0.8f) else TextMuted
                            )
                        }
                    }
                }

                // 4. Radiating Vector Bezier Branch Tree from Center Gemini Icon
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                ) {
                    val origin = Offset(size.width * 0.5f, size.height)
                    val targets = listOf(
                        Offset(size.width * 0.14f, 0f) to NeonGreen,
                        Offset(size.width * 0.37f, 0f) to NeonAmber,
                        Offset(size.width * 0.63f, 0f) to NeonCyan,
                        Offset(size.width * 0.86f, 0f) to NeonPurple
                    )
                    targets.forEachIndexed { i, (dst, col) ->
                        val p = ((progress - i * 0.04f) / 0.65f).coerceIn(0f, 1f)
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
                                color = col.copy(alpha = 0.78f),
                                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val tip = pm.getPosition(pm.length * p)
                            drawCircle(color = col, radius = 2.4.dp.toPx(), center = tip)
                        }
                    }
                    drawCircle(color = BrandPrimary, radius = 3.dp.toPx(), center = origin)
                }
            }
        }
    }
}

@Composable
private fun DrawingHubToolNode(
    spec: HubNavSpec,
    drawProgress: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = spec.onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (spec.isActive) ClayMint else ClaySurface,
        border = BorderStroke(
            width = if (spec.isActive) 1.2.dp else 1.dp,
            color = if (spec.isActive) BrandPrimary else ClayBorder
        ),
        modifier = modifier
            .alpha(drawProgress.coerceIn(0.4f, 1f))
            .drawingStrokeBorder(
                progress = drawProgress,
                color = spec.accent.copy(alpha = 0.7f),
                cornerRadius = 8.dp,
                strokeWidth = 1.dp
            )
            .testTag(spec.id)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(spec.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.title,
                    tint = spec.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = spec.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (spec.isActive) BrandPrimary else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (spec.isActive) BrandPrimary else ClaySurfaceBright
                    ) {
                        Text(
                            text = spec.badge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (spec.isActive) PriceBadgeInk else TextSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = spec.subtitle,
                    fontSize = 10.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
                .height(16.dp)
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
 * Reusable Drawing-Animated Modal Sheet Overlay used by StockDetailScreen & MarketWatchScreen.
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
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
        } else {
            strokeProgress.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(140))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag)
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
            )
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(160)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(160)
                ) + fadeOut(tween(120)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(ClayCanvas)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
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
