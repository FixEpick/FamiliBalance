package com.example.familibalance.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Контраст тем и тема по умолчанию. */
class ThemeShopLogicTest {

    @Test
    fun `contrast ratio of black and white is max`() {
        assertEquals(21f, contrastRatio(Color.White, Color.Black), 0.1f)
        assertEquals(1f, contrastRatio(Color.White, Color.White), 0.01f)
    }

    @Test
    fun `default theme exists and is free`() {
        val default = defaultAppTheme()
        assertEquals(DEFAULT_THEME_ID, default.id)
        assertTrue(default.unlockRule is ThemeUnlockRule.Free)
        assertTrue(DEFAULT_THEME_ID in DefaultUnlockedThemeIds)
        assertTrue(isDefaultTheme(DEFAULT_THEME_ID))
        assertFalse(isDefaultTheme("CLOUD_LIGHT"))
    }

    @Test
    fun `primary text is readable on every theme card`() {
        AllAppThemes.forEach { theme ->
            assertTrue(
                "${theme.id}: primary contrast ${theme.primaryTextContrast()}",
                theme.primaryTextContrast() >= 4.5f
            )
        }
    }

    @Test
    fun `primary text is readable on every theme background`() {
        AllAppThemes.forEach { theme ->
            assertTrue(
                "${theme.id}: background contrast ${theme.backgroundTextContrast()}",
                theme.backgroundTextContrast() >= 4.5f
            )
        }
    }

    @Test
    fun `secondary text stays legible on cards`() {
        AllAppThemes.forEach { theme ->
            assertTrue(
                "${theme.id}: secondary contrast ${theme.secondaryTextContrast()}",
                theme.secondaryTextContrast() >= 3.0f
            )
        }
    }

    @Test
    fun `secondary text stays legible on backgrounds`() {
        AllAppThemes.forEach { theme ->
            assertTrue(
                "${theme.id}: secondary background contrast ${theme.secondaryBackgroundContrast()}",
                theme.secondaryBackgroundContrast() >= 3.0f
            )
        }
    }

    @Test
    fun `accent button text passes WCAG AA`() {
        AllAppThemes.forEach { theme ->
            assertTrue(
                "${theme.id}: accent contrast ${theme.accentTextContrast()}",
                theme.accentTextContrast() >= 4.5f
            )
        }
    }
}
