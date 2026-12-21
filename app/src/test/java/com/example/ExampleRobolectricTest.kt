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
    fun glacialNordicIsSoleThemeModeAndExposesValidPalettes() {
        assertEquals(listOf(AppThemeMode.GLACIAL_NORDIC), AppThemeMode.entries)
        ExpressivePaletteId.entries.forEach { palId ->
            val pal = ExpressivePalettes.of(AppThemeMode.GLACIAL_NORDIC, palId)
            val tokens = AppTokenPresets.forMode(AppThemeMode.GLACIAL_NORDIC, pal)
            assertEquals("GLACIAL_NORDIC", tokens.themeName)
            assertTrue(tokens.donutSlices.size >= 4)
        }
    }
}
