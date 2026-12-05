package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FintechDarkColorScheme = darkColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = ClaySky,
    onPrimaryContainer = BrandPrimaryLight,
    secondary = NeonGreen,
    onSecondary = Color(0xFF062118),
    secondaryContainer = ClayMint,
    onSecondaryContainer = NeonGreen,
    tertiary = NeonAmber,
    onTertiary = Color(0xFF261800),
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

// Disciplined financial corner geometry (8dp ~ 16dp)
val ClayShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FintechDarkColorScheme,
        typography = Typography,
        shapes = ClayShapes,
        content = content
    )
}
