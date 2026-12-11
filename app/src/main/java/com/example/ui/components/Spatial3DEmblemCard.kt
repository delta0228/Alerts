package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalExpressivePalette
import com.example.ui.theme.SpatialMaterialMode
import com.example.ui.theme.TabularRateBadge
import com.example.ui.theme.TelemetryMonoMicro
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val depth: Float,
    val nx: Float,
    val ny: Float,
    val nz: Float,
    val radiusScale: Float,
    val isRing: Boolean
)

/**
 * Generates precomputed 3D spine points for a sculptural Torus Knot (p=2, q=3).
 */
private fun buildTorusKnotSpine(samples: Int = 148): List<Vec3> {
    val p = 2f
    val q = 3f
    return List(samples) { i ->
        val t = (i.toFloat() / samples) * (2f * PI.toFloat())
        val r = 0.92f + 0.36f * cos(q * t)
        val x = r * cos(p * t)
        val y = r * sin(p * t)
        val z = 0.44f * sin(q * t)
        Vec3(x, y, z)
    }
}

private fun buildOrbitRingSpine(samples: Int = 72): List<Vec3> {
    val rad = 1.64f
    return List(samples) { i ->
        val t = (i.toFloat() / samples) * (2f * PI.toFloat())
        Vec3(rad * cos(t), rad * sin(t), 0f)
    }
}

private fun rotatePoint(v: Vec3, rotX: Float, rotY: Float): Vec3 {
    val cosY = cos(rotY)
    val sinY = sin(rotY)
    val x1 = v.x * cosY + v.z * sinY
    val z1 = -v.x * sinY + v.z * cosY

    val cosX = cos(rotX)
    val sinX = sin(rotX)
    val y2 = v.y * cosX - z1 * sinX
    val z2 = v.y * sinX + z1 * cosX
    return Vec3(x1, y2, z2)
}

/**
 * Interactive Native 60fps 3D Spatial Emblem Viewport Card.
 * Benchmarked directly from the 2026 Expressive Mobile UX Three.js TorusKnot + Ring showcase:
 * - Drag-to-rotate 3D sculpture with real-time X/Y angle telemetry
 * - Switchable PBR-inspired materials: 유리(Glass) · 클레이(Clay) · 크롬(Chrome)
 * - Dual-colored point lights synced to the active OLED Luminous Palette
 * - Spring-physics '광원 펄스 ✦' burst + live portfolio telemetry readout
 */
@Composable
fun Spatial3DEmblemCard(
    materialMode: SpatialMaterialMode,
    onSelectMaterial: (SpatialMaterialMode) -> Unit,
    headlineMetricLabel: String,
    headlineMetricValue: String,
    headlineMetricUnit: String,
    onAnglesUpdate: (Int, Int) -> Unit = { _, _ -> },
    onPulseAction: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pal = LocalExpressivePalette.current
    val scope = rememberCoroutineScope()

    val knotSpine = remember { buildTorusKnotSpine(260) }
    val ringSpine = remember { buildOrbitRingSpine(96) }

    var isDragging by remember { mutableStateOf(false) }
    var targetRotX by remember { mutableFloatStateOf(0.32f) }
    var targetRotY by remember { mutableFloatStateOf(0.55f) }
    var smoothRotX by remember { mutableFloatStateOf(0.32f) }
    var smoothRotY by remember { mutableFloatStateOf(0.55f) }
    var ringSpin by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val pulseScale = remember { Animatable(1f) }
    val shockwave = remember { Animatable(0f) }

    fun triggerPulse() {
        targetRotY += 1.55f
        onPulseAction()
        scope.launch {
            pulseScale.snapTo(1.24f)
            pulseScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        scope.launch {
            shockwave.snapTo(0.05f)
            shockwave.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
            shockwave.snapTo(0f)
        }
    }

    // Smooth 60fps animation loop
    LaunchedEffect(Unit) {
        var lastReportMs = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (!isDragging) {
                    targetRotY += 0.009f
                }
                smoothRotX += (targetRotX - smoothRotX) * 0.12f
                smoothRotY += (targetRotY - smoothRotY) * 0.12f
                ringSpin += 0.015f
                frameTick = nanos

                val nowMs = nanos / 1_000_000L
                if (nowMs - lastReportMs >= 90L) {
                    lastReportMs = nowMs
                    val degX = (((smoothRotX * 180f / PI.toFloat()).roundToInt() % 360) + 360) % 360
                    val degY = (((smoothRotY * 180f / PI.toFloat()).roundToInt() % 360) + 360) % 360
                    onAnglesUpdate(degX, degY)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .luminousGlassCard(cornerRadius = 28.dp, highlightBorder = true)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        targetRotY += dragAmount.x * 0.013f
                        targetRotX += dragAmount.y * 0.013f
                    }
                )
            }
            .testTag("spatial_3d_emblem_card")
    ) {
        // 3D Shaded TorusKnot + Orbiting Ring Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick to drive 60fps redraw
            val tickUnused = frameTick
            if (tickUnused == -1L) return@Canvas

            val cx = size.width * 0.50f
            val cy = size.height * 0.46f
            val fov = minOf(size.width, size.height) * 1.18f
            val cameraZ = 4.65f
            val curScale = pulseScale.value

            // Ambient Backlight Aura behind 3D Sculpture
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        pal.accentPrimary.copy(alpha = 0.20f),
                        pal.accentSecondary.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.52f * curScale
                ),
                radius = size.minDimension * 0.52f * curScale,
                center = Offset(cx, cy)
            )

            // Pulse shockwave halo ring
            if (shockwave.value > 0.01f) {
                val sw = shockwave.value
                drawCircle(
                    color = pal.accentPrimary.copy(alpha = (1f - sw) * 0.55f),
                    radius = size.minDimension * (0.20f + sw * 0.48f),
                    center = Offset(cx, cy),
                    style = Stroke(width = (3.5.dp.toPx() * (1f - sw)).coerceAtLeast(1f))
                )
            }

            val segments = ArrayList<ProjectedSegment>(knotSpine.size + ringSpine.size)

            // 1. Project Torus Knot segments
            val knotCount = knotSpine.size
            for (i in 0 until knotCount) {
                val aRaw = knotSpine[i]
                val bRaw = knotSpine[(i + 1) % knotCount]
                val a = rotatePoint(Vec3(aRaw.x * curScale, aRaw.y * curScale, aRaw.z * curScale), smoothRotX, smoothRotY)
                val b = rotatePoint(Vec3(bRaw.x * curScale, bRaw.y * curScale, bRaw.z * curScale), smoothRotX, smoothRotY)

                val p1 = fov / (cameraZ - a.z).coerceAtLeast(1.2f)
                val p2 = fov / (cameraZ - b.z).coerceAtLeast(1.2f)
                val mx = (a.x + b.x) * 0.5f
                val my = (a.y + b.y) * 0.5f
                val mz = (a.z + b.z) * 0.5f
                val len = sqrt(mx * mx + my * my + mz * mz).coerceAtLeast(0.001f)

                segments.add(
                    ProjectedSegment(
                        x1 = cx + a.x * p1,
                        y1 = cy - a.y * p1,
                        x2 = cx + b.x * p2,
                        y2 = cy - b.y * p2,
                        depth = mz,
                        nx = mx / len,
                        ny = my / len,
                        nz = mz / len,
                        radiusScale = (p1 + p2) * 0.5f / (fov / cameraZ),
                        isRing = false
                    )
                )
            }

            // 2. Project Orbiting Tilted Ring segments
            val ringCount = ringSpine.size
            val tilt = 1.04f // 60 deg
            val cosT = cos(tilt)
            val sinT = sin(tilt)
            val cosS = cos(ringSpin)
            val sinS = sin(ringSpin)
            for (i in 0 until ringCount) {
                fun transformRing(v: Vec3): Vec3 {
                    val sx = v.x * cosS - v.y * sinS
                    val sy = v.x * sinS + v.y * cosS
                    val ty = sy * cosT
                    val tz = sy * sinT
                    return rotatePoint(Vec3(sx * curScale, ty * curScale, tz * curScale), smoothRotX, smoothRotY)
                }
                val a = transformRing(ringSpine[i])
                val b = transformRing(ringSpine[(i + 1) % ringCount])
                val p1 = fov / (cameraZ - a.z).coerceAtLeast(1.2f)
                val p2 = fov / (cameraZ - b.z).coerceAtLeast(1.2f)
                val mx = (a.x + b.x) * 0.5f
                val my = (a.y + b.y) * 0.5f
                val mz = (a.z + b.z) * 0.5f
                val len = sqrt(mx * mx + my * my + mz * mz).coerceAtLeast(0.001f)
                segments.add(
                    ProjectedSegment(
                        x1 = cx + a.x * p1,
                        y1 = cy - a.y * p1,
                        x2 = cx + b.x * p2,
                        y2 = cy - b.y * p2,
                        depth = mz,
                        nx = mx / len,
                        ny = my / len,
                        nz = mz / len,
                        radiusScale = (p1 + p2) * 0.5f / (fov / cameraZ),
                        isRing = true
                    )
                )
            }

            // Painter's back-to-front Z sort
            segments.sortBy { it.depth }

            val baseTubeWidth = size.minDimension * 0.125f
            val baseRingWidth = size.minDimension * 0.024f

            // Light directions (primary from upper-left, secondary from lower-right, key from front-top)
            for (seg in segments) {
                val p1Dot = ((-0.65f * seg.nx + 0.58f * seg.ny + 0.48f * seg.nz) * 0.5f + 0.5f).coerceIn(0f, 1f)
                val p2Dot = ((0.65f * seg.nx - 0.55f * seg.ny + 0.52f * seg.nz) * 0.5f + 0.5f).coerceIn(0f, 1f)
                val keyDot = ((0.35f * seg.nx + 0.62f * seg.ny + 0.70f * seg.nz)).coerceIn(0f, 1f)
                val fresnel = (1f - abs(seg.nz)).coerceIn(0f, 1f).pow(1.8f)
                val spec = keyDot.pow(5.5f)
                val depthShade = ((seg.depth + 1.9f) / 3.8f).coerceIn(0.25f, 1f)

                val strokeW = (if (seg.isRing) baseRingWidth else baseTubeWidth) * seg.radiusScale.coerceIn(0.65f, 1.45f)

                when (materialMode) {
                    SpatialMaterialMode.GLASS -> {
                        val rimCol = lerp(pal.accentSecondary, pal.accentPrimary, p1Dot)
                        val bodyCol = lerp(Color(0xFF101626), rimCol, 0.35f + fresnel * 0.55f)
                        val litCol = lerp(bodyCol, Color.White, spec * 0.72f)
                        drawLine(
                            color = litCol.copy(alpha = (0.48f + depthShade * 0.42f).coerceIn(0.32f, 0.94f)),
                            start = Offset(seg.x1, seg.y1),
                            end = Offset(seg.x2, seg.y2),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        // Iridescent clearcoat core highlight
                        if (!seg.isRing) {
                            val sheenCol = lerp(pal.accentPrimary, Color.White, 0.45f + spec * 0.5f)
                            drawLine(
                                color = sheenCol.copy(alpha = (0.14f + spec * 0.65f + fresnel * 0.25f).coerceIn(0f, 0.85f)),
                                start = Offset(seg.x1 - strokeW * 0.14f, seg.y1 - strokeW * 0.14f),
                                end = Offset(seg.x2 - strokeW * 0.14f, seg.y2 - strokeW * 0.14f),
                                strokeWidth = strokeW * 0.34f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    SpatialMaterialMode.CLAY -> {
                        val darkBase = lerp(pal.bgVoid, pal.accentPrimary, 0.22f)
                        val midClay = lerp(darkBase, pal.accentPrimary, 0.28f + p1Dot * 0.62f)
                        val warmClay = lerp(midClay, pal.accentSecondary, p2Dot * 0.22f)
                        val finalClay = lerp(warmClay, Color.White, keyDot.pow(3f) * 0.22f)
                        drawLine(
                            color = finalClay.copy(alpha = (0.82f + depthShade * 0.18f).coerceIn(0.8f, 1f)),
                            start = Offset(seg.x1, seg.y1),
                            end = Offset(seg.x2, seg.y2),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        if (!seg.isRing) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.10f * keyDot),
                                start = Offset(seg.x1 - strokeW * 0.12f, seg.y1 - strokeW * 0.12f),
                                end = Offset(seg.x2 - strokeW * 0.12f, seg.y2 - strokeW * 0.12f),
                                strokeWidth = strokeW * 0.42f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    SpatialMaterialMode.CHROME -> {
                        // High-contrast metallic horizon reflection band
                        val horizon = abs(sin((seg.ny * 3.1f + seg.nx * 1.4f))).coerceIn(0f, 1f)
                        val steelDark = Color(0xFF1A1F2C)
                        val steelMid = lerp(Color(0xFF7D89A3), pal.accentSecondary, 0.22f * p2Dot)
                        val steelLight = lerp(Color(0xFFF6F8FC), pal.accentPrimary, 0.18f * p1Dot)
                        val chromeBase = if (horizon < 0.45f) {
                            lerp(steelDark, steelMid, horizon / 0.45f)
                        } else {
                            lerp(steelMid, steelLight, (horizon - 0.45f) / 0.55f)
                        }
                        val finalChrome = lerp(chromeBase, Color.White, spec * 0.90f)
                        drawLine(
                            color = finalChrome.copy(alpha = (0.88f + depthShade * 0.12f).coerceIn(0.85f, 1f)),
                            start = Offset(seg.x1, seg.y1),
                            end = Offset(seg.x2, seg.y2),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        if (!seg.isRing && spec > 0.15f) {
                            drawLine(
                                color = Color.White.copy(alpha = (spec * 0.95f).coerceIn(0f, 0.95f)),
                                start = Offset(seg.x1 - strokeW * 0.16f, seg.y1 - strokeW * 0.16f),
                                end = Offset(seg.x2 - strokeW * 0.16f, seg.y2 - strokeW * 0.16f),
                                strokeWidth = strokeW * 0.24f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

        // Top Floating Spatial HUD Overlay + Inline Material Switcher
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.50f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MAT:",
                        style = TelemetryMonoMicro.copy(fontSize = 8.5.sp),
                        color = pal.textSub
                    )
                    Text(
                        text = materialMode.hudLabel,
                        style = TelemetryMonoMicro.copy(fontSize = 8.5.sp),
                        color = pal.accentPrimary
                    )
                }
            }

            // Inline Compact Material Switcher (유리 / 클레이 / 크롬)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SpatialMaterialMode.entries.forEach { mode ->
                    val active = mode == materialMode
                    val label = when (mode) {
                        SpatialMaterialMode.GLASS -> "유리"
                        SpatialMaterialMode.CLAY -> "클레이"
                        SpatialMaterialMode.CHROME -> "크롬"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable {
                                onSelectMaterial(mode)
                                triggerPulse()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("mat_btn_${mode.name}")
                    ) {
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (active) Color.White else pal.textSub
                        )
                    }
                }
            }
        }

        // Bottom Specular Readout + Spring Pulse Trigger
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = headlineMetricLabel,
                    style = TelemetryMonoMicro.copy(fontSize = 9.sp),
                    color = pal.textSub
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = headlineMetricValue,
                        style = TabularRateBadge.copy(fontSize = 24.sp, fontWeight = FontWeight.Black),
                        color = pal.textMain
                    )
                    Text(
                        text = headlineMetricUnit,
                        style = TelemetryMonoMicro.copy(fontSize = 11.sp),
                        color = pal.accentPrimary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }

            Surface(
                onClick = { triggerPulse() },
                shape = RoundedCornerShape(14.dp),
                color = pal.accentPrimary,
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("pulse_3d_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "광원 펄스 ✦",
                        style = TelemetryMonoMicro.copy(fontSize = 10.5.sp, letterSpacing = 0.3.sp),
                        color = pal.accentPrimaryInk
                    )
                }
            }
        }
    }
}
