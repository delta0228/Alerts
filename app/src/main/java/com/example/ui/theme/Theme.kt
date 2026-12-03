package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ClayLightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = ClaySky,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = NeonGreen,
    onSecondary = Color.White,
    secondaryContainer = ClayMint,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = NeonAmber,
    onTertiary = Color.White,
    tertiaryContainer = ClayButter,
    onTertiaryContainer = Color(0xFF78350F),
    background = ClayCanvas,
    onBackground = TextPrimary,
    surface = ClaySurface,
    onSurface = TextPrimary,
    surfaceVariant = ClaySurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ClayBorder,
    outlineVariant = ClayInnerShade
)

val ClayShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClayLightColorScheme,
        typography = Typography,
        shapes = ClayShapes,
        content = content
    )
}
