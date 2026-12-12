package com.example

import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ExpressivePaletteId
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic JVM verification of palette display titles across all theme modes.
 */
class GreetingScreenshotTest {

    @Test
    fun allPaletteLabelsAreNonBlankAcrossThemes() {
        AppThemeMode.entries.forEach { mode ->
            ExpressivePaletteId.entries.forEach { pal ->
                assertTrue(pal.labelFor(mode).isNotBlank())
                assertTrue(pal.titleFor(mode).isNotBlank())
            }
        }
    }
}
