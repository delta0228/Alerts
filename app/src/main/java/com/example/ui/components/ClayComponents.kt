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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.ClaySurfaceBright
import com.example.ui.theme.ClaySurfaceRecessed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

/**
 * Minimalist Financial Card surface:
 * Clean flat elevation on dark navy separated by crisp 1dp hairline border.
 * Eliminates heavy multi-layer drop shadows and gradient wash for both clarity and 60fps performance.
 */
fun Modifier.claySurface(
    cornerRadius: Dp = 14.dp,
    baseColor: Color = ClaySurface,
    shadowColor: Color = ClayBorder,
    highlightColor: Color = Color.Transparent,
    elevation: Dp = 0.dp,
    accentBorder: Color? = null
): Modifier = this.drawBehind {
    val clampedRadius = cornerRadius.coerceAtMost(16.dp).toPx()
    val corner = CornerRadius(clampedRadius, clampedRadius)

    drawRoundRect(
        color = baseColor,
        cornerRadius = corner
    )

    val strokePx = 1.dp.toPx()
    val borderColor = accentBorder?.copy(alpha = 0.65f) ?: ClayBorder
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
        size = Size(
            (size.width - strokePx).coerceAtLeast(0f),
            (size.height - strokePx).coerceAtLeast(0f)
        ),
        cornerRadius = CornerRadius((clampedRadius - strokePx * 0.5f).coerceAtLeast(0f)),
        style = Stroke(width = strokePx)
    )
}

/**
 * Inset/recessed metric well & chart container with subtle 1dp hairline outline.
 */
fun Modifier.clayRecessed(
    cornerRadius: Dp = 10.dp,
    baseColor: Color = ClaySurfaceRecessed,
    accentBorder: Color? = null
): Modifier = this.drawBehind {
    val clampedRadius = cornerRadius.coerceAtMost(12.dp).toPx()
    val corner = CornerRadius(clampedRadius, clampedRadius)

    drawRoundRect(
        color = baseColor,
        cornerRadius = corner
    )

    val strokePx = 1.dp.toPx()
    val borderColor = accentBorder?.copy(alpha = 0.55f) ?: ClayBorder.copy(alpha = 0.7f)
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
        size = Size(
            (size.width - strokePx).coerceAtLeast(0f),
            (size.height - strokePx).coerceAtLeast(0f)
        ),
        cornerRadius = CornerRadius((clampedRadius - strokePx * 0.5f).coerceAtLeast(0f)),
        style = Stroke(width = strokePx)
    )
}

/**
 * Clean minimalist action button / badge surface.
 */
fun Modifier.clayPill(
    color: Color,
    cornerRadius: Dp = 12.dp,
    elevation: Dp = 0.dp
): Modifier = this.drawBehind {
    val clampedRadius = cornerRadius.coerceAtMost(14.dp).toPx()
    val corner = CornerRadius(clampedRadius, clampedRadius)

    drawRoundRect(
        color = color,
        cornerRadius = corner
    )

    val strokePx = 1.dp.toPx()
    drawRoundRect(
        color = Color.White.copy(alpha = 0.10f),
        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
        size = Size(
            (size.width - strokePx).coerceAtLeast(0f),
            (size.height - strokePx).coerceAtLeast(0f)
        ),
        cornerRadius = CornerRadius((clampedRadius - strokePx * 0.5f).coerceAtLeast(0f)),
        style = Stroke(width = strokePx)
    )
}

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    baseColor: Color = ClaySurface,
    elevation: Dp = 0.dp,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedRadius = cornerRadius.coerceAtMost(16.dp)
    val shape = RoundedCornerShape(resolvedRadius)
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
                cornerRadius = resolvedRadius,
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
    cornerRadius: Dp = 12.dp,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val resolvedRadius = cornerRadius.coerceAtMost(14.dp)
    val shape = RoundedCornerShape(resolvedRadius)
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        ProvideTextStyle(value = MaterialTheme.typography.labelLarge.copy(color = contentColor)) {
            Row(
                modifier = modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clayPill(color = containerColor, cornerRadius = resolvedRadius, elevation = elevation)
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
    cornerRadius: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
    content: @Composable RowScope.() -> Unit
) {
    val resolvedRadius = cornerRadius.coerceAtMost(12.dp)
    val shape = RoundedCornerShape(resolvedRadius)
    val bgMod = if (selected) {
        Modifier.clayPill(color = selectedColor, cornerRadius = resolvedRadius)
    } else {
        Modifier.claySurface(cornerRadius = resolvedRadius, baseColor = unselectedColor)
    }

    val resolvedContentColor = if (selected) selectedContentColor else unselectedContentColor
    CompositionLocalProvider(
        LocalContentColor provides resolvedContentColor
    ) {
        ProvideTextStyle(value = MaterialTheme.typography.labelLarge.copy(color = resolvedContentColor)) {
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
    size: Dp = 36.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clayPill(color = color, cornerRadius = 10.dp),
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
        modifier = modifier.background(ClayCanvas),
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
                fontSize = 12.sp,
                color = TextMuted
            )
        }
    }
}
