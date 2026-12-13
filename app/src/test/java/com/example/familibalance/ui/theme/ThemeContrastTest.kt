package com.example.familibalance.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Страховка читаемости: каждая тема обязана проходить минимальные
 * требования WCAG по контрасту.
 *
 * Проверка чистая (только математика цвета), поэтому выполняется
 * обычным JVM-тестом без эмулятора. Порог 7:1 — AAA для обычного текста,
 * 4.5:1 — AA для вторичного текста и подписей на акцентных кнопках.
 */
class ThemeContrastTest {

    /** Минимум для основного текста (AAA). */
    private val primaryMin = 7f

    /** Минимум для вторичного текста и текста на акценте (AA). */
    private val secondaryMin = 4.5f

    /**
     * Минимум для рамки карточки относительно её фона.
     * Светлые темы намеренно используют пастельные рамки, поэтому порог
     * низкий — он ловит только полностью «слившиеся» границы.
     */
    private val borderMin = 1.35f

    @Test
    fun `all themes have unique ids`() {
        val ids = AllAppThemes.map { it.id }
        val duplicates = ids.groupBy { it }.filter { it.value.size > 1 }.keys
        assertTrue("Дубли id тем: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun `primary text is readable on background`() {
        AllAppThemes.forEach { theme ->
            val ratio = theme.backgroundTextContrast()
            assertTrue(
                "Тема ${theme.id}: основной текст на фоне ${format(ratio)} < $primaryMin",
                ratio >= primaryMin
            )
        }
    }

    @Test
    fun `primary text is readable on cards`() {
        AllAppThemes.forEach { theme ->
            val ratio = theme.primaryTextContrast()
            assertTrue(
                "Тема ${theme.id}: основной текст на карточке ${format(ratio)} < $primaryMin",
                ratio >= primaryMin
            )
        }
    }

    @Test
    fun `secondary text is readable on cards`() {
        AllAppThemes.forEach { theme ->
            val ratio = theme.secondaryTextContrast()
            assertTrue(
                "Тема ${theme.id}: вторичный текст на карточке ${format(ratio)} < $secondaryMin",
                ratio >= secondaryMin
            )
        }
    }

    @Test
    fun `secondary text is readable on background`() {
        AllAppThemes.forEach { theme ->
            val ratio = theme.secondaryBackgroundContrast()
            assertTrue(
                "Тема ${theme.id}: вторичный текст на фоне ${format(ratio)} < $secondaryMin",
                ratio >= secondaryMin
            )
        }
    }

    @Test
    fun `text on accent buttons is readable`() {
        AllAppThemes.forEach { theme ->
            val ratio = theme.accentTextContrast()
            assertTrue(
                "Тема ${theme.id}: текст на акценте ${format(ratio)} < $secondaryMin",
                ratio >= secondaryMin
            )
        }
    }

    @Test
    fun `card border is visible against card background`() {
        AllAppThemes.forEach { theme ->
            val ratio = contrastRatio(theme.cardBorder, theme.cardBackground)
            assertTrue(
                "Тема ${theme.id}: рамка карточки ${format(ratio)} < $borderMin (граница не видна)",
                ratio >= borderMin
            )
        }
    }

    @Test
    fun `pattern is visible but does not flood the screen`() {
        AllAppThemes.forEach { theme ->
            val alpha = theme.resolvedPatternAlpha
            // Узор должен читаться (>= 0.07) и не мешать карточкам (<= 0.14).
            assertTrue("Тема ${theme.id}: узор слишком бледный ($alpha)", alpha >= 0.07f)
            assertTrue("Тема ${theme.id}: узор слишком плотный ($alpha)", alpha <= 0.14f)
        }
    }

    @Test
    fun `corner scale stays within playable range`() {
        AllAppThemes.forEach { theme ->
            assertTrue(
                "Тема ${theme.id}: cornerScale ${theme.cornerScale} вне диапазона 0.35..1.4",
                theme.cornerScale in 0.35f..1.4f
            )
        }
    }

    private fun format(ratio: Float): String = "%.2f".format(ratio)
}
