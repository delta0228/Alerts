package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Unified Global Design Token Contract (`AppTheme` / `LocalAppTokens`).
 * Every screen, chart, treemap, donut, modal sheet, and sub-component reads from here —
 * eliminating hardcoded hex colors and ensuring 100% visual cohesion across v3 and v4.
 */
@Immutable
data class AppDesignTokens(
    val themeName: String,
    val isGlassStyle: Boolean,
    // Surfaces
    val canvas: Color,
    val canvasDeep: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceRecessed: Color,
    val sheetBg: Color,
    val overlayScrim: Color,
    // Borders & Geometry
    val border: Color,
    val borderHighlight: Color,
    val borderWidth: Dp,
    val cardRadius: Dp,
    val controlRadius: Dp,
    val sheetRadius: Dp,
    // Brand & Interactive Accents
    val accent: Color,
    val accentInk: Color,
    val accentSecondary: Color,
    val accentTint: Color,
    // Text Hierarchy
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    // Semantic Market Signals (UP / DOWN / FAVORITE)
    val signalUp: Color,
    val signalDown: Color,
    val signalUpTint: Color,
    val signalDownTint: Color,
    val signalFavorite: Color,
    val signalNeutral: Color,
    // Treemap Semantic Gradation
    val treemapUpStrongBg: Color,
    val treemapUpMidBg: Color,
    val treemapUpSoftBg: Color,
    val treemapFlatBg: Color,
    val treemapDownSoftBg: Color,
    val treemapDownMidBg: Color,
    val treemapDownStrongBg: Color,
    val treemapDownBorder: Color,
    val treemapDownText: Color,
    // Donut Slice Palette
    val donutSlices: List<Color>,
    // Candlestick & Technical Chart Semantic Colors
    val candleUp: Color,
    val candleDown: Color,
    val volumeUp: Color,
    val volumeDown: Color,
    val volumeAvg: Color,
    val chartGrid: Color,
    val waveImpulse: Color,
    val waveCorrective: Color,
    val indicatorMa5: Color,
    val indicatorMa20: Color,
    val indicatorMa60: Color,
    val indicatorBollinger: Color
)

object AppTokenPresets {
    /**
     * V4 GLACIAL NORDIC — Pure Monochrome White/Black Basalt + Glacier Ice Blue (#A5F3FC).
     * ZERO harsh red anywhere: downward moves render in calm volcanic basalt & cool graphite mist,
     * upward moves illuminate in Glacier Ice Blue (#A5F3FC) & Frost White (#F2F8FA).
     */
    fun glacialNordic(palette: ExpressivePaletteTokens): AppDesignTokens {
        val iceBlue = Color(0xFFA5F3FC)
        val iceSoft = Color(0xFF67C8D9)
        val mistSilver = Color(0xFF8C9EA8)
        val basaltDown = Color(0xFF7B8E9A)
        val frostWhite = Color(0xFFF2F7FA)

        return AppDesignTokens(
            themeName = "GLACIAL_NORDIC",
            isGlassStyle = false,
            canvas = palette.bgVoid,
            canvasDeep = Color(0xFF06080A),
            surface = Color(0xDE13191D),
            surfaceElevated = Color(0xEB1B2329),
            surfaceRecessed = Color(0xFF0C1013),
            sheetBg = Color(0xF70D1216),
            overlayScrim = Color(0xCC040608),
            border = Color(0x2EEAF3F7),
            borderHighlight = Color(0x75A5F3FC),
            borderWidth = 0.75.dp,
            cardRadius = 8.dp,
            controlRadius = 4.dp,
            sheetRadius = 14.dp,
            accent = frostWhite,
            accentInk = Color(0xFF080B0D),
            accentSecondary = iceBlue,
            accentTint = Color(0x1EA5F3FC),
            textPrimary = frostWhite,
            textSecondary = Color(0xFFB3C2CA),
            textMuted = Color(0xFF6E7F89),
            signalUp = iceBlue,
            signalDown = basaltDown,
            signalUpTint = Color(0x24A5F3FC),
            signalDownTint = Color(0x243A4750),
            signalFavorite = frostWhite,
            signalNeutral = mistSilver,
            treemapUpStrongBg = Color(0xFF1F4D5A),
            treemapUpMidBg = Color(0xFF173944),
            treemapUpSoftBg = Color(0xFF122830),
            treemapFlatBg = Color(0xFF151C21),
            treemapDownSoftBg = Color(0xFF11161A),
            treemapDownMidBg = Color(0xFF0D1115),
            treemapDownStrongBg = Color(0xFF090C0F),
            treemapDownBorder = Color(0xFF2B3740),
            treemapDownText = Color(0xFF8FA2AE),
            donutSlices = listOf(
                frostWhite,
                iceBlue,
                iceSoft,
                Color(0xFF7D93A0),
                Color(0xFF4C5E69),
                Color(0xFF2B373F)
            ),
            candleUp = iceBlue,
            candleDown = Color(0xFF4F606B),
            volumeUp = Color(0x99A5F3FC),
            volumeDown = Color(0x803C4B54),
            volumeAvg = Color(0xFF2D3941),
            chartGrid = Color(0x1AEAF3F7),
            waveImpulse = iceBlue,
            waveCorrective = Color(0xFFB2C4CE),
            indicatorMa5 = frostWhite,
            indicatorMa20 = iceBlue,
            indicatorMa60 = Color(0xFF78909C),
            indicatorBollinger = Color(0xFF4A5D68)
        )
    }

    /**
     * V3 EXPRESSIVE LUMINOUS — Dynamic OLED Palette-Driven Glassmorphism.
     */
    fun expressiveLuminous(palette: ExpressivePaletteTokens): AppDesignTokens {
        val base = palette.surfaceGlassSolid
        val up = palette.positive
        val down = palette.negative
        return AppDesignTokens(
            themeName = "EXPRESSIVE_LUMINOUS",
            isGlassStyle = true,
            canvas = palette.bgVoid,
            canvasDeep = Color(0xFF05060A),
            surface = palette.surfaceGlass,
            surfaceElevated = lerp(base, Color.White, 0.06f),
            surfaceRecessed = Color(0xB8080A10),
            sheetBg = lerp(palette.bgVoid, base, 0.45f).copy(alpha = 0.96f),
            overlayScrim = Color(0xCC040508),
            border = palette.borderLuminous,
            borderHighlight = palette.accentPrimary.copy(alpha = 0.72f),
            borderWidth = 1.dp,
            cardRadius = 22.dp,
            controlRadius = 12.dp,
            sheetRadius = 26.dp,
            accent = palette.accentPrimary,
            accentInk = palette.accentPrimaryInk,
            accentSecondary = palette.accentSecondary,
            accentTint = palette.accentPrimary.copy(alpha = 0.16f),
            textPrimary = palette.textMain,
            textSecondary = palette.textSub,
            textMuted = palette.textMuted,
            signalUp = up,
            signalDown = down,
            signalUpTint = up.copy(alpha = 0.16f),
            signalDownTint = down.copy(alpha = 0.18f),
            signalFavorite = Color(0xFFFACC15),
            signalNeutral = palette.textSub,
            treemapUpStrongBg = lerp(base, up, 0.42f),
            treemapUpMidBg = lerp(base, up, 0.28f),
            treemapUpSoftBg = lerp(base, up, 0.16f),
            treemapFlatBg = base.copy(alpha = 0.88f),
            treemapDownSoftBg = lerp(base, down, 0.22f),
            treemapDownMidBg = lerp(base, down, 0.34f),
            treemapDownStrongBg = lerp(base, down, 0.46f),
            treemapDownBorder = down.copy(alpha = 0.58f),
            treemapDownText = down,
            donutSlices = listOf(
                palette.accentPrimary,
                palette.accentSecondary,
                Color(0xFFEAB308),
                Color(0xFFA5B4FC),
                down,
                Color(0xFF00F5D4)
            ),
            candleUp = up,
            candleDown = down,
            volumeUp = up.copy(alpha = 0.65f),
            volumeDown = down.copy(alpha = 0.58f),
            volumeAvg = Color(0xFF32394A),
            chartGrid = Color(0x18FFFFFF),
            waveImpulse = palette.accentPrimary,
            waveCorrective = palette.accentSecondary,
            indicatorMa5 = palette.accentPrimary,
            indicatorMa20 = Color(0xFFEAB308),
            indicatorMa60 = palette.accentSecondary,
            indicatorBollinger = Color(0xFF566075)
        )
    }

    /**
     * V2 ORDERFLOW DESK — Matte Pitch-Black Institutional Trading Surface + Sharp 1dp Hairlines.
     */
    fun orderflowDesk(palette: ExpressivePaletteTokens): AppDesignTokens {
        val base = palette.surfaceGlassSolid
        val up = palette.positive
        val down = palette.negative
        return AppDesignTokens(
            themeName = "ORDERFLOW_DESK",
            isGlassStyle = false,
            canvas = palette.bgVoid,
            canvasDeep = Color(0xFF050709),
            surface = Color(0xFF11151B),
            surfaceElevated = Color(0xFF171D26),
            surfaceRecessed = Color(0xFF0B0E12),
            sheetBg = Color(0xFA0E1217),
            overlayScrim = Color(0xCC040608),
            border = Color(0xFF232C38),
            borderHighlight = palette.accentPrimary.copy(alpha = 0.80f),
            borderWidth = 1.dp,
            cardRadius = 6.dp,
            controlRadius = 4.dp,
            sheetRadius = 10.dp,
            accent = palette.accentPrimary,
            accentInk = palette.accentPrimaryInk,
            accentSecondary = palette.accentSecondary,
            accentTint = palette.accentPrimary.copy(alpha = 0.14f),
            textPrimary = palette.textMain,
            textSecondary = palette.textSub,
            textMuted = palette.textMuted,
            signalUp = up,
            signalDown = down,
            signalUpTint = up.copy(alpha = 0.14f),
            signalDownTint = down.copy(alpha = 0.15f),
            signalFavorite = Color(0xFFFBBF24),
            signalNeutral = Color(0xFF94A3B8),
            treemapUpStrongBg = lerp(base, up, 0.38f),
            treemapUpMidBg = lerp(base, up, 0.25f),
            treemapUpSoftBg = lerp(base, up, 0.14f),
            treemapFlatBg = Color(0xFF141920),
            treemapDownSoftBg = lerp(base, down, 0.18f),
            treemapDownMidBg = lerp(base, down, 0.28f),
            treemapDownStrongBg = lerp(base, down, 0.40f),
            treemapDownBorder = down.copy(alpha = 0.55f),
            treemapDownText = down,
            donutSlices = listOf(
                palette.accentPrimary,
                palette.accentSecondary,
                Color(0xFFF59E0B),
                Color(0xFF818CF8),
                down,
                Color(0xFF10B981)
            ),
            candleUp = up,
            candleDown = down,
            volumeUp = up.copy(alpha = 0.62f),
            volumeDown = down.copy(alpha = 0.54f),
            volumeAvg = Color(0xFF2A3442),
            chartGrid = Color(0xFF1A222D),
            waveImpulse = palette.accentPrimary,
            waveCorrective = Color(0xFFF59E0B),
            indicatorMa5 = palette.accentPrimary,
            indicatorMa20 = Color(0xFFF59E0B),
            indicatorMa60 = palette.accentSecondary,
            indicatorBollinger = Color(0xFF475569)
        )
    }

    fun forMode(mode: AppThemeMode, palette: ExpressivePaletteTokens): AppDesignTokens = when (mode) {
        AppThemeMode.GLACIAL_NORDIC -> glacialNordic(palette)
        AppThemeMode.EXPRESSIVE_LUMINOUS -> expressiveLuminous(palette)
        AppThemeMode.ORDERFLOW_DESK -> orderflowDesk(palette)
    }
}

val LocalAppTokens = staticCompositionLocalOf {
    AppTokenPresets.glacialNordic(ExpressivePalettes.AcidCobalt)
}

@Composable
fun rememberAnimatedAppTokens(target: AppDesignTokens): AppDesignTokens {
    val spec = tween<Color>(durationMillis = 360)
    val canvas by animateColorAsState(target.canvas, spec, label = "tokCanvas")
    val surface by animateColorAsState(target.surface, spec, label = "tokSurface")
    val border by animateColorAsState(target.border, spec, label = "tokBorder")
    val accent by animateColorAsState(target.accent, spec, label = "tokAccent")
    val accentInk by animateColorAsState(target.accentInk, spec, label = "tokAccentInk")
    val signalUp by animateColorAsState(target.signalUp, spec, label = "tokUp")
    val signalDown by animateColorAsState(target.signalDown, spec, label = "tokDown")
    return target.copy(
        canvas = canvas,
        surface = surface,
        border = border,
        accent = accent,
        accentInk = accentInk,
        signalUp = signalUp,
        signalDown = signalDown
    )
}

/**
 * Unified Surface Card modifier that automatically inherits V3 Glassmorphism OR
 * V4 Frosted Volcanic Basalt Hairline styling across all screens and shared v2 sub-sheets.
 */
fun Modifier.themedSurfaceCard(
    cornerRadius: Dp? = null,
    highlighted: Boolean = false
): Modifier = composed {
    val t = LocalAppTokens.current
    val r = cornerRadius ?: t.cardRadius
    val shape = RoundedCornerShape(r)
    if (t.isGlassStyle) {
        this
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        t.surface.copy(alpha = 0.84f),
                        t.surface.copy(alpha = 0.68f)
                    )
                ),
                shape = shape
            )
            .border(
                width = if (highlighted) 1.1.dp else t.borderWidth,
                brush = Brush.linearGradient(
                    colors = if (highlighted) {
                        listOf(t.accent.copy(alpha = 0.72f), t.accentSecondary.copy(alpha = 0.45f), t.border)
                    } else {
                        listOf(t.border, Color.White.copy(alpha = 0.08f), t.accentSecondary.copy(alpha = 0.22f))
                    }
                ),
                shape = shape
            )
    } else if (t.themeName == "ORDERFLOW_DESK") {
        this
            .clip(shape)
            .background(t.surface, shape = shape)
            .border(
                width = if (highlighted) 1.1.dp else t.borderWidth,
                color = if (highlighted) t.borderHighlight else t.border,
                shape = shape
            )
    } else {
        this
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE0161E24),
                        Color(0xEB0E1317)
                    )
                ),
                shape = shape
            )
            .border(
                width = if (highlighted) 1.dp else t.borderWidth,
                color = if (highlighted) t.borderHighlight else t.border,
                shape = shape
            )
    }
}
