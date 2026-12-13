package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Цветовая математика состояния `LOCKED`: обесцвечивание и приглушение.
 *
 * Ключевое требование — закрытый персонаж остаётся узнаваемым:
 * порядок тонов «блик светлее базы, база светлее тени» не должен
 * переворачиваться, иначе глина превращается в серое пятно.
 */
class ClayDesaturationTest {

    private val base = Color(0xFF66BB6A)

    private fun assertColorEquals(expected: Color, actual: Color, delta: Float = 0.002f) {
        assertEquals("red", expected.red, actual.red, delta)
        assertEquals("green", expected.green, actual.green, delta)
        assertEquals("blue", expected.blue, actual.blue, delta)
        assertEquals("alpha", expected.alpha, actual.alpha, delta)
    }

    @Test
    fun `zero amount keeps the colour untouched`() {
        assertEquals(base, desaturate(base, 0f))
    }

    @Test
    fun `full desaturation produces a grey of the same luminance`() {
        val grey = desaturate(base, 1f)
        assertEquals(grey.red, grey.green, 0.0001f)
        assertEquals(grey.green, grey.blue, 0.0001f)
        assertEquals(
            perceivedLuminance(base),
            perceivedLuminance(grey),
            0.002f
        )
    }

    @Test
    fun `amount is clamped to 0-1`() {
        assertColorEquals(desaturate(base, 1f), desaturate(base, 4f))
        assertEquals(base, desaturate(base, -3f))
    }

    @Test
    fun `alpha survives desaturation`() {
        val translucent = base.copy(alpha = 0.4f)
        assertEquals(0.4f, desaturate(translucent, 0.7f).alpha, 0.0001f)
    }

    @Test
    fun `brightness scales channels within srgb`() {
        val dimmed = withBrightness(base, 0.5f)
        // Допуск 1/255: Color квантует каналы в 8 бит.
        assertEquals(base.red * 0.5f, dimmed.red, 0.005f)
        assertEquals(base.green * 0.5f, dimmed.green, 0.005f)
        assertEquals(base.blue * 0.5f, dimmed.blue, 0.005f)
        assertEquals(base.alpha, dimmed.alpha, 0.005f)
    }

    @Test
    fun `brightness never overflows the channel`() {
        val bright = withBrightness(base, 4f)
        assertTrue(bright.red <= 1f && bright.green <= 1f && bright.blue <= 1f)
    }

    @Test
    fun `desaturated clay keeps light - base - dark order`() {
        val shade = clayShade(base)
        val muted = shade.desaturated(0.55f)
        assertTrue(
            "блик должен остаться светлее базы",
            perceivedLuminance(muted.light) > perceivedLuminance(muted.base)
        )
        assertTrue(
            "тень должна остаться темнее базы",
            perceivedLuminance(muted.dark) < perceivedLuminance(muted.base)
        )
    }
}
