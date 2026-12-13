package com.example.familibalance.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Hero-карточка баланса: текст должен читаться на всём градиенте.
 *
 * Раньше градиент строился как `accent → backgroundGradientEnd`. В светлых
 * темах конец градиента почти белый (`#DBEAFE`, `#FEF3C7`, `#D1FAE5`),
 * поэтому белый текст на правой половине карточки был нечитаем.
 */
class HeroGradientContrastTest {

    /** Наименьший контраст выбранного цвета текста по всему градиенту. */
    private fun textContrast(theme: AppThemeConfig): Float {
        val text = theme.heroTextColor()
        return theme.heroGradientColors().minOf { contrastRatio(text, it) }
    }

    @Test
    fun `light theme hero keeps text readable`() {
        AllAppThemes.filter { !it.isDark }.forEach { theme ->
            val contrast = textContrast(theme)
            assertTrue(
                "${theme.id}: контраст текста на hero-градиенте $contrast",
                contrast >= 4.5f
            )
        }
    }

    @Test
    fun `light theme hero never ends in a near white background`() {
        AllAppThemes.filter { !it.isDark }.forEach { theme ->
            val end = theme.heroGradientColors().last()
            assertTrue(
                "${theme.id}: конец hero-градиента слишком близок к фону темы",
                contrastRatio(end, theme.backgroundGradientEnd) > 1.15f
            )
        }
    }

    @Test
    fun `dark theme hero keeps the previous gradient`() {
        // Тёмные темы не переделываем: акцент → фон темы, как было.
        AllAppThemes.filter { it.isDark }.forEach { theme ->
            assertEquals(
                "${theme.id}: градиент тёмной темы не должен меняться",
                listOf(theme.accent, theme.backgroundGradientEnd),
                theme.heroGradientColors()
            )
        }
    }

    @Test
    fun `hero gradient starts with the theme accent`() {
        AllAppThemes.forEach { theme ->
            assertEquals(
                "${theme.id}: градиент должен начинаться с акцента темы",
                theme.accent,
                theme.heroGradientColors().first()
            )
        }
    }

    @Test
    fun `hero text color always contrasts with the accent`() {
        AllAppThemes.forEach { theme ->
            val text = theme.heroTextColor()
            val contrast = contrastRatio(text, theme.accent)
            assertTrue(
                "${theme.id}: контраст текста на акценте $contrast",
                contrast >= 2f
            )
        }
    }
}
