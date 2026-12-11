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

enum class ExpressivePaletteId(
    val displayName: String,
    val shortLabel: String,
    val primarySwatch: Color,
    val secondarySwatch: Color
) {
    ACID_COBALT("Acid Lime & Cobalt", "LIME", Color(0xFFC8FF4D), Color(0xFF3B66FF)),
    CORAL_VIOLET("Neon Coral & Violet", "CORAL", Color(0xFFFF4D6D), Color(0xFF9D4EDD)),
    CYAN_MAGENTA("Cyber Cyan & Magenta", "CYAN", Color(0xFF00F5D4), Color(0xFFF15BB5))
}

enum class SpatialMaterialMode(
    val shortLabel: String,
    val hudLabel: String
) {
    GLASS("유리(Glass)", "IRIDESCENT GLASS"),
    CLAY("클레이(Clay)", "MATTE CLAY"),
    CHROME("크롬(Chrome)", "BRUSHED CHROME")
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
    val AcidCobalt = ExpressivePaletteTokens(
        id = ExpressivePaletteId.ACID_COBALT,
        bgVoid = Color(0xFF07080C),
        surfaceGlass = Color(0xBD141722),
        surfaceGlassSolid = Color(0xFF141722),
        borderLuminous = Color(0x47C8FF4D),
        borderSubtle = Color(0x1FFFFFFF),
        accentPrimary = Color(0xFFC8FF4D),
        accentPrimaryInk = Color(0xFF07080C),
        accentSecondary = Color(0xFF3B66FF),
        aura1 = Color(0x6BC8FF4D),
        aura2 = Color(0x7A3B66FF),
        aura3 = Color(0x528C52FF),
        textMain = Color(0xFFF5F6FA),
        textSub = Color(0xFF9499AD),
        textMuted = Color(0xFF666C82),
        positive = Color(0xFFC8FF4D),
        negative = Color(0xFFFF5A76)
    )

    val CoralViolet = ExpressivePaletteTokens(
        id = ExpressivePaletteId.CORAL_VIOLET,
        bgVoid = Color(0xFF0B070E),
        surfaceGlass = Color(0xBD1D1326),
        surfaceGlassSolid = Color(0xFF1D1326),
        borderLuminous = Color(0x52FF4D6D),
        borderSubtle = Color(0x22FFFFFF),
        accentPrimary = Color(0xFFFF4D6D),
        accentPrimaryInk = Color(0xFFFFFFFF),
        accentSecondary = Color(0xFF9D4EDD),
        aura1 = Color(0x73FF4D6D),
        aura2 = Color(0x809D4EDD),
        aura3 = Color(0x47FF9E00),
        textMain = Color(0xFFFAF5F8),
        textSub = Color(0xFFA695B0),
        textMuted = Color(0xFF74657F),
        positive = Color(0xFF4ADE80),
        negative = Color(0xFFFF4D6D)
    )

    val CyanMagenta = ExpressivePaletteTokens(
        id = ExpressivePaletteId.CYAN_MAGENTA,
        bgVoid = Color(0xFF050A0E),
        surfaceGlass = Color(0xBD0E1C26),
        surfaceGlassSolid = Color(0xFF0E1C26),
        borderLuminous = Color(0x4D00F5D4),
        borderSubtle = Color(0x1FFFFFFF),
        accentPrimary = Color(0xFF00F5D4),
        accentPrimaryInk = Color(0xFF050A0E),
        accentSecondary = Color(0xFFF15BB5),
        aura1 = Color(0x6600F5D4),
        aura2 = Color(0x75F15BB5),
        aura3 = Color(0x5700BBF9),
        textMain = Color(0xFFF2FAFC),
        textSub = Color(0xFF89A3B2),
        textMuted = Color(0xFF5D7685),
        positive = Color(0xFF00F5D4),
        negative = Color(0xFFF15BB5)
    )

    fun of(id: ExpressivePaletteId): ExpressivePaletteTokens = when (id) {
        ExpressivePaletteId.ACID_COBALT -> AcidCobalt
        ExpressivePaletteId.CORAL_VIOLET -> CoralViolet
        ExpressivePaletteId.CYAN_MAGENTA -> CyanMagenta
    }
}

val LocalExpressivePalette = staticCompositionLocalOf { ExpressivePalettes.AcidCobalt }

@Composable
fun rememberAnimatedExpressivePalette(targetId: ExpressivePaletteId): ExpressivePaletteTokens {
    val target = ExpressivePalettes.of(targetId)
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

// Extreme Scale Contrast Kinetic Typography Tokens (44pt Display x 10pt Mono Telemetry)
val KineticDisplaySans = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Black,
    fontSize = 36.sp,
    lineHeight = 37.sp,
    letterSpacing = (-1.4).sp
)

val KineticDisplaySerifItalic = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Normal,
    fontStyle = FontStyle.Italic,
    fontSize = 40.sp,
    lineHeight = 42.sp,
    letterSpacing = (-0.6).sp
)

val TelemetryMonoMicro = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 10.sp,
    lineHeight = 13.sp,
    letterSpacing = 1.1.sp,
    fontFeatureSettings = "tnum"
)

val TelemetryMonoValue = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum"
)
