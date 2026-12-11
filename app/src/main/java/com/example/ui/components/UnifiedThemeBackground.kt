package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.LocalAppTokens

/**
 * Unified Theme Background Dispatcher.
 * Switches smoothly between:
 *  - GLACIAL_NORDIC: Living Icelandic mist + Lissajous triangulation + 32-particle snow
 *  - EXPRESSIVE_LUMINOUS: OLED fluid Mesh Aura orbs
 *  - ORDERFLOW_DESK: Crisp institutional matte grid + subtle radar scanline
 */
@Composable
fun UnifiedThemeBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    when (LocalAppThemeMode.current) {
        AppThemeMode.GLACIAL_NORDIC -> GlacialNordicBackground(modifier = modifier, content = content)
        AppThemeMode.EXPRESSIVE_LUMINOUS -> LuminousMeshBackground(modifier = modifier, content = content)
        AppThemeMode.ORDERFLOW_DESK -> OrderflowDeskBackground(modifier = modifier, content = content)
    }
}

@Composable
private fun OrderflowDeskBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalAppTokens.current
    val motionPolicy = rememberMotionPerformanceState()
    val scanY = if (motionPolicy.shouldAnimateBackground) {
        val infinite = rememberInfiniteTransition(label = "OrderflowScan")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ScanlineProgress"
        ).value
    } else {
        0.35f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 34.dp.toPx()
            val gridColor = tokens.border.copy(alpha = 0.28f)
            var x = 0f
            while (x <= size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.6.dp.toPx())
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.6.dp.toPx())
                y += step
            }

            // Subtle institutional horizontal telemetry scan sweep
            val beamY = scanY * size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        tokens.accent.copy(alpha = 0.055f),
                        Color.Transparent
                    ),
                    startY = (beamY - 70.dp.toPx()).coerceAtLeast(0f),
                    endY = (beamY + 70.dp.toPx()).coerceAtMost(size.height)
                )
            )
        }
        content()
    }
}
