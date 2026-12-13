package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Правила детализации и мимики «глиняных» аватаров.
 *
 * Это чистая логика стиля (пороги, коэффициенты), поэтому она покрыта
 * JVM-тестами: именно от неё зависит, превратятся ли усы и складки ткани
 * в «кашу» на иконке 24 dp и появится ли улыбка у выбранного персонажа.
 */
class ClayAvatarStyleTest {

    private val outline = Color(0xFF090D16)

    @Test
    fun `default style is neutral and fully detailed`() {
        val style = ClayAvatarStyle(outline)
        assertEquals(ClayAvatarExpression.NEUTRAL, style.expression)
        assertEquals(1f, style.detail, 0.0001f)
        assertTrue(style.showFineDetails)
        assertTrue(style.showTactileDetails)
    }

    @Test
    fun `tiny icon hides fine and tactile details`() {
        val style = ClayAvatarStyle(outline, detail = 0f)
        assertFalse(style.showFineDetails)
        assertFalse(style.showTactileDetails)
    }

    @Test
    fun `medium size keeps fine details but hides texture`() {
        // 48 dp (detail ≈ 0.39): усы уже нет, но и складок ткани быть не должно.
        val style = ClayAvatarStyle(outline, detail = 0.5f)
        assertTrue(style.showFineDetails)
        assertFalse(style.showTactileDetails)
    }

    @Test
    fun `tactile details start at large previews`() {
        assertFalse(ClayAvatarStyle(outline, detail = 0.79f).showTactileDetails)
        assertTrue(ClayAvatarStyle(outline, detail = 0.80f).showTactileDetails)
    }

    @Test
    fun `gloss boost grows as the icon shrinks`() {
        val tiny = ClayAvatarStyle(outline, detail = 0f).glossBoost
        val large = ClayAvatarStyle(outline, detail = 1f).glossBoost
        assertEquals(1f, large, 0.0001f)
        assertTrue("на мелком размере блик должен усиливаться", tiny > large)
    }

    @Test
    fun `only happy expression widens the smile`() {
        assertEquals(1f, ClayAvatarStyle(outline, expression = ClayAvatarExpression.NEUTRAL).smileWiden, 0.0001f)
        assertEquals(1f, ClayAvatarStyle(outline, expression = ClayAvatarExpression.EXCITED).smileWiden, 0.0001f)
        assertTrue(ClayAvatarStyle(outline, expression = ClayAvatarExpression.HAPPY).smileWiden > 1f)
    }

    @Test
    fun `thin scales the contour width`() {
        val style = ClayAvatarStyle(outline, strokeWidth = 1.8f)
        assertEquals(0.9f, style.thin(0.5f), 0.0001f)
        assertEquals(1.8f, style.thin(1f), 0.0001f)
    }
}
