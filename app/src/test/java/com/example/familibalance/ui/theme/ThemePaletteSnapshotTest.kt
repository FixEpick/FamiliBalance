package com.example.familibalance.ui.theme

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Снимок палитр: точные цвета каждой темы.
 *
 * Заменяет скриншот-тест там, где он был бы избыточен: любое случайное
 * изменение цвета (правка «на глаз», неудачный merge) падает здесь
 * с понятным сообщением, а не ловится глазами на устройстве.
 *
 * Меняя палитру осознанно — обновите ожидаемое значение в этом файле.
 */
class ThemePaletteSnapshotTest {

    private data class Expected(
        val id: String,
        val background: Long,
        val backgroundGradientEnd: Long,
        val cardBackground: Long,
        val cardBorder: Long,
        val primaryText: Long,
        val secondaryText: Long,
        val accent: Long,
        val accentSecondary: Long,
        val onAccentText: Long
    )

    private val expected = listOf(
        Expected(
            id = "COSMIC_BLUE",
            background = 0xFF0B0F19,
            backgroundGradientEnd = 0xFF161D36,
            cardBackground = 0xFF131B33,
            cardBorder = 0xFF2A3A5F,
            primaryText = 0xFFF1F5F9,
            secondaryText = 0xFF94A3B8,
            accent = 0xFF38BDF8,
            accentSecondary = 0xFF818CF8,
            onAccentText = 0xFF090D16
        ),
        Expected(
            id = "CYBER_NEON",
            background = 0xFF090D16,
            backgroundGradientEnd = 0xFF131B2E,
            cardBackground = 0xFF101828,
            cardBorder = 0xFF1E3A4A,
            primaryText = 0xFFE2E8F0,
            secondaryText = 0xFF7DD3FC,
            accent = 0xFF00F5D4,
            accentSecondary = 0xFFFF2E93,
            onAccentText = 0xFF090D16
        ),
        Expected(
            id = "GALAXY_SUNSET",
            background = 0xFF1A0B2E,
            backgroundGradientEnd = 0xFF2E1042,
            cardBackground = 0xD926123D,
            cardBorder = 0xFF7E22CE,
            primaryText = 0xFFFAF5FF,
            secondaryText = 0xFFD8B4FE,
            accent = 0xFFF43F5E,
            accentSecondary = 0xFFA855F7,
            onAccentText = 0xFF1A0B2E
        ),
        Expected(
            id = "GOLDEN_DRAGON",
            background = 0xFF18120B,
            backgroundGradientEnd = 0xFF291D10,
            cardBackground = 0xD9241A10,
            cardBorder = 0xFF78350F,
            primaryText = 0xFFFFFBEB,
            secondaryText = 0xFFD6C7B2,
            accent = 0xFFF59E0B,
            accentSecondary = 0xFFEF4444,
            onAccentText = 0xFF18120B
        ),
        Expected(
            id = "CLOUD_LIGHT",
            background = 0xFFEFF6FF,
            backgroundGradientEnd = 0xFFDBEAFE,
            cardBackground = 0xFFFFFFFF,
            cardBorder = 0xFFBFDBFE,
            primaryText = 0xFF0F172A,
            secondaryText = 0xFF475569,
            accent = 0xFF2563EB,
            accentSecondary = 0xFF7DD3FC,
            onAccentText = 0xFFFFFFFF
        ),
        Expected(
            id = "PIXEL_CRAFT",
            background = 0xFFECFDF5,
            backgroundGradientEnd = 0xFFD1FAE5,
            cardBackground = 0xFFF5FEF9,
            cardBorder = 0xFF6EE7B7,
            primaryText = 0xFF064E3B,
            secondaryText = 0xFF047857,
            accent = 0xFF10B981,
            accentSecondary = 0xFF06B6D4,
            onAccentText = 0xFF052E22
        ),
        Expected(
            id = "BUBBLE_GUM",
            background = 0xFFFDF2F8,
            backgroundGradientEnd = 0xFFFCE7F3,
            cardBackground = 0xFFFFF7FB,
            cardBorder = 0xFFF9A8D4,
            primaryText = 0xFF500724,
            secondaryText = 0xFF831843,
            accent = 0xFFEC4899,
            accentSecondary = 0xFFA855F7,
            onAccentText = 0xFF2A0011
        ),
        Expected(
            id = "SUNNY_CITRUS",
            background = 0xFFFFFBEB,
            backgroundGradientEnd = 0xFFFEF3C7,
            cardBackground = 0xFFFFFDF2,
            cardBorder = 0xFFFCD34D,
            primaryText = 0xFF451A03,
            secondaryText = 0xFF78350F,
            accent = 0xFFEA580C,
            accentSecondary = 0xFFFACC15,
            onAccentText = 0xFF2A0F02
        )
    )

    @Test
    fun `theme set matches the snapshot`() {
        assertEquals(
            "Набор тем изменился: обновите снимок, если это осознанно",
            expected.map { it.id },
            AllAppThemes.map { it.id }
        )
    }

    @Test
    fun `every theme keeps its exact palette`() {
        expected.forEach { exp ->
            val theme = getThemeById(exp.id)
            assertEquals("${exp.id}: background", hex(exp.background), theme.background.toArgb())
            assertEquals(
                "${exp.id}: backgroundGradientEnd",
                hex(exp.backgroundGradientEnd),
                theme.backgroundGradientEnd.toArgb()
            )
            assertEquals(
                "${exp.id}: cardBackground",
                hex(exp.cardBackground),
                theme.cardBackground.toArgb()
            )
            assertEquals("${exp.id}: cardBorder", hex(exp.cardBorder), theme.cardBorder.toArgb())
            assertEquals("${exp.id}: primaryText", hex(exp.primaryText), theme.primaryText.toArgb())
            assertEquals(
                "${exp.id}: secondaryText",
                hex(exp.secondaryText),
                theme.secondaryText.toArgb()
            )
            assertEquals("${exp.id}: accent", hex(exp.accent), theme.accent.toArgb())
            assertEquals(
                "${exp.id}: accentSecondary",
                hex(exp.accentSecondary),
                theme.accentSecondary.toArgb()
            )
            assertEquals(
                "${exp.id}: onAccentText",
                hex(exp.onAccentText),
                theme.onAccentText.toArgb()
            )
        }
    }

    @Test
    fun `light themes do not share the same card colour`() {
        // Раньше все светлые темы были с чисто белыми карточками.
        val light = AllAppThemes.filter { !it.isDark }
        assertTrue("Светлых тем слишком мало для проверки", light.size >= 2)
        assertEquals(
            "Карточки светлых тем должны отличаться хотя бы у части тем",
            true,
            light.map { it.cardBackground.toArgb() }.toSet().size > 1
        )
    }

    @Test
    fun `secondary accent differs from the primary one`() {
        AllAppThemes.forEach { theme ->
            assertNotEquals(
                "${theme.id}: accentSecondary совпадает с accent — тема снова монохромна",
                theme.accent.toArgb(),
                theme.accentSecondary.toArgb()
            )
        }
    }

    private fun hex(value: Long): Int = value.toInt()
}
