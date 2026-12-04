package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AgentGenerationState
import com.example.engine.AttachedModulePipeline
import com.example.engine.ConditionClause
import com.example.engine.EvalMetric
import com.example.engine.EvalOperator
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.OperandType
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCoral
import com.example.ui.theme.ClayLavender
import com.example.ui.theme.ClayMint
import com.example.ui.theme.ClayOuterShadow
import com.example.ui.theme.ClaySky
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.getNotoSansKrTypeface

/**
 * Drawing UX: 고정 입력 계약(BacktestEvaluationInput) -> 연결된 모듈 파이프라인 -> Boolean 평가 흐름도
 */
@Composable
fun ModularPipelineDiagramCanvas(
    attachedModules: List<ModularConditionSpec>,
    combinator: LogicalCombinator,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTypeface = getNotoSansKrTypeface(context)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = ClaySurfaceRecessed.copy(alpha = 0.72f),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )

        val padX = 12.dp.toPx()
        val cy = h / 2f

        val inputCenter = Offset(padX + 46.dp.toPx(), cy)
        val moduleCenter = Offset(w * 0.50f, cy)
        val outputCenter = Offset(w - padX - 42.dp.toPx(), cy)

        // Dashed data-flow connectors
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        drawLine(
            color = NeonCyan.copy(alpha = 0.8f),
            start = inputCenter,
            end = moduleCenter,
            strokeWidth = 2.4.dp.toPx(),
            pathEffect = dash
        )
        drawLine(
            color = NeonGreen.copy(alpha = 0.85f),
            start = moduleCenter,
            end = outputCenter,
            strokeWidth = 2.4.dp.toPx(),
            pathEffect = dash
        )

        val titlePaint = android.graphics.Paint().apply {
            color = TextPrimary.toArgb()
            textSize = 9.5.sp.toPx()
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            typeface = customTypeface
        }
        val subPaint = android.graphics.Paint().apply {
            color = TextMuted.toArgb()
            textSize = 8.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            typeface = customTypeface
        }

        fun drawNode(center: Offset, boxW: Float, boxH: Float, accent: Color, title: String, sub: String) {
            val tl = Offset(center.x - boxW / 2f, center.y - boxH / 2f)
            drawRoundRect(
                color = ClayOuterShadow.copy(alpha = 0.28f),
                topLeft = Offset(tl.x + 2.dp.toPx(), tl.y + 3.dp.toPx()),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
            drawRoundRect(
                color = ClaySurfaceBright,
                topLeft = tl,
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.8f),
                topLeft = tl,
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawContext.canvas.nativeCanvas.drawText(title, center.x, center.y - 2.dp.toPx(), titlePaint)
            drawContext.canvas.nativeCanvas.drawText(sub, center.x, center.y + 10.dp.toPx(), subPaint)
        }

        drawNode(
            center = inputCenter,
            boxW = 92.dp.toPx(),
            boxH = 44.dp.toPx(),
            accent = NeonCyan,
            title = "고정 입력 규격",
            sub = "EvalInput (OHLCV/RSI)"
        )

        val modLabel = if (attachedModules.size <= 1) {
            attachedModules.firstOrNull()?.name?.take(10) ?: "모듈 선택"
        } else {
            "${attachedModules.size}개 모듈 (${combinator.name})"
        }
        drawNode(
            center = moduleCenter,
            boxW = 104.dp.toPx(),
            boxH = 48.dp.toPx(),
            accent = BrandSecondary,
            title = modLabel,
            sub = "AST 규칙 평가기"
        )

        drawNode(
            center = outputCenter,
            boxW = 82.dp.toPx(),
            boxH = 44.dp.toPx(),
            accent = NeonGreen,
            title = "진입/청산",
            sub = "Boolean 출력"
        )
    }
}

@Composable
fun ModularStrategyBuilderCard(
    availableModules: List<ModularConditionSpec>,
    attachedModules: List<ModularConditionSpec>,
    pipeline: AttachedModulePipeline,
    pipelineCombinator: LogicalCombinator,
    agentState: AgentGenerationState,
    onToggleModuleAttached: (String) -> Unit,
    onSelectExclusiveModule: (ModularConditionSpec) -> Unit,
    onSetPipelineCombinator: (LogicalCombinator) -> Unit,
    onSaveCustomModule: (ModularConditionSpec) -> Unit,
    onDeleteCustomModule: (String) -> Unit,
    onGenerateWithAgent: (String) -> Unit,
    onClearAgentState: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCodePreview by remember { mutableStateOf(false) }
    var showManualComposer by remember { mutableStateOf(false) }
    var showAiAgentPanel by remember { mutableStateOf(true) }

    ClayCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        baseColor = ClaySurface,
        elevation = 8.dp,
        accentBorder = BrandSecondary.copy(alpha = 0.25f)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                ClayIconSphere(color = BrandSecondary, size = 36.dp) {
                    Icon(
                        imageVector = Icons.Filled.Extension,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "모듈형 백테스트 & AI 조건 생성기",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "고정 입력(BacktestEvaluationInput) 기반 조건 모듈 결합",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }

            ClayChip(
                selected = showCodePreview,
                onClick = { showCodePreview = !showCodePreview },
                selectedColor = BrandPrimary,
                unselectedColor = ClaySurfaceBright,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("toggle_fixed_code_preview")
            ) {
                Icon(
                    imageVector = Icons.Filled.Code,
                    contentDescription = "고정 계약 코드 보기",
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "코드규격",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Drawing UX Pipeline Flow Diagram
        ModularPipelineDiagramCanvas(
            attachedModules = attachedModules,
            combinator = pipelineCombinator,
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Active Attached Modules Summary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySurfaceRecessed.copy(alpha = 0.72f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "백테스트에 부착된 모듈 (${attachedModules.size}개)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                if (attachedModules.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(LogicalCombinator.AND to "AND", LogicalCombinator.OR to "OR").forEach { (comb, label) ->
                            val selected = pipelineCombinator == comb
                            ClayChip(
                                selected = selected,
                                onClick = { onSetPipelineCombinator(comb) },
                                selectedColor = BrandPrimary,
                                unselectedColor = ClaySurfaceBright,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            attachedModules.forEachIndexed { idx, mod ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .claySurface(cornerRadius = 14.dp, baseColor = ClaySurfaceBright, elevation = 3.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(mod.iconEmoji, fontSize = 14.sp)
                            Text(
                                text = mod.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clayPill(
                                        color = when (mod.sourceTag) {
                                            ModuleSourceTag.AI_AGENT -> ClayLavender
                                            ModuleSourceTag.USER_CUSTOM -> ClayMint
                                            ModuleSourceTag.BUILTIN -> ClaySky
                                        },
                                        cornerRadius = 8.dp,
                                        elevation = 1.dp
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = mod.sourceTag.label,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "진입: ${mod.entrySummary()}",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (mod.exitClauses.isNotEmpty()) {
                            Text(
                                text = "청산: ${mod.exitSummary()}",
                                fontSize = 10.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (attachedModules.size > 1) {
                        IconButton(
                            onClick = { onToggleModuleAttached(mod.id) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "모듈 분리",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Fixed Contract Kotlin Code Preview (Expandable)
        AnimatedVisibility(
            visible = showCodePreview,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .clayRecessed(cornerRadius = 16.dp, baseColor = Color(0xFF1F2437))
                    .padding(12.dp)
            ) {
                Text(
                    text = "고정 출력 규격 (BacktestEvaluationInput -> Boolean)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = pipeline.toFixedContractKotlinCode(),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp,
                    color = Color(0xFFE8EEFF)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Module Library Strip (Snap / Toggle / Delete)
        Text(
            text = "조건 모듈 라이브러리 (탭하여 추가·결합)",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableModules.forEach { mod ->
                val isAttached = attachedModules.any { it.id == mod.id }
                ClayChip(
                    selected = isAttached,
                    onClick = { onToggleModuleAttached(mod.id) },
                    selectedColor = BrandSecondary,
                    unselectedColor = ClaySurfaceBright,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    modifier = Modifier.testTag("module_chip_${mod.id}")
                ) {
                    Text(mod.iconEmoji, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = mod.name,
                        fontSize = 11.sp,
                        fontWeight = if (isAttached) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isAttached) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "부착됨",
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (mod.sourceTag != ModuleSourceTag.BUILTIN) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "모듈 삭제",
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { onDeleteCustomModule(mod.id) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action Tabs: AI Agent Generator vs Manual Clause Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ClayChip(
                selected = showAiAgentPanel,
                onClick = {
                    showAiAgentPanel = !showAiAgentPanel
                    if (showAiAgentPanel) showManualComposer = false
                },
                selectedColor = NeonPurple,
                unselectedColor = ClayLavender,
                selectedContentColor = Color.White,
                unselectedContentColor = BrandSecondary,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("toggle_ai_agent_panel"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI 에이전트 생성", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            ClayChip(
                selected = showManualComposer,
                onClick = {
                    showManualComposer = !showManualComposer
                    if (showManualComposer) showAiAgentPanel = false
                },
                selectedColor = BrandPrimary,
                unselectedColor = ClaySky,
                selectedContentColor = Color.White,
                unselectedContentColor = BrandPrimary,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("toggle_manual_module_builder"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("직접 조건 조립", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Panel A: AI Agent Natural Language Module Generator
        AnimatedVisibility(
            visible = showAiAgentPanel,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            AiAgentConditionGeneratorPanel(
                agentState = agentState,
                onGenerate = onGenerateWithAgent,
                onDismissStatus = onClearAgentState,
                onFocusCreatedModule = onSelectExclusiveModule
            )
        }

        // Panel B: Manual Fixed-Contract Condition Clause Composer
        AnimatedVisibility(
            visible = showManualComposer,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            ManualModuleComposerPanel(
                onSaveModule = { spec ->
                    onSaveCustomModule(spec)
                    showManualComposer = false
                }
            )
        }
    }
}

@Composable
private fun AiAgentConditionGeneratorPanel(
    agentState: AgentGenerationState,
    onGenerate: (String) -> Unit,
    onDismissStatus: () -> Unit,
    onFocusCreatedModule: (ModularConditionSpec) -> Unit
) {
    var promptText by remember {
        mutableStateOf("RSI(14)가 30 이하 과매도이고 종가가 20일 이동평균선 위에 있을 때 매수, RSI 70 이상이면 청산")
    }

    val examples = listOf(
        "RSI 30 이하 + 20일선 상단 지지 매수, RSI 70 청산",
        "5일선이 20일선 골든크로스하고 거래량 2배 이상 돌파 시 진입",
        "볼린저 밴드 하단 터치 및 등락률 -2% 이상 하락 시 반등 매수"
    )

    Column(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clayRecessed(cornerRadius = 18.dp, baseColor = ClayLavender.copy(alpha = 0.45f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = BrandSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "원하는 매매 조건을 설명하면 고정 출력 양식 모듈을 생성합니다",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        // Prompt Input Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 14.dp, baseColor = ClaySurfaceBright, elevation = 3.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (promptText.isEmpty()) {
                Text(
                    text = "예: RSI 30 이하이고 거래량이 20일 평균 1.5배 이상일 때 매수...",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
            BasicTextField(
                value = promptText,
                onValueChange = { promptText = it },
                textStyle = TextStyle(
                    fontSize = 13.sp,
                    color = TextPrimary,
                    lineHeight = 18.sp
                ),
                cursorBrush = SolidColor(BrandSecondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_condition_prompt_input")
            )
        }

        // Quick Example Prompt Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            examples.forEach { sample ->
                Box(
                    modifier = Modifier
                        .claySurface(cornerRadius = 10.dp, baseColor = ClaySurfaceBright, elevation = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { promptText = sample }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = sample,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val isGenerating = agentState is AgentGenerationState.Generating

        ClayPillButton(
            onClick = {
                if (!isGenerating && promptText.isNotBlank()) {
                    onGenerate(promptText)
                }
            },
            containerColor = if (isGenerating) BrandSecondary.copy(alpha = 0.7f) else BrandSecondary,
            contentColor = Color.White,
            cornerRadius = 16.dp,
            elevation = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("generate_ai_module_button")
        ) {
            if (isGenerating) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val genState = agentState as AgentGenerationState.Generating
                Text(
                    text = "${genState.stageLabel}${if (genState.streamedChars > 0) " (${genState.streamedChars}자)" else ""}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Hub,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AI 에이전트로 모듈 생성 & 백테스트 연결",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Agent Result / Error Feedback
        when (agentState) {
            is AgentGenerationState.Success -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .claySurface(cornerRadius = 14.dp, baseColor = ClayMint, elevation = 3.dp)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${agentState.module.iconEmoji} '${agentState.module.name}' 모듈 생성 완료",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "규격 매핑: ${agentState.module.entrySummary()}",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            onFocusCreatedModule(agentState.module)
                            onDismissStatus()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "확인", tint = NeonGreen)
                    }
                }
            }

            is AgentGenerationState.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .claySurface(cornerRadius = 14.dp, baseColor = ClayCoral, elevation = 3.dp)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = agentState.message,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonRed,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissStatus, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "닫기", tint = NeonRed, modifier = Modifier.size(16.dp))
                    }
                }
            }

            else -> {}
        }
    }
}

@Composable
private fun ManualModuleComposerPanel(
    onSaveModule: (ModularConditionSpec) -> Unit
) {
    var moduleName by remember { mutableStateOf("내 RSI 30 커스텀 모듈") }
    var leftMetric by remember { mutableStateOf(EvalMetric.RSI14) }
    var operator by remember { mutableStateOf(EvalOperator.LTE) }
    var useMetricRight by remember { mutableStateOf(false) }
    var rightValueText by remember { mutableStateOf("30.0") }
    var rightMetric by remember { mutableStateOf(EvalMetric.MA20) }

    val selectableMetrics = listOf(
        EvalMetric.RSI14,
        EvalMetric.CLOSE,
        EvalMetric.MA5,
        EvalMetric.MA20,
        EvalMetric.MA60,
        EvalMetric.BOLLINGER_LOWER,
        EvalMetric.BOLLINGER_UPPER,
        EvalMetric.VOLUME_RATIO,
        EvalMetric.MACD,
        EvalMetric.MACD_SIGNAL,
        EvalMetric.CHANGE_RATE_PCT
    )

    Column(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clayRecessed(cornerRadius = 18.dp, baseColor = ClaySky.copy(alpha = 0.45f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "고정 입력 규격(BacktestEvaluationInput) 기반 직접 조립",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        // Module Name Input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 12.dp, baseColor = ClaySurfaceBright, elevation = 2.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = moduleName,
                onValueChange = { moduleName = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
                cursorBrush = SolidColor(BrandPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Left Metric Selector
        Text("좌변 지표 (EvalMetric)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            selectableMetrics.forEach { metric ->
                ClayChip(
                    selected = leftMetric == metric,
                    onClick = {
                        leftMetric = metric
                        rightValueText = metric.defaultThreshold.toString()
                    },
                    selectedColor = BrandPrimary,
                    unselectedColor = ClaySurfaceBright,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(metric.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Operator Selector
        Text("비교 연산자", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EvalOperator.entries.forEach { op ->
                ClayChip(
                    selected = operator == op,
                    onClick = { operator = op },
                    selectedColor = BrandSecondary,
                    unselectedColor = ClaySurfaceBright,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(op.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Right Operand Type Toggle (Constant vs Metric)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayChip(
                selected = !useMetricRight,
                onClick = { useMetricRight = false },
                selectedColor = BrandPrimary,
                unselectedColor = ClaySurfaceBright,
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("고정 수치 비교", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            ClayChip(
                selected = useMetricRight,
                onClick = { useMetricRight = true },
                selectedColor = BrandPrimary,
                unselectedColor = ClaySurfaceBright,
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("다른 지표와 비교", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (!useMetricRight) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .claySurface(cornerRadius = 12.dp, baseColor = ClaySurfaceBright, elevation = 2.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                BasicTextField(
                    value = rightValueText,
                    onValueChange = { rightValueText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
                    cursorBrush = SolidColor(BrandPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectableMetrics.forEach { metric ->
                    ClayChip(
                        selected = rightMetric == metric,
                        onClick = { rightMetric = metric },
                        selectedColor = NeonCyan,
                        unselectedColor = ClaySurfaceBright,
                        selectedContentColor = TextPrimary,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(metric.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        ClayPillButton(
            onClick = {
                val parsedNum = rightValueText.toDoubleOrNull() ?: leftMetric.defaultThreshold
                val clause = if (useMetricRight) {
                    ConditionClause(
                        leftMetric = leftMetric,
                        operator = operator,
                        rightType = OperandType.METRIC,
                        rightMetric = rightMetric
                    )
                } else {
                    ConditionClause(
                        leftMetric = leftMetric,
                        operator = operator,
                        rightType = OperandType.CONSTANT,
                        rightValue = parsedNum
                    )
                }
                val cleanName = moduleName.trim().ifBlank { clause.toHumanReadable() }
                onSaveModule(
                    ModularConditionSpec(
                        id = "custom_${System.currentTimeMillis()}",
                        name = cleanName,
                        description = "사용자 조립 고정 계약 모듈: ${clause.toHumanReadable()}",
                        sourceTag = ModuleSourceTag.USER_CUSTOM,
                        iconEmoji = "🧩",
                        entryCombinator = LogicalCombinator.AND,
                        entryClauses = listOf(clause),
                        exitCombinator = LogicalCombinator.OR,
                        exitClauses = emptyList()
                    )
                )
            },
            containerColor = BrandPrimary,
            contentColor = Color.White,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("save_custom_module_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("모듈 생성 후 백테스트에 붙이기", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}
