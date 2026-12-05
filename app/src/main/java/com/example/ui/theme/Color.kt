package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// STOCKY x Orderflow — Architectural Execution Desk Palette
// Matte pitch-black canvas, carbon-teal structural wells, razor 1dp rules,
// and surgical Order Teal (#00E5B8) accent reserved strictly for signal.
// =========================================================================

// Canvas & Structural Surfaces
val ClayCanvas = Color(0xFF080A0A)            // Matte Pitch-Black Canvas
val ClayCanvasDeep = Color(0xFF050707)        // Bottom Dock & Deep Floor
val ClaySurface = Color(0xFF0E1313)           // Carbon-Teal Structural Desk Surface
val ClaySurfaceBright = Color(0xFF141C1B)     // Active Elevated Control / Row Highlight
val ClaySurfaceVariant = Color(0xFF101616)    // Secondary Desk Cell
val ClaySurfaceRecessed = Color(0xFF0A0E0E)   // Chart Well / Input / Metric Trench

// Structural Hairlines
val ClayOuterShadow = Color(0xFF020303)
val ClayInnerHighlight = Color(0xFF1E2928)
val ClayBorder = Color(0xFF1B2423)            // Razor 1dp Carbon-Teal Hairline

// Restraint Tints (low-saturation functional backing only)
val ClaySky = Color(0xFF0C1C20)
val ClayMint = Color(0xFF091E1B)
val ClayCoral = Color(0xFF221114)
val ClayButter = Color(0xFF1E190C)
val ClayLavender = Color(0xFF161624)

// Surgical Execution Accents (used sparingly for signal & decisions)
val BrandPrimary = Color(0xFF00E5B8)          // Order Teal — Primary Signal & Execution
val BrandPrimaryLight = Color(0xFF5CF2D6)
val BrandSecondary = Color(0xFF7DD3FC)        // Crisp Ice-Cyan Secondary Data Accent
val AccentGold = Color(0xFFEAB308)            // Restrained Amber Momentum / Favorite
val AccentGreen = Color(0xFF00E5B8)           // Alias for Order Teal Positive Accent

// Market Signal Colors
val NeonGreen = Color(0xFF00E5B8)             // Bullish / Long / Order Teal
val NeonRed = Color(0xFFFF4D5A)               // Bearish / Short / Precision Crimson
val NeonAmber = Color(0xFFEAB308)             // Momentum / Warning
val NeonCyan = Color(0xFF38BDF8)              // Secondary Technical Line
val NeonPurple = Color(0xFFA5B4FC)            // US Equity / Secondary Tag

// Pivot Badge & Dual Volume Bars
val PriceBadgeBg = Color(0xFF00E5B8)          // Surgical Order Teal Price Marker
val PriceBadgeInk = Color(0xFF041210)         // High-contrast dark ink on Teal marker
val ChartVolumeTotal = Color(0xFF00E5B8)      // Actual Volume Bar (Order Teal)
val ChartVolumeAvg = Color(0xFF293836)        // 20-Bar Baseline Volume (Muted Slate-Teal)

// Optical White & Cool Ash Typography Hierarchy
val TextPrimary = Color(0xFFFFFFFF)           // Pure Optical White — Prices & Headlines
val TextSecondary = Color(0xFF93A19F)         // Cool Ash — Secondary Data
val TextMuted = Color(0xFF5C6B69)             // Muted Slate — Micro Uppercase Labels
val TextDim = Color(0xFF3B4745)

// Stock Directional Aliases
val StockRed = Color(0xFFFF4D5A)
val StockBlue = Color(0xFF00E5B8)
val StockRiseBg = Color(0xFF091E1B)
val StockFallBg = Color(0xFF221114)

// Technical Indicator Colors (distinct, non-clashing on pitch black)
val IndicatorMA5 = Color(0xFF00E5B8)
val IndicatorMA20 = Color(0xFFEAB308)
val IndicatorMA60 = Color(0xFF7DD3FC)
val IndicatorBollinger = Color(0xFF475C59)
val IndicatorRSI = Color(0xFF38BDF8)
val IndicatorMACD = Color(0xFF00E5B8)
val IndicatorSignal = Color(0xFFFF4D5A)
