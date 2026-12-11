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
    paletteId: ExpressivePaletteId = ExpressivePaletteId.ACID_COBALT,
    content: @Composable () -> Unit
) {
    val palette = rememberAnimatedExpressivePalette(paletteId)
    val dynamicColorScheme = darkColorScheme(
        primary = palette.accentPrimary,
        onPrimary = palette.accentPrimaryInk,
        primaryContainer = palette.surfaceGlassSolid,
        onPrimaryContainer = palette.accentPrimary,
        secondary = palette.accentSecondary,
        onSecondary = Color.White,
        secondaryContainer = palette.surfaceGlassSolid,
        onSecondaryContainer = palette.accentPrimary,
        tertiary = NeonAmber,
        onTertiary = Color(0xFF1A1405),
        background = palette.bgVoid,
        onBackground = palette.textMain,
        surface = palette.surfaceGlassSolid,
        onSurface = palette.textMain,
        surfaceVariant = palette.surfaceGlassSolid,
        onSurfaceVariant = palette.textSub,
        outline = palette.borderLuminous,
        outlineVariant = palette.borderSubtle,
        error = palette.negative,
        onError = Color.White
    )
    val baseDensity = LocalDensity.current
    val compactDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * 0.92f
    )
    CompositionLocalProvider(
        LocalDensity provides compactDensity,
        LocalExpressivePalette provides palette
    ) {
        MaterialTheme(
            colorScheme = dynamicColorScheme,
            typography = Typography,
            shapes = ClayShapes,
            content = content
        )
    }
}
