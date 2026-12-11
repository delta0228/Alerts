package com.example

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GreetingScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun unified_theme_renders_stocky_header() {
        composeTestRule.setContent {
            MyApplicationTheme(themeMode = AppThemeMode.GLACIAL_NORDIC) {
                Text("STOCKY")
            }
        }
        composeTestRule.onNodeWithText("STOCKY").assertIsDisplayed()
    }
}
