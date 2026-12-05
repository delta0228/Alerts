package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// 1. Deep Navy Financial Dashboard Surfaces (Minimalist Trading UI)
val ClayCanvas = Color(0xFF101722)          // Deep Obsidian Navy background
val ClayCanvasDeep = Color(0xFF0C121B)      // Recessed navigation / deep chrome
val ClaySurface = Color(0xFF1B2635)         // Primary elevated financial card
val ClaySurfaceBright = Color(0xFF223044)   // Highlighted / active card surface
val ClaySurfaceVariant = Color(0xFF16202E)  // Secondary panel surface
val ClaySurfaceRecessed = Color(0xFF131C29) // Inset metric well & chart canvas

// Crisp Hairline Borders (Replaces heavy multi-layer drop shadows)
val ClayOuterShadow = Color(0xFF080D14)
val ClayOuterHighlight = Color(0xFF2C3E57)
val ClayInnerHighlight = Color(0xFF2A3B52)
val ClayInnerShade = Color(0xFF0E1520)
val ClayBorder = Color(0xFF27364B)

// Translucent Dark-Tuned Semantic Badge Surfaces
val ClayMint = Color(0xFF132D2A)            // Subtle emerald tint (Positive)
val ClayCoral = Color(0xFF331C24)           // Subtle coral-red tint (Negative / Alert)
val ClaySky = Color(0xFF152945)             // Subtle cobalt tint (Primary / Info)
val ClayLavender = Color(0xFF231F3D)        // Subtle violet tint (Strategy / AI)
val ClayButter = Color(0xFF302617)          // Subtle amber tint (Notice / Timestamp)

// 2. Legacy Dark Token Aliases
val DarkOledBackground = ClayCanvas
val DarkBackground = ClayCanvas
val DarkSurface = ClaySurface
val DarkSurfaceVariant = ClaySurfaceVariant
val DarkSurfaceHighlight = ClaySurfaceRecessed
val DarkBorder = ClayBorder

// 3. Restrained High-Contrast Financial Accents
val NeonGreen = Color(0xFF32C48D)           // Positive / Bull / Active Monitoring
val NeonRed = Color(0xFFF06464)             // Negative / Bear / Critical Alert
val NeonCyan = Color(0xFF4C8DFF)            // Unified Primary Cobalt Action
val NeonAmber = Color(0xFFF5B041)           // Warm Amber Highlight / Favorite
val NeonPurple = Color(0xFF7E6DF2)          // Refined Violet (High contrast with white text)

val BrandPrimary = Color(0xFF4C8DFF)
val BrandPrimaryLight = Color(0xFF74A8FF)
val BrandSecondary = Color(0xFF7E6DF2)

// Financial Up/Down Colors
val StockRed = Color(0xFFF06464)
val StockBlue = Color(0xFF4C8DFF)
val StockNeutral = Color(0xFF7B8BA1)

val CandleBullGreen = Color(0xFFF06464)
val CandleBearRed = Color(0xFF4C8DFF)

// Technical Indicator Palette (High clarity on #131C29 chart canvas)
val IndicatorMA5 = Color(0xFFF5B041)        // Warm Gold
val IndicatorMA20 = Color(0xFFF472B6)       // Soft Rose
val IndicatorMA60 = Color(0xFF38BDF8)       // Sky Cyan
val IndicatorMA120 = Color(0xFFA78BFA)      // Soft Violet
val IndicatorBollinger = Color(0xFF818CF8)  // Indigo
val IndicatorRSI = Color(0xFFFB923C)        // Crisp Orange
val IndicatorMACD = Color(0xFF38BDF8)
val IndicatorSignal = Color(0xFFF06464)

// 4. Tiered Typography Ink Hierarchy (Crisp on Deep Navy)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFFA6B2C3)
val TextMuted = Color(0xFF7B8BA1)
val TextDim = Color(0xFF52627A)

val AccentGold = Color(0xFFF5B041)
val AccentGreen = Color(0xFF32C48D)
