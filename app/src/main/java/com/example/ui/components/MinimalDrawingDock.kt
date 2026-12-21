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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.MarketIndex
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.GlacialFrostLine
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.LocalExpressivePalette
import com.example.update.AppUpdateState
import com.example.update.UpdateReleaseInfo
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TelemetryMonoMicro

/**
 * Monochrome 4-point Gemini sparkle icon drawn cleanly on Canvas.
 */
@Composable
fun GeminiSparkleIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, h * 0.04f)
            cubicTo(cx, h * 0.36f, w * 0.64f, cy, w * 0.96f, cy)
            cubicTo(w * 0.64f, cy, cx, h * 0.64f, cx, h * 0.96f)
            cubicTo(cx, h * 0.64f, w * 0.36f, cy, w * 0.04f, cy)
            cubicTo(w * 0.36f, cy, cx, h * 0.36f, cx, h * 0.04f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

/**
 * Reusable PathMeasure drawing-stroke border modifier (draws rounded border from 0..1).
 */
fun Modifier.drawingStrokeBorder(
    progress: Float,
    color: Color,
    cornerRadius: Dp = 8.dp,
    strokeWidth: Dp = 1.dp
): Modifier = drawWithCache {
    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val inset = strokeWidth.toPx() / 2f
    val fullPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(inset, inset, size.width - inset, size.height - inset),
                cornerRadius = cr
            )
        )
    }
    val pm = PathMeasure().apply { setPath(fullPath, false) }
    val segPath = Path()
    onDrawWithContent {
        drawContent()
        val p = progress.coerceIn(0f, 1f)
        if (p > 0.001f) {
            segPath.reset()
            pm.getSegment(0f, pm.length * p, segPath, true)
            drawPath(
                path = segPath,
                color = color,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * Reusable Drawing-Animation Branch Connector used for top Group Selector,
 * Condition Checklist Drawer, and Extra Return History expansion.
 */
@Composable
fun DrawingBranchConnector(
    triggerKey: Int,
    accentColor: Color = LocalExpressivePalette.current.accentPrimary,
    originXFraction: Float = 0.5f,
    modifier: Modifier = Modifier
) {
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val p = progress.value
        val ox = size.width * originXFraction.coerceIn(0.15f, 0.85f)
        val midY = size.height * 0.50f
        val leftX = size.width * 0.04f
        val rightX = size.width * 0.96f

        val stemEnd = (p / 0.35f).coerceIn(0f, 1f) * midY
        drawLine(
            color = accentColor,
            start = Offset(ox, 0f),
            end = Offset(ox, stemEnd),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        val armP = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
        if (armP > 0f) {
            val leftPath = Path().apply {
                moveTo(ox, midY)
                lineTo(leftX, midY)
                lineTo(leftX, size.height)
            }
            val rightPath = Path().apply {
                moveTo(ox, midY)
                lineTo(rightX, midY)
                lineTo(rightX, size.height)
            }
            val pm = PathMeasure()
            val seg = Path()

            pm.setPath(leftPath, false)
            pm.getSegment(0f, pm.length * armP, seg, true)
            drawPath(
                path = seg,
                color = accentColor,
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            seg.reset()
            pm.setPath(rightPath, false)
            pm.getSegment(0f, pm.length * armP, seg, true)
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
 * V3 Expressive Floating Glass Bottom Pill Dock (Chrome-only Glassmorphism).
 * Benchmarked directly from the 2026 Expressive floating pill nav bar:
 * - 3 luminous active pills: ◈ 공간 홈 | ✦ 조건 | ❖ 전략
 * - Plus integrated glowing Gemini Hub button (opens Drawing Hub + Palette + 30s Refresh)
 */
@Composable
fun MinimalBottomCommandDock(
    activeRouteKey: String,
    isHubExpanded: Boolean,
    unreadCount: Int,
    refreshCooldownSeconds: Int,
    onSelectMarket: () -> Unit,
    onSelectScanner: () -> Unit,
    onSelectAlertsHub: () -> Unit,
    onToggleHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    var prevCooldown by remember { mutableIntStateOf(refreshCooldownSeconds) }
    LaunchedEffect(refreshCooldownSeconds) {
        if (prevCooldown > 0 && refreshCooldownSeconds == 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevCooldown = refreshCooldownSeconds
    }
    val dockRadius = if (tokens.isGlassStyle) 22.dp else tokens.cardRadius
    val itemRadius = if (tokens.isGlassStyle) 16.dp else tokens.controlRadius + 2.dp
    val hubRotation by animateFloatAsState(
        targetValue = if (isHubExpanded) 45f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "GeminiHubRotate"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("main_bottom_nav_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(dockRadius))
                .background(tokens.sheetBg)
                .border(
                    width = tokens.borderWidth,
                    color = if (isHubExpanded) tokens.borderHighlight else tokens.border,
                    shape = RoundedCornerShape(dockRadius)
                )
                .padding(horizontal = 5.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FloatingDockPillTab(
                symbol = "△",
                label = "시세 홈",
                selected = activeRouteKey == "market" && !isHubExpanded,
                cornerRadius = itemRadius,
                onClick = onSelectMarket,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_tab_market")
            )
            FloatingDockPillTab(
                symbol = "◇",
                label = "조건",
                selected = activeRouteKey == "scanner" && !isHubExpanded,
                cornerRadius = itemRadius,
                onClick = onSelectScanner,
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("dock_tab_scanner")
            )
            FloatingDockPillTab(
                symbol = "○",
                label = "전략",
                selected = activeRouteKey == "alerts" && !isHubExpanded,
                badgeDot = unreadCount > 0,
                cornerRadius = itemRadius,
                onClick = onSelectAlertsHub,
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("dock_tab_alerts")
            )

            // Integrated Themed Gemini Hub & 30s Refresh Trigger
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(itemRadius))
                    .background(
                        if (isHubExpanded) tokens.accent
                        else tokens.surfaceElevated.copy(alpha = 0.72f)
                    )
                    .border(
                        tokens.borderWidth,
                        if (isHubExpanded) tokens.accent else tokens.border,
                        RoundedCornerShape(itemRadius)
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleHub()
                    }
                    .testTag("nav_item_hub")
            ) {
                GeminiSparkleIcon(
                    tint = if (isHubExpanded) tokens.accentInk else tokens.accent,
                    modifier = Modifier
                        .size(21.dp)
                        .rotate(hubRotation)
                )
                if (refreshCooldownSeconds > 0 && !isHubExpanded) {
                    Text(
                        text = "${refreshCooldownSeconds}",
                        style = TelemetryMonoMicro.copy(fontSize = 8.sp),
                        color = tokens.textPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 3.dp, bottom = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingDockPillTab(
    symbol: String,
    label: String,
    selected: Boolean,
    cornerRadius: Dp = 6.dp,
    badgeDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(cornerRadius))
            .background(if (selected) tokens.accent else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Text(
                text = symbol,
                fontSize = 13.sp,
                color = if (selected) tokens.accentInk else tokens.textSecondary
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) tokens.accentInk else tokens.textSecondary,
                maxLines = 1
            )
        }
        if (badgeDot && !selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 10.dp)
                    .size(6.dp)
                    .background(tokens.accent, CircleShape)
            )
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
 * Clickable V3 Luminous Gemini Drawing-Animation Hub Overlay.
 * Includes Palette Switcher, Live Index Sparklines, 4 equal destinations, and 30s Cooldown Refresh.
 */
@Composable
fun DrawingHubOverlay(
    visible: Boolean,
    activeRouteKey: String,
    selectedThemeMode: AppThemeMode = AppThemeMode.GLACIAL_NORDIC,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    selectedPalette: ExpressivePaletteId,
    onSelectPalette: (ExpressivePaletteId) -> Unit,
    updateState: AppUpdateState = AppUpdateState.Idle,
    onCheckAppUpdate: () -> Unit = {},
    onDownloadAndInstallUpdate: (UpdateReleaseInfo) -> Unit = {},
    onInstallReadyApk: (java.io.File) -> Unit = {},
    backupStatusMessage: String? = null,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    marketIndices: List<MarketIndex>,
    stockCount: Int,
    activeRuleCount: Int,
    unreadCount: Int,
    refreshCooldownSeconds: Int,
    isRefreshing: Boolean,
    onDismiss: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenAlertsHub: () -> Unit,
    onOpenChart: () -> Unit,
    onOpenSmartMoney: (Int) -> Unit = {},
    onOpenFactCheck: () -> Unit = {},
    onRefreshChartAndMarket: () -> Unit
) {
    val pal = LocalExpressivePalette.current
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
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
        exit = fadeOut(tween(140))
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
                accent = GlacialFrostLine,
                onClick = { onDismiss(); onOpenMarket() }
            ),
            HubNavSpec(
                id = "hub_scanner",
                title = "조건식 리스트",
                subtitle = "AND 체크리스트 필터",
                badge = "AND 필터",
                isActive = activeRouteKey == "scanner",
                icon = Icons.Filled.Bolt,
                accent = pal.positive,
                onClick = { onDismiss(); onOpenScanner() }
            ),
            HubNavSpec(
                id = "hub_alerts",
                title = "알림 · 백테스트",
                subtitle = "Agent 규칙 · 조합 검증",
                badge = if (unreadCount > 0) "${unreadCount}건" else "규칙 $activeRuleCount",
                isActive = activeRouteKey == "alerts",
                icon = Icons.Filled.NotificationsActive,
                accent = pal.accentSecondary,
                onClick = { onDismiss(); onOpenAlertsHub() }
            ),
            HubNavSpec(
                id = "hub_chart",
                title = "종목 차트 · 검색",
                subtitle = "검색 · 관심 ★ · 지표",
                badge = "차트",
                isActive = activeRouteKey == "chart",
                icon = Icons.AutoMirrored.Filled.ShowChart,
                accent = GlacialFrostLine.copy(alpha = 0.78f),
                onClick = { onDismiss(); onOpenChart() }
            )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("drawing_hub_overlay")
        ) {
            // Sibling Scrim Layer (sits behind hub cards so every card is 100% clickable)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.80f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )

            // Interactive Luminous Hub Column
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // 0. Unified Theme Mode Switcher (NORDIC · LUMINOUS · DESK) + Palette Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.cardRadius))
                        .background(tokens.sheetBg)
                        .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.cardRadius))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "THEME ENGINE",
                                style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                                color = tokens.accent
                            )
                            Text(
                                text = selectedThemeMode.subtitle,
                                fontSize = 10.sp,
                                color = tokens.textSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            AppThemeMode.entries.forEach { mode ->
                                val active = mode == selectedThemeMode
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectThemeMode(mode)
                                    },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = if (active) tokens.accent else tokens.surfaceElevated.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        tokens.borderWidth,
                                        if (active) tokens.accent else tokens.border
                                    ),
                                    modifier = Modifier.testTag("theme_mode_${mode.shortLabel.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.shortLabel,
                                        style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                        color = if (active) tokens.accentInk else tokens.textSecondary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.border.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "△  PALETTE",
                                style = GlacialMicroMono.copy(fontSize = 8.sp),
                                color = tokens.textMuted
                            )
                            Text(
                                text = selectedPalette.titleFor(selectedThemeMode),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            ExpressivePaletteId.entries.forEach { entry ->
                                val active = entry == selectedPalette
                                Surface(
                                    onClick = { onSelectPalette(entry) },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = if (active) tokens.accent else Color.White.copy(alpha = 0.05f),
                                    border = BorderStroke(
                                        tokens.borderWidth,
                                        if (active) tokens.accent else tokens.border
                                    )
                                ) {
                                    Text(
                                        text = entry.labelFor(selectedThemeMode),
                                        style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                                        color = if (active) tokens.accentInk else tokens.textSecondary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.border.copy(alpha = 0.5f))

                    // In-App GitHub Releases One-Click Update Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = "앱 업데이트",
                                tint = tokens.accentSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Column {
                                Text(
                                    text = "STOCKY v${BuildConfig.VERSION_NAME}",
                                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = when (updateState) {
                                        is AppUpdateState.Idle -> "GitHub Releases 최신 APK 확인"
                                        is AppUpdateState.Checking -> "최신 릴리스 확인 중..."
                                        is AppUpdateState.UpToDate -> "최신 버전 사용 중 (${updateState.latestTag})"
                                        is AppUpdateState.UpdateAvailable -> "새 버전 ${updateState.release.tagName} 다운로드 가능"
                                        is AppUpdateState.Downloading -> "APK 다운로드 중 ${(updateState.progress * 100).toInt()}%"
                                        is AppUpdateState.ReadyToInstall -> "${updateState.release.tagName} 설치 준비 완료"
                                        is AppUpdateState.Error -> updateState.message
                                    },
                                    fontSize = 9.5.sp,
                                    color = when (updateState) {
                                        is AppUpdateState.UpdateAvailable, is AppUpdateState.ReadyToInstall -> tokens.signalUp
                                        is AppUpdateState.Error -> tokens.signalDown
                                        else -> tokens.textSecondary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = {
                                when (updateState) {
                                    is AppUpdateState.UpdateAvailable -> onDownloadAndInstallUpdate(updateState.release)
                                    is AppUpdateState.ReadyToInstall -> onInstallReadyApk(updateState.apkFile)
                                    is AppUpdateState.Checking, is AppUpdateState.Downloading -> Unit
                                    else -> onCheckAppUpdate()
                                }
                            },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = when (updateState) {
                                is AppUpdateState.UpdateAvailable, is AppUpdateState.ReadyToInstall -> tokens.accent
                                else -> tokens.surfaceElevated
                            },
                            border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                            modifier = Modifier.testTag("hub_app_update_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    tint = when (updateState) {
                                        is AppUpdateState.UpdateAvailable, is AppUpdateState.ReadyToInstall -> tokens.accentInk
                                        else -> tokens.accent
                                    },
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = when (updateState) {
                                        is AppUpdateState.Checking -> "확인 중"
                                        is AppUpdateState.UpdateAvailable -> "APK 설치"
                                        is AppUpdateState.Downloading -> "${(updateState.progress * 100).toInt()}%"
                                        is AppUpdateState.ReadyToInstall -> "지금 설치"
                                        else -> "업데이트"
                                    },
                                    style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = when (updateState) {
                                        is AppUpdateState.UpdateAvailable, is AppUpdateState.ReadyToInstall -> tokens.accentInk
                                        else -> tokens.textPrimary
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.border.copy(alpha = 0.5f))

                    // JSON Backup & Restore Strip (Groups · Holdings · Rules · Custom Modules)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DATA BACKUP (JSON)",
                                style = GlacialMicroMono.copy(fontSize = 8.sp),
                                color = tokens.textMuted
                            )
                            Text(
                                text = backupStatusMessage ?: "관심그룹 · 보유종목 · 알림규칙 백업/복원",
                                fontSize = 9.5.sp,
                                color = if (backupStatusMessage != null) tokens.signalUp else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExportBackup()
                                },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = tokens.surfaceElevated,
                                border = BorderStroke(tokens.borderWidth, tokens.border),
                                modifier = Modifier.testTag("hub_backup_export_btn")
                            ) {
                                Text(
                                    text = "내보내기",
                                    style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onImportBackup()
                                },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = tokens.surfaceElevated,
                                border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                                modifier = Modifier.testTag("hub_backup_import_btn")
                            ) {
                                Text(
                                    text = "복원",
                                    style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = tokens.accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 1. Live Index Sparklines Strip
                if (marketIndices.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(pal.surfaceGlassSolid.copy(alpha = 0.96f))
                            .border(1.dp, pal.borderLuminous, RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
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

                // 2. Four Equal Interactive Navigation Cards (2x2 Grid)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions.chunked(2).forEachIndexed { rowIdx, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEachIndexed { colIdx, item ->
                                val staggerIdx = rowIdx * 2 + colIdx
                                val localProgress = ((progress - staggerIdx * 0.08f) / 0.65f).coerceIn(0f, 1f)
                                DrawingHubToolNode(
                                    spec = item,
                                    drawProgress = localProgress,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 2.5 Smart Money (Nasdaq Futures COT Long/Short + Famous Investor 13F) Quick Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onOpenSmartMoney(0)
                        },
                        shape = RoundedCornerShape(tokens.cardRadius),
                        color = tokens.sheetBg,
                        border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_nasdaq_cot_btn")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
                            Text(
                                text = "NQ=F 선물 롱/숏",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.signalUp
                            )
                            Text(
                                text = "CFTC COT 공식 포지션",
                                fontSize = 9.sp,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onOpenSmartMoney(1)
                        },
                        shape = RoundedCornerShape(tokens.cardRadius),
                        color = tokens.sheetBg,
                        border = BorderStroke(tokens.borderWidth, tokens.border),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_open_guru_13f_btn")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
                            Text(
                                text = "유명 투자자 13F",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.accent
                            )
                            Text(
                                text = "버핏 · 우드 · 버리 · 애크먼",
                                fontSize = 9.sp,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                // 2.7 Trusted-Source Fact-Check Pipeline Quick Entry
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                        onOpenFactCheck()
                    },
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = tokens.sheetBg,
                    border = BorderStroke(
                        tokens.borderWidth,
                        if (activeRouteKey == "fact_check") tokens.accent else tokens.borderHighlight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_open_fact_check_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "신뢰 출처 팩트체크 · 근거 검증",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.accentSecondary
                            )
                            Text(
                                text = "Tier 1/2 공식 원문 대조 · VERIFIED 전용 알림",
                                fontSize = 9.sp,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = tokens.surfaceElevated,
                            border = BorderStroke(tokens.borderWidth, tokens.borderHighlight)
                        ) {
                            Text(
                                text = "4-STAGE",
                                style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                                color = tokens.signalUp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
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
                    color = if (canRefresh) pal.accentPrimary else pal.surfaceGlassSolid,
                    border = BorderStroke(
                        width = 0.9.dp,
                        color = if (canRefresh) pal.accentPrimary else GlacialFrostLine.copy(alpha = 0.26f)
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
                                    .background(pal.accentPrimary.copy(alpha = 0.16f))
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "차트 시세 갱신",
                                    tint = if (canRefresh) pal.accentPrimaryInk else pal.textSub,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when {
                                        isRefreshing -> "차트 · 시세 갱신 중..."
                                        isOnCooldown -> "차트 · 시세 갱신 대기 (${refreshCooldownSeconds}초)"
                                        else -> "차트 · 시세 즉시 갱신"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (canRefresh) pal.accentPrimaryInk else pal.textSub
                                )
                            }
                            Text(
                                text = if (isOnCooldown) "쿨타임 30초" else "30s 쿨타임",
                                style = TelemetryMonoMicro.copy(fontSize = 9.5.sp),
                                color = if (canRefresh) pal.accentPrimaryInk.copy(alpha = 0.8f) else pal.textMuted
                            )
                        }
                    }
                }

                // 4. Glacial Frost Drawing Branch Curves originating from Gemini Hub button
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                ) {
                    val ox = size.width * 0.88f
                    val oy = size.height
                    val targets = listOf(0.14f, 0.38f, 0.62f, 0.86f)
                    val colors = listOf(
                        GlacialFrostLine,
                        pal.positive,
                        pal.accentSecondary,
                        GlacialFrostLine.copy(alpha = 0.62f)
                    )

                    targets.forEachIndexed { idx, xRatio ->
                        val tx = size.width * xRatio
                        val full = Path().apply {
                            moveTo(ox, oy)
                            cubicTo(
                                ox, oy * 0.42f,
                                tx, oy * 0.52f,
                                tx, 2.dp.toPx()
                            )
                        }
                        val pm = PathMeasure()
                        pm.setPath(full, false)
                        val seg = Path()
                        pm.getSegment(0f, pm.length * progress, seg, true)
                        drawPath(
                            path = seg,
                            color = colors[idx],
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        if (progress > 0.72f) {
                            drawCircle(
                                color = colors[idx],
                                radius = 2.6.dp.toPx(),
                                center = Offset(tx, 2.dp.toPx())
                            )
                        }
                    }
                    drawCircle(
                        color = pal.accentPrimary,
                        radius = 3.2.dp.toPx(),
                        center = Offset(ox, oy - 2.dp.toPx())
                    )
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
    val pal = LocalExpressivePalette.current
    Surface(
        onClick = spec.onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (spec.isActive) pal.surfaceGlassSolid else pal.surfaceGlassSolid.copy(alpha = 0.96f),
        border = BorderStroke(
            width = if (spec.isActive) 1.2.dp else 0.8.dp,
            color = if (spec.isActive) GlacialFrostLine.copy(alpha = 0.72f) else spec.accent.copy(alpha = 0.28f + 0.25f * drawProgress)
        ),
        modifier = modifier
            .height(60.dp)
            .testTag(spec.id)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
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
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = spec.title,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (spec.isActive) pal.accentPrimary else pal.textMain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (spec.isActive) pal.accentPrimary else Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = spec.badge,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (spec.isActive) pal.accentPrimaryInk else pal.textSub,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = spec.subtitle,
                    fontSize = 9.5.sp,
                    color = pal.textSub,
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
    val pal = LocalExpressivePalette.current
    val lineColor = if (index.isUp) pal.positive else pal.negative
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = index.title,
            style = TelemetryMonoMicro.copy(fontSize = 8.5.sp),
            color = pal.textSub,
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
 * Reusable V3 Luminous Drawing-Animated Modal Sheet Overlay.
 */
@Composable
fun DrawingRevealBottomSheet(
    visible: Boolean,
    title: String,
    subtitle: String? = null,
    accentColor: Color = LocalExpressivePalette.current.accentPrimary,
    onDismiss: () -> Unit,
    testTag: String = "drawing_reveal_sheet",
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalExpressivePalette.current
    val tokens = LocalAppTokens.current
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
                    .background(tokens.overlayScrim)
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
                        .clip(RoundedCornerShape(topStart = tokens.sheetRadius, topEnd = tokens.sheetRadius))
                        .background(tokens.sheetBg)
                        .border(
                            tokens.borderWidth,
                            tokens.border,
                            RoundedCornerShape(topStart = tokens.sheetRadius, topEnd = tokens.sheetRadius)
                        )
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
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.22f))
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
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = pal.textMain
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        fontSize = 11.sp,
                                        color = pal.textSub
                                    )
                                }
                            }
                            Surface(
                                onClick = onDismiss,
                                shape = CircleShape,
                                color = pal.surfaceGlassSolid,
                                border = BorderStroke(1.dp, pal.borderLuminous),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "닫기",
                                        tint = pal.textMain,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        content = content
                    )
                }
            }
        }
    }
}
