package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.factcheck.EvaluatedClaim
import com.example.factcheck.EvidenceOrigin
import com.example.factcheck.FactCheckExecutionResult
import com.example.factcheck.FactCheckMode
import com.example.factcheck.FactCheckPreset
import com.example.factcheck.FactCheckSampleCatalog
import com.example.factcheck.SourceTier
import com.example.factcheck.SourceWhitelistRegistry
import com.example.factcheck.UnverifiedAuditLogger
import com.example.ui.theme.GlacialMicroMono
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.themedSurfaceCard

sealed interface FactCheckUiState {
    data object Idle : FactCheckUiState
    data object Running : FactCheckUiState
    data class Ready(
        val execution: FactCheckExecutionResult,
        val notificationNotice: String? = null
    ) : FactCheckUiState
    data class Error(val message: String) : FactCheckUiState
}

/**
 * Gemini Hub integrated Trusted-Source Fact-Check Screen (V4 Glacial Nordic / LocalAppTokens native).
 */
@Composable
fun FactCheckScreen(
    uiState: FactCheckUiState,
    inputText: String,
    factCheckMode: FactCheckMode,
    includeTier2CrossCheck: Boolean,
    includeWhiteHouseConfirm: Boolean,
    onInputTextChange: (String) -> Unit,
    onSelectPreset: (FactCheckPreset) -> Unit,
    onSelectMode: (FactCheckMode) -> Unit,
    onToggleTier2CrossCheck: (Boolean) -> Unit,
    onToggleWhiteHouseConfirm: (Boolean) -> Unit,
    onRunFactCheck: () -> Unit,
    onDispatchVerifiedAlert: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var isDiscrepancyExpanded by remember { mutableStateOf(true) }
    var isOptionsExpanded by remember { mutableStateOf(false) }
    var copyFeedback by remember { mutableStateOf<String?>(null) }
    val whitelist = remember { runCatching { SourceWhitelistRegistry.loadDefault() }.getOrNull() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp)
            .testTag("fact_check_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    onClick = onNavigateBack,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceElevated,
                    border = BorderStroke(tokens.borderWidth, tokens.border),
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("fact_check_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로가기",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "GEMINI HUB · TRUSTED FACT-CHECK",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = tokens.accentSecondary
                    )
                    Text(
                        text = "신뢰 출처 팩트체크 · 근거 검증",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.textPrimary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = tokens.surfaceRecessed,
                border = BorderStroke(tokens.borderWidth, tokens.borderHighlight)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = tokens.signalUp,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "TIER 1/2",
                        style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold),
                        color = tokens.signalUp
                    )
                }
            }
        }

        // 1.5 Mode Switcher (DEMO Sample DB vs LIVE Official Feeds Only — strictly isolated)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .themedSurfaceCard()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FactCheckMode.entries.forEach { mode ->
                    val active = mode == factCheckMode
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (active) tokens.accent else tokens.surfaceRecessed,
                        border = BorderStroke(
                            tokens.borderWidth,
                            if (active) tokens.accent else tokens.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fact_check_mode_${mode.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 7.dp)
                        ) {
                            Text(
                                text = mode.labelKo,
                                fontSize = 10.5.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (active) tokens.accentInk else tokens.textSecondary
                            )
                        }
                    }
                }
            }
            Text(
                text = if (factCheckMode == FactCheckMode.LIVE_ONLY) {
                    "실시간 전용: Fed · NY Fed · Cboe · FRED · Treasury · White House · State · SEC EDGAR · BOJ · Reuters/AP/Bloomberg 실시간 조회 (샘플 DB 미혼입)"
                } else {
                    "데모 샘플 DB: 오프라인 검증·가드레일 시뮬레이션용 내장 공식 문서 사용 ([DEMO 샘플] 배지 표시)"
                },
                fontSize = 9.5.sp,
                lineHeight = 13.5.sp,
                color = tokens.textSecondary
            )
        }

        // 2. Input & Preset Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .themedSurfaceCard()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "샘플 프리셋 / 검증 텍스트 입력",
                    style = GlacialMicroMono.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = tokens.textSecondary
                )
                Surface(
                    onClick = { isOptionsExpanded = !isOptionsExpanded },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tokens.surfaceRecessed,
                    border = BorderStroke(tokens.borderWidth, tokens.border)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "검증 옵션",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textSecondary
                        )
                        Icon(
                            imageVector = if (isOptionsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Preset Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FactCheckSampleCatalog.presets.forEach { preset ->
                    Surface(
                        onClick = { onSelectPreset(preset) },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = tokens.surfaceRecessed,
                        border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                        modifier = Modifier.testTag("fact_check_preset_${preset.id}")
                    ) {
                        Text(
                            text = preset.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Collapsible Verification Options (Demo Simulation Toggles)
            if (isOptionsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.controlRadius))
                        .background(tokens.surfaceRecessed)
                        .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (factCheckMode == FactCheckMode.LIVE_ONLY) {
                        Text(
                            text = "실시간 공식 전용 모드에서는 샘플 시뮬레이션 토글이 비활성화되며 화이트리스트 실시간 피드만 대조합니다.",
                            fontSize = 9.5.sp,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        FactCheckToggleRow(
                            title = "Tier 2 복수 통신사 교차 확인 (Reuters + AP)",
                            checked = includeTier2CrossCheck,
                            onCheckedChange = onToggleTier2CrossCheck
                        )
                        HorizontalDivider(color = tokens.border.copy(alpha = 0.4f))
                        FactCheckToggleRow(
                            title = "당사자(백악관) 공식 발표 확인 포함",
                            checked = includeWhiteHouseConfirm,
                            onCheckedChange = onToggleWhiteHouseConfirm
                        )
                    }
                }
            }

            // Multiline Input Field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 92.dp, max = 160.dp)
                    .clip(RoundedCornerShape(tokens.controlRadius + 2.dp))
                    .background(tokens.surfaceRecessed)
                    .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius + 2.dp))
                    .padding(10.dp)
            ) {
                if (inputText.isBlank()) {
                    Text(
                        text = "뉴스 기사, 영상 자막 또는 리포트 문장을 입력하면 원자 단위로 주장을 추출해 공신력 출처(Tier 1/Tier 2)와 대조합니다.",
                        fontSize = 11.sp,
                        color = tokens.textMuted
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    textStyle = TextStyle(
                        color = tokens.textPrimary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.5.sp
                    ),
                    cursorBrush = SolidColor(tokens.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fact_check_input_field")
                )
            }

            // Action Buttons
            val readyState = uiState as? FactCheckUiState.Ready
            val hasVerified = (readyState?.execution?.alert?.verifiedItems?.size ?: 0) > 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { if (uiState !is FactCheckUiState.Running) onRunFactCheck() },
                    shape = RoundedCornerShape(tokens.controlRadius + 2.dp),
                    color = tokens.accent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fact_check_run_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState is FactCheckUiState.Running) {
                            CircularProgressIndicator(
                                color = tokens.accentInk,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "4단계 검증 실행 중...",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.accentInk
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = tokens.accentInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "팩트체크 실행",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.accentInk
                            )
                        }
                    }
                }

                Surface(
                    onClick = { if (hasVerified) onDispatchVerifiedAlert() },
                    shape = RoundedCornerShape(tokens.controlRadius + 2.dp),
                    color = if (hasVerified) tokens.signalUpTint else tokens.surfaceRecessed,
                    border = BorderStroke(
                        tokens.borderWidth,
                        if (hasVerified) tokens.signalUp else tokens.border
                    ),
                    modifier = Modifier.testTag("fact_check_notify_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "알림 발송",
                            tint = if (hasVerified) tokens.signalUp else tokens.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "알림 발송",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasVerified) tokens.signalUp else tokens.textMuted
                        )
                    }
                }
            }

            if (readyState?.notificationNotice != null) {
                Text(
                    text = readyState.notificationNotice,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.signalUp
                )
            }
        }

        // 3. Pipeline Result Area
        when (uiState) {
            is FactCheckUiState.Idle -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themedSurfaceCard()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "4단계 검증 흐름",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "1) 원자 단위 주장 추출 → 2) Tier 1/Tier 2 화이트리스트 원문 매칭 → 3) 3단계 판정 + 4대 가드레일 → 4) VERIFIED 전용 메인 알림 & 제외 로그 저장",
                        fontSize = 10.5.sp,
                        lineHeight = 15.5.sp,
                        color = tokens.textSecondary
                    )
                }
            }

            is FactCheckUiState.Running -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themedSurfaceCard()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = tokens.accentSecondary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "공신력 출처(Tier 1 → Tier 2) 대조 및 가드레일 검사 중...",
                        fontSize = 11.sp,
                        color = tokens.textSecondary
                    )
                }
            }

            is FactCheckUiState.Error -> {
                Text(
                    text = uiState.message,
                    fontSize = 11.sp,
                    color = tokens.signalDown,
                    modifier = Modifier
                        .fillMaxWidth()
                        .themedSurfaceCard()
                        .padding(12.dp)
                )
            }

            is FactCheckUiState.Ready -> {
                val alert = uiState.execution.alert
                val artifacts = uiState.execution.savedArtifacts

                // KPI Summary Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    FactCheckKpiTile(
                        label = "VERIFIED",
                        count = "${alert.verifiedItems.size}건",
                        sub = "메인 알림",
                        accent = tokens.signalUp,
                        modifier = Modifier.weight(1f)
                    )
                    FactCheckKpiTile(
                        label = "DISCREPANCY",
                        count = "${alert.discrepancyItems.size}건",
                        sub = "참고/접기",
                        accent = tokens.accentSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    FactCheckKpiTile(
                        label = "EXCLUDED",
                        count = "${alert.excludedItems.size}건",
                        sub = "제외 로그",
                        accent = tokens.signalDown,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Result Section Tabs
                val tabs = listOf(
                    "메인 요약 (${alert.verifiedItems.size})",
                    "참고/차이 (${alert.discrepancyItems.size})",
                    "제외 로그 (${alert.excludedItems.size})",
                    "JSON · 정책"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (active) tokens.accent else tokens.surfaceElevated,
                            border = BorderStroke(
                                tokens.borderWidth,
                                if (active) tokens.accent else tokens.border
                            )
                        ) {
                            Text(
                                text = title,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (active) tokens.accentInk else tokens.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        // Main Alert (VERIFIED only) + Collapsible Discrepancy Section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themedSurfaceCard()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = alert.mainAlertTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (alert.shouldDispatchMainAlert) "발송 대상" else "발송 보류",
                                    style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = if (alert.shouldDispatchMainAlert) tokens.signalUp else tokens.textMuted
                                )
                            }

                            if (alert.verifiedItems.isEmpty()) {
                                Text(
                                    text = "공신력 출처(Tier 1/복수 Tier 2)로 확인된 사실 항목이 없어 메인 알림을 전송하지 않습니다.",
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary
                                )
                            } else {
                                alert.verifiedItems.forEachIndexed { idx, item ->
                                    VerifiedClaimRow(
                                        index = idx + 1,
                                        item = item,
                                        onOpenUrl = { url ->
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            // Collapsible Discrepancy Reference Area right below Main Alert
                            if (alert.discrepancyItems.isNotEmpty()) {
                                HorizontalDivider(color = tokens.border.copy(alpha = 0.55f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isDiscrepancyExpanded = !isDiscrepancyExpanded }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "참고/접기: 원문 대비 차이 존재 (${alert.discrepancyItems.size}건)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentSecondary
                                    )
                                    Icon(
                                        imageVector = if (isDiscrepancyExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = tokens.accentSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (isDiscrepancyExpanded) {
                                    alert.discrepancyItems.forEachIndexed { idx, item ->
                                        DiscrepancyClaimRow(
                                            index = idx + 1,
                                            item = item,
                                            onOpenUrl = { url ->
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themedSurfaceCard()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (alert.discrepancyItems.isEmpty()) {
                                Text(
                                    text = "원문 대비 차이(DISCREPANCY)가 감지된 항목이 없습니다.",
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary
                                )
                            } else {
                                alert.discrepancyItems.forEachIndexed { idx, item ->
                                    DiscrepancyClaimRow(
                                        index = idx + 1,
                                        item = item,
                                        onOpenUrl = { url ->
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themedSurfaceCard()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "메인 알림 제외 로그 (UNVERIFIED_OR_OPINION)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            if (artifacts?.excludedLogFile != null) {
                                Text(
                                    text = "저장 경로: ${artifacts.excludedLogFile.name} (최근 ${UnverifiedAuditLogger.DEFAULT_MAX_RETAINED_RUNS}건 자동 유지)",
                                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                                    color = tokens.textMuted
                                )
                            }
                            if (alert.excludedItems.isEmpty()) {
                                Text(
                                    text = "제외된 미확인/전망 항목이 없습니다.",
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary
                                )
                            } else {
                                alert.excludedItems.forEachIndexed { idx, item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(tokens.controlRadius))
                                            .background(tokens.surfaceRecessed)
                                            .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                                            .padding(9.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "EXCLUDED #${idx + 1} · ${item.result.claimType.uppercase()}",
                                            style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                            color = tokens.signalDown
                                        )
                                        Text(
                                            text = item.result.claimText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.textPrimary
                                        )
                                        Text(
                                            text = "제외 사유: ${item.result.discrepancyNote ?: "공식 근거 미확인"}",
                                            fontSize = 10.sp,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themedSurfaceCard()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (whitelist != null) {
                                Text(
                                    text = "sources.json 화이트리스트 정책 (Tier 2 최소 ${whitelist.tier2MinDistinctSources}개 교차확인)",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentSecondary
                                )
                                Text(
                                    text = "Tier 1: ${whitelist.tier1Domains().joinToString(", ")}",
                                    fontSize = 9.5.sp,
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = "Tier 2: ${whitelist.tier2Domains().joinToString(", ")}",
                                    fontSize = 9.5.sp,
                                    color = tokens.textSecondary
                                )
                                HorizontalDivider(color = tokens.border.copy(alpha = 0.5f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "출력 JSON (Section 5 스키마)",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(alert.reportJson))
                                            copyFeedback = "JSON 복사 완료"
                                        },
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = tokens.surfaceElevated,
                                        border = BorderStroke(tokens.borderWidth, tokens.border),
                                        modifier = Modifier.testTag("fact_check_copy_json_btn")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "복사",
                                                tint = tokens.accentSecondary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "복사",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.textPrimary
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/json"
                                                    putExtra(Intent.EXTRA_SUBJECT, alert.mainAlertTitle)
                                                    putExtra(Intent.EXTRA_TEXT, alert.reportJson)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(shareIntent, "팩트체크 JSON 공유")
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = tokens.surfaceElevated,
                                        border = BorderStroke(tokens.borderWidth, tokens.borderHighlight),
                                        modifier = Modifier.testTag("fact_check_share_json_btn")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = "공유",
                                                tint = tokens.accent,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "공유",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                            if (copyFeedback != null) {
                                Text(
                                    text = copyFeedback!!,
                                    fontSize = 9.5.sp,
                                    color = tokens.signalUp
                                )
                            }
                            Text(
                                text = alert.reportJson,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                lineHeight = 13.5.sp,
                                color = tokens.textSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(tokens.controlRadius))
                                    .background(tokens.surfaceRecessed)
                                    .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
                                    .padding(9.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FactCheckToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalAppTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            color = tokens.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.accentInk,
                checkedTrackColor = tokens.accent
            )
        )
    }
}

@Composable
private fun FactCheckKpiTile(
    label: String,
    count: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    Column(
        modifier = modifier
            .themedSurfaceCard()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = GlacialMicroMono.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
            color = accent
        )
        Text(
            text = count,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = tokens.textPrimary
        )
        Text(
            text = sub,
            fontSize = 9.sp,
            color = tokens.textMuted
        )
    }
}

@Composable
private fun VerifiedClaimRow(
    index: Int,
    item: EvaluatedClaim,
    onOpenUrl: (String) -> Unit
) {
    val tokens = LocalAppTokens.current
    val tierText = if (item.tierEnum == SourceTier.TIER_1) "TIER 1" else "TIER 2 교차"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.controlRadius + 2.dp))
            .background(tokens.surfaceRecessed)
            .border(tokens.borderWidth, tokens.borderHighlight, RoundedCornerShape(tokens.controlRadius + 2.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (item.evidenceOrigin == EvidenceOrigin.LIVE) tokens.signalUpTint else tokens.surfaceElevated,
                    border = BorderStroke(
                        tokens.borderWidth,
                        if (item.evidenceOrigin == EvidenceOrigin.LIVE) tokens.signalUp else tokens.border
                    )
                ) {
                    Text(
                        text = item.evidenceOrigin.badgeLabel,
                        style = GlacialMicroMono.copy(fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold),
                        color = if (item.evidenceOrigin == EvidenceOrigin.LIVE) tokens.signalUp else tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "0$index · $tierText · ${item.referenceSourceName ?: "공식"}",
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = tokens.signalUp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!item.referenceDate.isNullOrBlank()) {
                Text(
                    text = item.referenceDate,
                    style = GlacialMicroMono.copy(fontSize = 8.5.sp),
                    color = tokens.textMuted
                )
            }
        }
        Text(
            text = item.result.claimText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 16.sp,
            color = tokens.textPrimary
        )
        if (!item.marketDataBasisNote.isNullOrBlank()) {
            Text(
                text = "데이터 기준: ${item.marketDataBasisNote}",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.accentSecondary
            )
        }
        if (!item.result.evidenceExcerpt.isNullOrBlank()) {
            Text(
                text = "\"${item.result.evidenceExcerpt}\"",
                fontSize = 9.5.sp,
                lineHeight = 14.sp,
                color = tokens.textSecondary
            )
        }
        val url = item.result.evidenceUrl
        if (!url.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUrl(url) }
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "원문 열기",
                    tint = tokens.accentSecondary,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = url,
                    fontSize = 9.5.sp,
                    color = tokens.accentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DiscrepancyClaimRow(
    index: Int,
    item: EvaluatedClaim,
    onOpenUrl: (String) -> Unit
) {
    val tokens = LocalAppTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.controlRadius))
            .background(tokens.surfaceRecessed)
            .border(tokens.borderWidth, tokens.border, RoundedCornerShape(tokens.controlRadius))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = if (item.evidenceOrigin == EvidenceOrigin.LIVE) tokens.signalUpTint else tokens.surfaceElevated,
                border = BorderStroke(tokens.borderWidth, tokens.border)
            ) {
                Text(
                    text = item.evidenceOrigin.badgeLabel,
                    style = GlacialMicroMono.copy(fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold),
                    color = if (item.evidenceOrigin == EvidenceOrigin.LIVE) tokens.signalUp else tokens.textSecondary,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            Text(
                text = "DISCREPANCY #$index · ${item.referenceSourceName ?: item.result.evidenceTier}",
                style = GlacialMicroMono.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = tokens.accentSecondary
            )
        }
        Text(
            text = item.result.claimText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tokens.textPrimary
        )
        Text(
            text = "원문 대비 차이점: ${item.result.discrepancyNote ?: "수치·시점 차이 존재"}",
            fontSize = 10.sp,
            lineHeight = 14.5.sp,
            color = tokens.accentSecondary
        )
        val url = item.result.evidenceUrl
        if (!url.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUrl(url) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "원문 열기",
                    tint = tokens.textMuted,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = url,
                    fontSize = 9.sp,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
