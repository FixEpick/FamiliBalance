package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit-тесты цветовой математики «глиняных» аватаров.
 *
 * Проверяем инварианты, на которых держится весь объём:
 * свет всегда светлее базы, тень — темнее, значения не выходят за sRGB,
 * а крайние точки смешивания совпадают с исходными цветами.
 */
class ClayPaletteTest {

    private val base = Color(0xFF66BB6A)

    private fun assertColorEquals(expected: Color, actual: Color, delta: Float = 0.001f) {
        assertEquals("red", expected.red, actual.red, delta)
        assertEquals("green", expected.green, actual.green, delta)
        assertEquals("blue", expected.blue, actual.blue, delta)
        assertEquals("alpha", expected.alpha, actual.alpha, delta)
    }

    // ---------- blendColor ----------

    @Test
    fun `blendColor returns endpoints`() {
        assertEquals(base, blendColor(base, Color.White, 0f))
        assertColorEquals(Color.White, blendColor(base, Color.White, 1f))
    }

    @Test
    fun `blendColor clamps fraction outside 0-1`() {
        assertEquals(base, blendColor(base, Color.White, -2f))
        assertColorEquals(Color.White, blendColor(base, Color.White, 3f))
    }

    // ---------- lighten / darken / shade ----------

    @Test
    fun `lighten makes tone brighter and darken darker`() {
        assertTrue(perceivedLuminance(lightenColor(base, 0.30f)) > perceivedLuminance(base))
        assertTrue(perceivedLuminance(darkenColor(base, 0.30f)) < perceivedLuminance(base))
    }

    @Test
    fun `white cannot be lightened further`() {
        assertColorEquals(Color.White, lightenColor(Color.White, 0.5f))
    }

    @Test
    fun `shadeColor sign picks direction`() {
        assertColorEquals(lightenColor(base, 0.25f), shadeColor(base, 0.25f))
        assertColorEquals(darkenColor(base, 0.25f), shadeColor(base, -0.25f))
    }

    @Test
    fun `shadeColor never leaves srgb range`() {
        listOf(-3f, -1f, -0.5f, 0f, 0.5f, 1f, 3f).forEach { amount ->
            val shaded = shadeColor(base, amount)
            assertTrue(
                "каналы должны остаться в 0..1 при amount=$amount",
                shaded.red in 0f..1f && shaded.green in 0f..1f && shaded.blue in 0f..1f
            )
        }
    }

    // ---------- clayShade ----------

    @Test
    fun `clayShade orders light base and dark tones`() {
        val shade = clayShade(base)
        assertEquals(base, shade.base)
        assertTrue(perceivedLuminance(shade.light) > perceivedLuminance(shade.base))
        assertTrue(perceivedLuminance(shade.dark) < perceivedLuminance(shade.base))
    }

    @Test
    fun `clayShade keeps colors opaque`() {
        val shade = clayShade(base)
        listOf(shade.light, shade.base, shade.dark).forEach { color ->
            assertEquals("глина не должна становиться прозрачной", 1f, color.alpha, 0.0001f)
        }
    }

    @Test
    fun `clayShade respects custom amounts`() {
        val soft = clayShade(base, lightAmount = 0.1f, darkAmount = 0.1f)
        val hard = clayShade(base, lightAmount = 0.6f, darkAmount = 0.6f)
        assertTrue(perceivedLuminance(hard.light) > perceivedLuminance(soft.light))
        assertTrue(perceivedLuminance(hard.dark) < perceivedLuminance(soft.dark))
    }
}
