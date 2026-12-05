package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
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

// Sharp architectural trading geometry (4dp ~ 8dp) — avoids puffy generic rounded cards
val ClayShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseDensity = LocalDensity.current
    val compactDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * 0.90f
    )
    CompositionLocalProvider(LocalDensity provides compactDensity) {
        MaterialTheme(
            colorScheme = GrowwObsidianColorScheme,
            typography = Typography,
            shapes = ClayShapes,
            content = content
        )
    }
}
