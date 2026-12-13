package com.example.familibalance.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Правила учёта системной настройки «Убрать анимации».
 *
 * Проверяем именно чистые функции без Compose-рантайма: от них зависит,
 * покажет ли приложение анимацию или сразу конечное состояние.
 */
class MotionPreferencesTest {

    @Test
    fun `animator scale 0 disables motion`() {
        assertTrue(isReducedMotion(0f))
    }

    @Test
    fun `animator scale 1 keeps motion`() {
        assertFalse(isReducedMotion(1f))
    }

    @Test
    fun `partial animator scale keeps motion`() {
        // Пользователь выставил «0.5x» — движение остаётся, просто быстрее.
        assertFalse(isReducedMotion(0.5f))
    }

    @Test
    fun `motion millis is zero when reduced`() {
        assertEquals(0, motionMillis(320, reducedMotion = true))
    }

    @Test
    fun `motion millis keeps base value when not reduced`() {
        assertEquals(320, motionMillis(320, reducedMotion = false))
    }

    @Test
    fun `motion amplitude is zero when reduced`() {
        assertEquals(0f, motionAmplitude(9f, reducedMotion = true), 0.0001f)
    }

    @Test
    fun `motion amplitude keeps base value when not reduced`() {
        assertEquals(9f, motionAmplitude(9f, reducedMotion = false), 0.0001f)
    }
}
