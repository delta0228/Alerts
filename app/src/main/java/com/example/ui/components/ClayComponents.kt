package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCanvasDeep
import com.example.ui.theme.ClayInnerHighlight
import com.example.ui.theme.ClayInnerShade
import com.example.ui.theme.ClayOuterHighlight
import com.example.ui.theme.ClayOuterShadow
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.TextPrimary

/**
 * Tactile 3D Claymorphism surface modifier (API 24+ safe):
 * - Soft ambient outer drop shadow (bottom-right)
 * - Soft top-left light aura
 * - Plump rounded gradient body
 * - Inner specular highlight (top-left) + inner shade bevel (bottom-right)
 */
fun Modifier.claySurface(
    cornerRadius: Dp = 24.dp,
    baseColor: Color = ClaySurface,
    shadowColor: Color = ClayOuterShadow,
    highlightColor: Color = ClayOuterHighlight,
    elevation: Dp = 7.dp,
    accentBorder: Color? = null
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val elevPx = elevation.toPx()

    // 1. Multi-layer soft outer drop shadow (bottom-right)
    drawRoundRect(
        color = shadowColor.copy(alpha = 0.22f),
        topLeft = Offset(elevPx * 0.55f, elevPx * 0.85f),
        size = Size(size.width, size.height),
        cornerRadius = corner
    )
    drawRoundRect(
        color = shadowColor.copy(alpha = 0.36f),
        topLeft = Offset(elevPx * 0.30f, elevPx * 0.45f),
        size = Size(size.width, size.height),
        cornerRadius = corner
    )

    // 2. Top-left outer highlight aura
    drawRoundRect(
        color = highlightColor.copy(alpha = 0.72f),
        topLeft = Offset(-elevPx * 0.28f, -elevPx * 0.32f),
        size = Size(size.width, size.height),
        cornerRadius = corner
    )

    // 3. Plump clay body with subtle top-left to bottom-right gradient
    val topTint = blendColors(baseColor, Color.White, 0.28f)
    val bottomTint = blendColors(baseColor, ClayInnerShade, 0.14f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(topTint, baseColor, bottomTint),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        cornerRadius = corner
    )

    // 4. Inner specular rim (top-left bright, bottom-right soft shade)
    val strokePx = 1.6.dp.toPx()
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                ClayInnerHighlight.copy(alpha = 0.92f),
                Color.Transparent,
                shadowColor.copy(alpha = 0.26f)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
        size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radiusPx - strokePx * 0.5f).coerceAtLeast(0f)),
        style = Stroke(width = strokePx)
    )

    if (accentBorder != null) {
        drawRoundRect(
            color = accentBorder.copy(alpha = 0.55f),
            cornerRadius = corner,
            style = Stroke(width = 1.3.dp.toPx())
        )
    }
}

/**
 * Concave/recessed sculpted clay well for search bars, chart wells, tracks, and inner badges.
 */
fun Modifier.clayRecessed(
    cornerRadius: Dp = 18.dp,
    baseColor: Color = ClaySurfaceRecessed,
    accentBorder: Color? = null
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val darkWell = blendColors(baseColor, ClayOuterShadow, 0.22f)
    val lightWell = blendColors(baseColor, Color.White, 0.35f)

    // Concave gradient (darker top-left, lighter bottom-right)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(darkWell, baseColor, lightWell),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        cornerRadius = corner
    )

    // Inner recessed lip
    val strokePx = 1.4.dp.toPx()
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                ClayOuterShadow.copy(alpha = 0.45f),
                Color.Transparent,
                Color.White.copy(alpha = 0.85f)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
        size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radiusPx - strokePx * 0.5f).coerceAtLeast(0f)),
        style = Stroke(width = strokePx)
    )

    if (accentBorder != null) {
        drawRoundRect(
            color = accentBorder.copy(alpha = 0.5f),
            cornerRadius = corner,
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

/**
 * Puffy 3D colored clay pill/button modifier.
 */
fun Modifier.clayPill(
    color: Color,
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 5.dp
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val elevPx = elevation.toPx()

    // Colored ambient clay shadow
    drawRoundRect(
        color = blendColors(color, Color.Black, 0.25f).copy(alpha = 0.22f),
        topLeft = Offset(elevPx * 0.3f, elevPx * 0.75f),
        size = Size(size.width, size.height),
        cornerRadius = corner
    )

    // Plump gradient fill
    val topColor = blendColors(color, Color.White, 0.22f)
    val bottomColor = blendColors(color, Color.Black, 0.10f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(topColor, color, bottomColor),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        cornerRadius = corner
    )

    // Top-left inner specular highlight
    val strokePx = 1.4.dp.toPx()
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.65f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.14f)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
        size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radiusPx - strokePx * 0.5f).coerceAtLeast(0f)),
        style = Stroke(width = strokePx)
    )
}

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    baseColor: Color = ClaySurface,
    elevation: Dp = 7.dp,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .claySurface(
                cornerRadius = cornerRadius,
                baseColor = baseColor,
                elevation = elevation,
                accentBorder = accentBorder
            )
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun ClayPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ClaySurfaceBright,
    contentColor: Color = TextPrimary,
    cornerRadius: Dp = 18.dp,
    elevation: Dp = 5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        ProvideTextStyle(value = MaterialTheme.typography.bodyLarge.copy(color = contentColor)) {
            Row(
                modifier = modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clayPill(color = containerColor, cornerRadius = cornerRadius, elevation = elevation)
                    .clip(shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = onClick
                    )
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun ClayChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color,
    unselectedColor: Color = ClaySurface,
    selectedContentColor: Color = Color.White,
    unselectedContentColor: Color = TextPrimary,
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bgMod = if (selected) {
        Modifier.clayPill(color = selectedColor, cornerRadius = cornerRadius, elevation = 4.dp)
    } else {
        Modifier.claySurface(cornerRadius = cornerRadius, baseColor = unselectedColor, elevation = 4.dp)
    }

    val resolvedContentColor = if (selected) selectedContentColor else unselectedContentColor
    CompositionLocalProvider(
        LocalContentColor provides resolvedContentColor
    ) {
        ProvideTextStyle(value = MaterialTheme.typography.bodyLarge.copy(color = resolvedContentColor)) {
            Row(
                modifier = modifier
                    .then(bgMod)
                    .clip(shape)
                    .clickable(onClick = onClick)
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun ClayIconSphere(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clayPill(color = color, cornerRadius = size / 2, elevation = 4.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun ClayCanvasBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(ClayCanvas, ClayCanvasDeep, ClayCanvas)
            )
        ),
        content = content
    )
}

@Composable
fun ClaySectionLabel(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = com.example.ui.theme.TextMuted
            )
        }
    }
}

private fun blendColors(from: Color, to: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
        alpha = from.alpha + (to.alpha - from.alpha) * t
    )
}
