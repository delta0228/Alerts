package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GrowwObsidianColorScheme = darkColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = ClayMint,
    onPrimaryContainer = BrandPrimaryLight,
    secondary = BrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = ClayLavender,
    onSecondaryContainer = ChartVolumeTotal,
    tertiary = NeonAmber,
    onTertiary = Color(0xFF1A1405),
    tertiaryContainer = ClayButter,
    onTertiaryContainer = NeonAmber,
    background = ClayCanvas,
    onBackground = TextPrimary,
    surface = ClaySurface,
    onSurface = TextPrimary,
    surfaceVariant = ClaySurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ClayBorder,
    outlineVariant = ClayInnerHighlight,
    error = NeonRed,
    onError = Color.White
)

// Clean minimalist corner geometry (8dp ~ 14dp)
val ClayShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GrowwObsidianColorScheme,
        typography = Typography,
        shapes = ClayShapes,
        content = content
    )
}
