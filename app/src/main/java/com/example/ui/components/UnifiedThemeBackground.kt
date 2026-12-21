package com.example.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Glacial Nordic background wrapper (Living Icelandic mist + Lissajous triangulation + 32-particle snow).
 */
@Composable
fun UnifiedThemeBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlacialNordicBackground(modifier = modifier, content = content)
}
