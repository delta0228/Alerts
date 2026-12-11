package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.KineticDisplaySans
import com.example.ui.theme.KineticDisplaySerifItalic
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.TelemetryMonoMicro
import com.example.ui.theme.TelemetryMonoValue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 2026 Expressive OLED Luminous Mesh Aura Background.
 * Deep void canvas with 3 organically floating luminous radial orbs.
 */
@Composable
fun LuminousMeshBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pal = LocalExpressivePalette.current
    val infinite = rememberInfiniteTransition(label = "MeshAuraFloat")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AuraPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pal.bgVoid)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Orb 1: Top-Left Primary Aura
            val c1 = Offset(
                x = w * 0.14f + sin(phase) * w * 0.06f,
                y = h * 0.08f + cos(phase * 0.9f) * h * 0.03f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pal.aura1.copy(alpha = 0.28f), pal.aura1.copy(alpha = 0.08f), Color.Transparent),
                    center = c1,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = c1
            )

            // Orb 2: Mid-Right Secondary Aura
            val c2 = Offset(
                x = w * 0.92f + cos(phase + 2.1f) * w * 0.07f,
                y = h * 0.42f + sin(phase + 1.4f) * h * 0.05f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pal.aura2.copy(alpha = 0.30f), pal.aura2.copy(alpha = 0.08f), Color.Transparent),
                    center = c2,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = c2
            )

            // Orb 3: Bottom-Left Tertiary Aura
            val c3 = Offset(
                x = w * 0.22f + sin(phase + 4.1f) * w * 0.08f,
                y = h * 0.88f + cos(phase + 3.2f) * h * 0.04f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pal.aura3.copy(alpha = 0.22f), pal.aura3.copy(alpha = 0.05f), Color.Transparent),
                    center = c3,
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = c3
            )

            // Kinetic Orbital Light Arcs + 24 Floating Luminous Motes synced to active palette
            val deg = (phase / (2.0 * PI).toFloat()) * 360f
            val orbitCenter = Offset(w * 0.5f, h * 0.28f)
            rotate(degrees = deg * 0.5f, pivot = orbitCenter) {
                drawArc(
                    color = pal.accentPrimary.copy(alpha = 0.14f),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(orbitCenter.x - w * 0.42f, orbitCenter.y - w * 0.42f),
                    size = androidx.compose.ui.geometry.Size(w * 0.84f, w * 0.84f),
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }
            rotate(degrees = -deg * 0.35f, pivot = orbitCenter) {
                drawArc(
                    color = pal.accentSecondary.copy(alpha = 0.16f),
                    startAngle = 180f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(orbitCenter.x - w * 0.32f, orbitCenter.y - w * 0.32f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, w * 0.64f),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
            for (i in 0 until 24) {
                val sx = ((i * 43 + 17) % 100) / 100f
                val sy = ((i * 71 + 11) % 100) / 100f
                val px = ((sx * w + sin(phase + i * 0.7f) * 18f) % w + w) % w
                val py = ((sy * h - (phase / (2.0 * PI).toFloat()) * h * (0.25f + (i % 3) * 0.15f)) % h + h) % h
                val twinkle = 0.45f + 0.55f * sin(phase * 2f + i)
                val col = if (i % 2 == 0) pal.accentPrimary else pal.accentSecondary
                drawCircle(
                    color = col.copy(alpha = 0.24f * twinkle),
                    radius = (0.9f + (i % 3) * 0.45f).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        content()
    }
}

/**
 * Translucent Luminous Glass Card modifier with subtle top specular rim highlight.
 */
fun Modifier.luminousGlassCard(
    cornerRadius: Dp = 24.dp,
    highlightBorder: Boolean = false
): Modifier = composed {
    val pal = LocalExpressivePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    pal.surfaceGlass.copy(alpha = 0.80f),
                    pal.surfaceGlass.copy(alpha = 0.66f)
                )
            ),
            shape = shape
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (highlightBorder) {
                    listOf(
                        pal.accentPrimary.copy(alpha = 0.65f),
                        pal.accentSecondary.copy(alpha = 0.45f),
                        pal.borderLuminous
                    )
                } else {
                    listOf(
                        pal.borderLuminous,
                        Color.White.copy(alpha = 0.09f),
                        pal.accentSecondary.copy(alpha = 0.22f)
                    )
                }
            ),
            shape = shape
        )
}

/**
 * Animated diagonal specular shimmer sweep (matches .sheen-overlay::after from benchmark).
 */
fun Modifier.specularSheenOverlay(durationMillis: Int = 4600): Modifier = composed {
    val infinite = rememberInfiniteTransition(label = "SheenSweep")
    val progress by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SheenProgress"
    )
    drawWithContent {
        drawContent()
        val bandW = size.width * 0.42f
        val startX = progress * size.width
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + bandW, size.height * 0.65f)
            )
        )
    }
}

/**
 * 3-Palette Luminous Swatch Switcher (Acid Lime/Cobalt · Neon Coral/Violet · Cyber Cyan/Magenta).
 */
@Composable
fun ExpressivePaletteSwitcher(
    selectedPalette: ExpressivePaletteId,
    onSelectPalette: (ExpressivePaletteId) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.46f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "PALETTE",
            style = TelemetryMonoMicro.copy(fontSize = 8.5.sp),
            color = pal.textSub
        )
        ExpressivePaletteId.entries.forEach { entry ->
            val isSelected = entry == selectedPalette
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.15f else 0.92f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "SwatchScale"
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = if (isSelected) 1f else 0.68f
                    }
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 2.dp else 0.8.dp,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable { onSelectPalette(entry) }
                    .testTag("palette_btn_${entry.name}")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(color = entry.primarySwatch)
                    val half = Path().apply {
                        moveTo(size.width, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(half, color = entry.secondarySwatch)
                }
            }
        }
    }
}

/**
 * Extreme Scale Contrast + Scroll-Reactive Kinetic Hero Title (44pt Serif Italic Mix x 10pt Mono).
 */
@Composable
fun KineticHeroHeader(
    badgeText: String,
    topLine: String,
    italicAccentLine: String,
    rightTopLabel: String,
    rightBottomValue: String,
    scrollOffsetPx: Int = 0,
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    val scale = (1f - scrollOffsetPx * 0.00045f).coerceIn(0.88f, 1f)
    val shiftX = (scrollOffsetPx * 0.015f).coerceIn(0f, 12f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = shiftX
                }
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(0.8.dp, pal.borderLuminous)
            ) {
                Text(
                    text = "● $badgeText",
                    style = TelemetryMonoMicro.copy(fontSize = 9.sp),
                    color = pal.accentPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = topLine,
                style = KineticDisplaySans,
                color = pal.textMain
            )
            Text(
                text = italicAccentLine,
                style = KineticDisplaySerifItalic,
                color = pal.accentPrimary
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Text(
                text = rightTopLabel,
                style = TelemetryMonoMicro.copy(fontSize = 9.sp),
                color = pal.textSub
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = rightBottomValue,
                style = TelemetryMonoValue.copy(fontSize = 11.sp),
                color = pal.accentPrimary
            )
        }
    }
}

/**
 * Interactive 3D-Tilt Holographic Strategy / Portfolio Pass Card (Benchmarked from Screen 3).
 * Dragging tilts the card in 3D perspective with shimmering specular sweep.
 */
@Composable
fun HolographicTiltPassCard(
    badgeTag: String,
    serialText: String,
    titleSerif: String,
    subtitleMono: String,
    leftFoot: String,
    rightFoot: String,
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }

    val rotX by animateFloatAsState(
        targetValue = targetTiltX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "PassRotX"
    )
    val rotY by animateFloatAsState(
        targetValue = targetTiltY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "PassRotY"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(178.dp)
            .graphicsLayer {
                rotationX = rotX
                rotationY = rotY
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(26.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        pal.accentSecondary.copy(alpha = 0.88f),
                        Color(0xFF11131C),
                        pal.accentPrimary.copy(alpha = 0.78f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(26.dp))
            .specularSheenOverlay(durationMillis = 4200)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDragCancel = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        targetTiltY = (targetTiltY + dragAmount.x * 0.14f).coerceIn(-16f, 16f)
                        targetTiltX = (targetTiltX - dragAmount.y * 0.14f).coerceIn(-14f, 14f)
                    }
                )
            }
            .padding(18.dp)
            .testTag("holographic_pass_card")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = "✦ $badgeTag",
                        style = TelemetryMonoMicro.copy(fontSize = 9.5.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = serialText,
                    style = TelemetryMonoValue.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.90f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "◈", fontSize = 22.sp, color = Color.White)
                }
                Column {
                    Text(
                        text = titleSerif,
                        style = KineticDisplaySerifItalic.copy(fontSize = 25.sp, lineHeight = 27.sp),
                        color = Color.White
                    )
                    Text(
                        text = subtitleMono,
                        style = TelemetryMonoMicro.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = leftFoot,
                    style = TelemetryMonoMicro.copy(fontSize = 9.5.sp),
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = rightFoot,
                    style = TelemetryMonoMicro.copy(fontSize = 9.5.sp),
                    color = Color.White
                )
            }
        }
    }
}
