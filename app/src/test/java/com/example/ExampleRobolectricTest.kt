package com.example

import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppTokenPresets
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.ExpressivePalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic JVM verification of unified theme modes & app metadata (zero Robolectric network download).
 */
class ExampleRobolectricTest {

    @Test
    fun allThemeModesExposeValidLabelsAndPalettes() {
        assertEquals(3, AppThemeMode.entries.size)
        AppThemeMode.entries.forEach { mode ->
            ExpressivePaletteId.entries.forEach { palId ->
                val pal = ExpressivePalettes.of(mode, palId)
                val tokens = AppTokenPresets.forMode(mode, pal)
                assertTrue(tokens.themeName.isNotBlank())
                assertTrue(tokens.donutSlices.size >= 4)
            }
        }
    }
}
