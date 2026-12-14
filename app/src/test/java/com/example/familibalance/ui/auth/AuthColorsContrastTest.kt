package com.example.familibalance.ui.auth

import androidx.compose.ui.graphics.Color
import com.example.familibalance.ui.theme.AuthErrorText
import com.example.familibalance.ui.theme.AuthHintText
import com.example.familibalance.ui.theme.contrastRatio
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Читаемость ошибок и подсказок на тёмной панели форм входа/регистрации.
 *
 * Регрессия: раньше сообщения валидации были 11 sp тёмно-красного цвета
 * (`#EF4444`) и терялись на фоне `#0F172A`. Теперь цвета вынесены
 * в токены [AuthErrorText]/[AuthHintText] — тест не даёт их «притушить»
 * обратно ниже порога WCAG AA (4.5:1).
 */
class AuthColorsContrastTest {

    /** База панели форм (AuthPanelBg = #0F172A с альфой 0.85 поверх тёмного фона). */
    private val panel = Color(0xFF0F172A)

    /** Порог WCAG AA для обычного текста. */
    private val aaMin = 4.5f

    /** Порог WCAG AAA — к нему стремимся для мелких подписей. */
    private val aaaMin = 7f

    @Test
    fun `error text is readable on the auth panel`() {
        val ratio = contrastRatio(AuthErrorText, panel)
        assertTrue(
            "Текст ошибки на панели: ${"%.2f".format(ratio)} < $aaMin",
            ratio >= aaMin
        )
    }

    @Test
    fun `error text reaches AAA contrast on the auth panel`() {
        val ratio = contrastRatio(AuthErrorText, panel)
        assertTrue(
            "Текст ошибки на панели: ${"%.2f".format(ratio)} < $aaaMin",
            ratio >= aaaMin
        )
    }

    @Test
    fun `hint text is readable on the auth panel`() {
        val ratio = contrastRatio(AuthHintText, panel)
        assertTrue(
            "Подсказка под полем: ${"%.2f".format(ratio)} < $aaMin",
            ratio >= aaMin
        )
    }

    @Test
    fun `error and hint colors are distinguishable from each other`() {
        // Ошибка и подсказка не должны сливаться в один оттенок: иначе
        // пользователь не отличает «что не так» от «как правильно».
        val ratio = contrastRatio(AuthErrorText, AuthHintText)
        assertTrue(
            "Ошибка и подсказка слишком близки по яркости: ${"%.2f".format(ratio)}",
            ratio >= 1.15f
        )
    }
}
