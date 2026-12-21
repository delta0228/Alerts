package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Single unified design system: Glacial Nordic (zero-red volcanic basalt + glacier ice blue).
 */
enum class AppThemeMode(
    val displayName: String,
    val shortLabel: String,
    val subtitle: String
) {
    GLACIAL_NORDIC("Glacial Nordic", "NORDIC", "빙하 아이스 · 현무암 · 무적색")
}

enum class ExpressivePaletteId(
    val displayName: String,
    val shortLabel: String,
    val primarySwatch: Color,
    val secondarySwatch: Color
) {
    ACID_COBALT("Glacial Nordic // Mist", "MIST", Color(0xFF9AAAB1), Color(0xFF111518)),
    CORAL_VIOLET("Arctic Dusk // Basalt", "DUSK", Color(0xFF8399A6), Color(0xFF1E282E)),
    CYAN_MAGENTA("Polar Frost // Ice", "FROST", Color(0xFFC2DDE6), Color(0xFF0D1418));

    fun labelFor(@Suppress("UNUSED_PARAMETER") mode: AppThemeMode = AppThemeMode.GLACIAL_NORDIC): String = shortLabel

    fun titleFor(@Suppress("UNUSED_PARAMETER") mode: AppThemeMode = AppThemeMode.GLACIAL_NORDIC): String = displayName
}

enum class SpatialMaterialMode(
    val shortLabel: String,
    val hudLabel: String
) {
    GLASS("빙하(Glacial)", "GLACIAL MIST"),
    CLAY("현무암(Basalt)", "VOLCANIC BASALT"),
    CHROME("서리(Frost)", "ARCTIC FROST")
}

@Immutable
data class ExpressivePaletteTokens(
    val id: ExpressivePaletteId,
    val bgVoid: Color,
    val surfaceGlass: Color,
    val surfaceGlassSolid: Color,
    val borderLuminous: Color,
    val borderSubtle: Color,
    val accentPrimary: Color,
    val accentPrimaryInk: Color,
    val accentSecondary: Color,
    val aura1: Color,
    val aura2: Color,
    val aura3: Color,
    val textMain: Color,
    val textSub: Color,
    val textMuted: Color,
    val positive: Color,
    val negative: Color
)

object ExpressivePalettes {
    // ── V4 GLACIAL NORDIC (Red-Free White/Black Basalt + Glacier Ice Blue) ────────
    val AcidCobalt = ExpressivePaletteTokens(
        id = ExpressivePaletteId.ACID_COBALT,
        bgVoid = Color(0xFF0A0D0F),
        surfaceGlass = Color(0xD913191D),
        surfaceGlassSolid = Color(0xFF13191D),
        borderLuminous = Color(0x3DEAF3F7),
        borderSubtle = Color(0x1FEAF3F7),
        accentPrimary = Color(0xFFEAF3F7),
        accentPrimaryInk = Color(0xFF0A0D0F),
        accentSecondary = Color(0xFF8BA0AB),
        aura1 = Color(0x4792A3AB),
        aura2 = Color(0x386D7E87),
        aura3 = Color(0x2847565F),
        textMain = Color(0xFFF1F6F8),
        textSub = Color(0xFFB2C1C8),
        textMuted = Color(0xFF72848D),
        positive = Color(0xFFA5F3FC),
        negative = Color(0xFF7B8E9A)
    )

    val CoralViolet = ExpressivePaletteTokens(
        id = ExpressivePaletteId.CORAL_VIOLET,
        bgVoid = Color(0xFF090C0F),
        surfaceGlass = Color(0xD9141C21),
        surfaceGlassSolid = Color(0xFF141C21),
        borderLuminous = Color(0x42B5CBD6),
        borderSubtle = Color(0x20D0E0E8),
        accentPrimary = Color(0xFFB7D4E0),
        accentPrimaryInk = Color(0xFF090C0F),
        accentSecondary = Color(0xFF6B818E),
        aura1 = Color(0x458096A3),
        aura2 = Color(0x38526672),
        aura3 = Color(0x28374750),
        textMain = Color(0xFFF0F5F8),
        textSub = Color(0xFFA8BAC4),
        textMuted = Color(0xFF6B7E88),
        positive = Color(0xFFA5F3FC),
        negative = Color(0xFF788B97)
    )

    val CyanMagenta = ExpressivePaletteTokens(
        id = ExpressivePaletteId.CYAN_MAGENTA,
        bgVoid = Color(0xFF080C0E),
        surfaceGlass = Color(0xD9121B20),
        surfaceGlassSolid = Color(0xFF121B20),
        borderLuminous = Color(0x4AC8E6F0),
        borderSubtle = Color(0x22D4ECF5),
        accentPrimary = Color(0xFFC9E6F0),
        accentPrimaryInk = Color(0xFF080C0E),
        accentSecondary = Color(0xFF7FA8B8),
        aura1 = Color(0x4A9AC1D0),
        aura2 = Color(0x385F8494),
        aura3 = Color(0x2A3B5866),
        textMain = Color(0xFFF3F9FB),
        textSub = Color(0xFFB0C6CE),
        textMuted = Color(0xFF6E8690),
        positive = Color(0xFFBDF7FF),
        negative = Color(0xFF7D929E)
    )

    fun of(id: ExpressivePaletteId): ExpressivePaletteTokens = when (id) {
        ExpressivePaletteId.ACID_COBALT -> AcidCobalt
        ExpressivePaletteId.CORAL_VIOLET -> CoralViolet
        ExpressivePaletteId.CYAN_MAGENTA -> CyanMagenta
    }

    fun of(@Suppress("UNUSED_PARAMETER") mode: AppThemeMode, id: ExpressivePaletteId): ExpressivePaletteTokens = of(id)
}

val LocalExpressivePalette = staticCompositionLocalOf { ExpressivePalettes.AcidCobalt }
val LocalAppThemeMode = staticCompositionLocalOf { AppThemeMode.GLACIAL_NORDIC }

@Composable
fun rememberAnimatedExpressivePalette(
    themeMode: AppThemeMode = AppThemeMode.GLACIAL_NORDIC,
    targetId: ExpressivePaletteId = ExpressivePaletteId.ACID_COBALT
): ExpressivePaletteTokens {
    val target = ExpressivePalettes.of(themeMode, targetId)
    val spec = tween<Color>(durationMillis = 420)
    val bgVoid by animateColorAsState(target.bgVoid, spec, label = "bgVoid")
    val surfaceGlass by animateColorAsState(target.surfaceGlass, spec, label = "surfaceGlass")
    val surfaceGlassSolid by animateColorAsState(target.surfaceGlassSolid, spec, label = "surfaceGlassSolid")
    val borderLuminous by animateColorAsState(target.borderLuminous, spec, label = "borderLuminous")
    val accentPrimary by animateColorAsState(target.accentPrimary, spec, label = "accentPrimary")
    val accentPrimaryInk by animateColorAsState(target.accentPrimaryInk, spec, label = "accentPrimaryInk")
    val accentSecondary by animateColorAsState(target.accentSecondary, spec, label = "accentSecondary")
    val aura1 by animateColorAsState(target.aura1, spec, label = "aura1")
    val aura2 by animateColorAsState(target.aura2, spec, label = "aura2")
    val aura3 by animateColorAsState(target.aura3, spec, label = "aura3")
    val textMain by animateColorAsState(target.textMain, spec, label = "textMain")
    val textSub by animateColorAsState(target.textSub, spec, label = "textSub")
    val positive by animateColorAsState(target.positive, spec, label = "positive")
    val negative by animateColorAsState(target.negative, spec, label = "negative")

    return target.copy(
        bgVoid = bgVoid,
        surfaceGlass = surfaceGlass,
        surfaceGlassSolid = surfaceGlassSolid,
        borderLuminous = borderLuminous,
        accentPrimary = accentPrimary,
        accentPrimaryInk = accentPrimaryInk,
        accentSecondary = accentSecondary,
        aura1 = aura1,
        aura2 = aura2,
        aura3 = aura3,
        textMain = textMain,
        textSub = textSub,
        positive = positive,
        negative = negative
    )
}

// Glacial Nordic Wide-Tracked Minimalist Typography Tokens
val GlacialWideTitle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Light,
    fontSize = 24.sp,
    lineHeight = 29.sp,
    letterSpacing = 6.5.sp
)

val GlacialWideSubtitle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 4.2.sp
)

val GlacialMicroMono = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 9.5.sp,
    lineHeight = 13.sp,
    letterSpacing = 1.6.sp,
    fontFeatureSettings = "tnum"
)

// Shared typography aliases
val KineticDisplaySans = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Light,
    fontSize = 26.sp,
    lineHeight = 30.sp,
    letterSpacing = 4.5.sp
)

val KineticDisplaySerifItalic = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontStyle = FontStyle.Normal,
    fontSize = 14.sp,
    lineHeight = 19.sp,
    letterSpacing = 3.5.sp
)

val TelemetryMonoMicro = GlacialMicroMono

val TelemetryMonoValue = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.5.sp,
    lineHeight = 15.sp,
    fontFeatureSettings = "tnum"
)
