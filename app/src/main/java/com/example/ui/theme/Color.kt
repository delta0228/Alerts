package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// 1. Claymorphism Pastel Canvas & Tactile Surfaces
val ClayCanvas = Color(0xFFEAF0F8)
val ClayCanvasDeep = Color(0xFFE0E8F3)
val ClaySurface = Color(0xFFF6F9FF)
val ClaySurfaceBright = Color(0xFFFFFFFF)
val ClaySurfaceVariant = Color(0xFFEDF2FA)
val ClaySurfaceRecessed = Color(0xFFDDE6F2)

// Clay 3D Shadows & Specular Highlights
val ClayOuterShadow = Color(0xFFB3C3D9)
val ClayOuterHighlight = Color(0xFFFFFFFF)
val ClayInnerHighlight = Color(0xFFFFFFFF)
val ClayInnerShade = Color(0xFFCBD7E8)
val ClayBorder = Color(0xFFD6E0EE)

// Pastel Clay Accent Cards
val ClayMint = Color(0xFFDCF8EE)
val ClayCoral = Color(0xFFFFE5EC)
val ClaySky = Color(0xFFDFEEFF)
val ClayLavender = Color(0xFFEDE8FF)
val ClayButter = Color(0xFFFFF3DA)

// 2. Legacy Surface Tokens Remapped for Claymorphism Contrast
val DarkOledBackground = ClayCanvas
val DarkBackground = ClayCanvas
val DarkSurface = ClaySurface
val DarkSurfaceVariant = ClaySurfaceVariant
val DarkSurfaceHighlight = ClaySurfaceRecessed
val DarkBorder = ClayBorder

// 3. Vibrant Tactile Clay Point Accents (High Contrast on Pastel Clay)
val NeonGreen = Color(0xFF059669) // Rich Mint Emerald (Buy / Bull / Pass)
val NeonRed = Color(0xFFE11D48)   // Coral Rose Red (Sell / Bear / Alert)
val NeonCyan = Color(0xFF2563EB)  // Vivid Clay Royal-Sky Blue (Primary Action)
val NeonAmber = Color(0xFFD97706) // Warm Honey Amber (Highlight / Star)
val NeonPurple = Color(0xFF7C3AED)// Soft Electric Violet (Strategy / Projection)

val BrandPrimary = Color(0xFF2563EB)
val BrandPrimaryLight = Color(0xFF3B82F6)
val BrandSecondary = Color(0xFF7C3AED)

// Financial Up/Down Colors (Korean & Global high-contrast on light clay)
val StockRed = Color(0xFFE11D48)
val StockBlue = Color(0xFF2563EB)
val StockNeutral = Color(0xFF64748B)

val CandleBullGreen = Color(0xFFE11D48)
val CandleBearRed = Color(0xFF2563EB)

// Indicator Colors (Tuned for Pastel Clay Chart Well)
val IndicatorMA5 = Color(0xFFD97706)      // Warm Amber
val IndicatorMA20 = Color(0xFFDB2777)     // Rose Pink
val IndicatorMA60 = Color(0xFF0284C7)     // Ocean Blue
val IndicatorMA120 = Color(0xFF7C3AED)    // Violet
val IndicatorBollinger = Color(0xFF6D28D9)// Deep Violet
val IndicatorRSI = Color(0xFFEA580C)      // Vivid Orange
val IndicatorMACD = Color(0xFF0284C7)
val IndicatorSignal = Color(0xFFE11D48)

// 4. Tiered Typography Text Colors (Crisp Ink on Pastel Clay)
val TextPrimary = Color(0xFF162033)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF64748B)
val TextDim = Color(0xFF94A3B8)

val AccentGold = Color(0xFFD97706)
val AccentGreen = Color(0xFF059669)
