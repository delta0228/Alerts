package com.example.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Expressive Kinetic Ease: decisive launch, long magnetic deceleration (Swiss kinetic sculpture feel)
val KineticWhipEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
val KineticExitEasing = CubicBezierEasing(0.45f, 0.0f, 0.78f, 0.25f)

/**
 * Ambitious Per-Page Staggered 3D Entrance Modifier.
 * Each section enters with orchestrated stagger delay, 3D perspective pitch-in (rotationX),
 * depth Z-scale lift, and directional glide — zero generic flat fade!
 */
fun Modifier.ambitiousEntrance(
    order: Int,
    triggerKey: Any = Unit,
    slideDistancePx: Float = 54f
): Modifier = composed {
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        if (order > 0) {
            delay((order * 58L).coerceAtMost(360L))
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 560,
                easing = KineticWhipEasing
            )
        )
    }
    val p = progress.value
    val inv = 1f - p
    graphicsLayer {
        alpha = (p * 1.25f).coerceIn(0f, 1f)
        translationY = slideDistancePx * inv
        scaleX = 0.945f + 0.055f * p
        scaleY = 0.945f + 0.055f * p
        rotationX = 7.5f * inv
        cameraDistance = 14f * density
    }
}

/**
 * Scroll-Coupled Ambitious Depth & Kinetic Parallax Modifier.
 * Reacts fluidly to vertical scroll with subtle 3D pitch, condensation, and parallax offset.
 */
fun Modifier.ambitiousScrollHeader(
    scrollState: ScrollState,
    maxShiftPx: Float = 26f
): Modifier = composed {
    val raw = (scrollState.value / 420f).coerceIn(0f, 1f)
    graphicsLayer {
        scaleX = 1f - raw * 0.055f
        scaleY = 1f - raw * 0.055f
        translationY = -raw * maxShiftPx
        rotationX = -raw * 4.5f
        alpha = (1f - raw * 0.28f).coerceIn(0.72f, 1f)
        cameraDistance = 16f * density
    }
}

/**
 * Kinetic Art Page-to-Page ContentTransform for AnimatedContent.
 * Combines directional asymmetric slide, depth Z-zoom recoil, and crisp opacity choreography.
 */
fun <S> AnimatedContentTransitionScope<S>.kineticArtPageTransform(
    direction: Int
): ContentTransform {
    val dir = if (direction >= 0) 1 else -1
    val enterSlide = slideInHorizontally(
        animationSpec = tween(durationMillis = 480, easing = KineticWhipEasing),
        initialOffsetX = { fullWidth -> (fullWidth * 0.30f * dir).toInt() }
    )
    val enterScale = scaleIn(
        animationSpec = tween(durationMillis = 480, easing = KineticWhipEasing),
        initialScale = 0.90f
    )
    val enterFade = fadeIn(
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
    )

    val exitSlide = slideOutHorizontally(
        animationSpec = tween(durationMillis = 360, easing = KineticExitEasing),
        targetOffsetX = { fullWidth -> (-fullWidth * 0.22f * dir).toInt() }
    )
    val exitScale = scaleOut(
        animationSpec = tween(durationMillis = 360, easing = KineticExitEasing),
        targetScale = 0.91f
    )
    val exitFade = fadeOut(
        animationSpec = tween(durationMillis = 240, easing = LinearEasing)
    )

    return (enterSlide + enterScale + enterFade) togetherWith (exitSlide + exitScale + exitFade)
}

/**
 * Kinetic Art Geometric Transition Overlay!
 * Plays a crisp, non-blocking 540ms kinetic sculpture sweep across the viewport whenever
 * the active screen changes:
 * - Sweeping diagonal parallax kinetic blades / architectural wireframe lines
 * - Rotating counter-balanced geometric △ / diamond kinetic sculpture
 * - Expanding concentric kinetic arc ripple synced to LocalAppTokens
 */
@Composable
fun KineticArtTransitionOverlay(
    transitionKey: Any,
    direction: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val progress = remember { Animatable(1f) }
    var hasInitialized by remember { mutableIntStateOf(0) }
    var activeDir by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(transitionKey) {
        if (hasInitialized == 0) {
            hasInitialized = 1
            return@LaunchedEffect
        }
        activeDir = if (direction >= 0) 1f else -1f
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = KineticWhipEasing)
        )
    }

    val p = progress.value
    if (p >= 0.995f || p <= 0.001f) return

    // Bell-shaped envelope so the kinetic art sculpture peaks cleanly mid-transition and dissolves to 0
    val envelope = sin(p * PI.toFloat()).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val dir = activeDir
        val sweepX = if (dir > 0f) w * (-0.25f + 1.50f * p) else w * (1.25f - 1.50f * p)
        val primary = tokens.accent
        val secondary = tokens.accentSecondary

        // 1. Translucent Kinetic Light Blade Ribbon sweeping diagonally across transition
        val bladeW = w * 0.34f
        val skew = w * 0.16f * dir
        val ribbon = Path().apply {
            moveTo(sweepX - bladeW * 0.5f + skew, 0f)
            lineTo(sweepX + bladeW * 0.5f + skew, 0f)
            lineTo(sweepX + bladeW * 0.5f - skew, h)
            lineTo(sweepX - bladeW * 0.5f - skew, h)
            close()
        }
        drawPath(
            path = ribbon,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    secondary.copy(alpha = 0.14f * envelope),
                    primary.copy(alpha = 0.11f * envelope),
                    Color.Transparent
                ),
                startX = sweepX - bladeW,
                endX = sweepX + bladeW
            )
        )

        // 2. Twin Razor-Sharp Kinetic Wireframe Parallel Vectors (Bauhaus / Nordic Kinetic Art)
        val strokeThin = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = primary.copy(alpha = 0.55f * envelope),
            start = Offset(sweepX + skew * 1.15f, 0f),
            end = Offset(sweepX - skew * 1.15f, h),
            strokeWidth = 1.1.dp.toPx()
        )
        drawLine(
            color = secondary.copy(alpha = 0.42f * envelope),
            start = Offset(sweepX + 26.dp.toPx() * dir + skew * 0.85f, h * 0.08f),
            end = Offset(sweepX - 26.dp.toPx() * dir - skew * 0.85f, h * 0.92f),
            strokeWidth = 0.9.dp.toPx()
        )

        // 3. Rotating Counter-Balanced Kinetic Geometric Sculpture (Concentric Arc + Rotating △)
        val centerPt = Offset(
            x = w * 0.5f + (p - 0.5f) * w * 0.32f * dir,
            y = h * 0.46f
        )
        val arcRad = w * (0.12f + 0.24f * p)
        drawArc(
            color = secondary.copy(alpha = 0.48f * envelope),
            startAngle = -60f + p * 190f * dir,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(centerPt.x - arcRad, centerPt.y - arcRad),
            size = Size(arcRad * 2f, arcRad * 2f),
            style = strokeThin
        )
        drawArc(
            color = primary.copy(alpha = 0.34f * envelope),
            startAngle = 120f - p * 150f * dir,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = Offset(centerPt.x - arcRad * 0.68f, centerPt.y - arcRad * 0.68f),
            size = Size(arcRad * 1.36f, arcRad * 1.36f),
            style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
        )

        rotate(degrees = p * 135f * dir, pivot = centerPt) {
            val triR = 26.dp.toPx() * (0.7f + 0.5f * envelope)
            val tri = Path().apply {
                moveTo(centerPt.x, centerPt.y - triR)
                lineTo(centerPt.x + triR * 0.88f, centerPt.y + triR * 0.65f)
                lineTo(centerPt.x - triR * 0.88f, centerPt.y + triR * 0.65f)
                close()
            }
            drawPath(
                path = tri,
                color = primary.copy(alpha = 0.62f * envelope),
                style = strokeThin
            )
            // Tiny counter-orbiting vertex nodes
            for (k in 0..2) {
                val ang = (k * 120f - 90f) * (PI / 180.0)
                val vx = centerPt.x + (cos(ang) * triR * 1.18f).toFloat()
                val vy = centerPt.y + (sin(ang) * triR * 1.18f).toFloat()
                drawCircle(
                    color = secondary.copy(alpha = 0.80f * envelope),
                    radius = 2.dp.toPx(),
                    center = Offset(vx, vy)
                )
            }
        }
    }
}
