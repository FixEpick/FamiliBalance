package com.example.familibalance.ui.auth

import com.example.familibalance.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Понятные ошибки полей форм авторизации. */
class AuthValidatorsTest {

    @Test
    fun `email error distinguishes empty and malformed values`() {
        assertEquals(R.string.auth_err_email, emailFieldError(""))
        assertEquals(R.string.auth_err_email_invalid, emailFieldError("parent@example"))
        assertNull(emailFieldError("parent@example.com"))
    }

    @Test
    fun `nickname is required`() {
        assertEquals(R.string.auth_err_nickname, nicknameFieldError(" "))
        assertNull(nicknameFieldError("Hero"))
    }

    @Test
    fun `player name is required`() {
        assertEquals(R.string.auth_err_name_required, playerNameFieldError(""))
        assertNull(playerNameFieldError("Masha"))
    }

    @Test
    fun `pin must contain exactly four digits`() {
        assertEquals(R.string.auth_err_pin_required, pinFieldError(""))
        assertEquals(R.string.auth_err_pin, pinFieldError("123"))
        assertNull(pinFieldError("1234"))
    }

    @Test
    fun `player login form is invalid while any field is empty`() {
        // Регрессия: пустая форма считалась валидной, потому что ошибки полей
        // скрывались до первого касания — кнопка «Войти» оставалась активной
        // и сервер отвечал «Неверный email, никнейм или PIN-код».
        assertFalse(isPlayerLoginFormValid("", "", ""))
        assertFalse(isPlayerLoginFormValid("parent@example.com", "", ""))
        assertFalse(isPlayerLoginFormValid("parent@example.com", "Masha", ""))
        assertFalse(isPlayerLoginFormValid("parent@example.com", "Masha", "123"))
        assertFalse(isPlayerLoginFormValid("parent@example", "Masha", "1234"))
        assertTrue(isPlayerLoginFormValid("parent@example.com", "Masha", "1234"))
    }

    @Test
    fun `player login form ignores blank name but trims email`() {
        assertFalse(isPlayerLoginFormValid("parent@example.com", "   ", "1234"))
        assertTrue(isPlayerLoginFormValid(" parent@example.com ", "Masha", "1234"))
    }

    @Test
    fun `parent password length is checked only on registration`() {
        assertEquals(R.string.auth_err_password_required, passwordFieldError("", isRegisterMode = true))
        assertEquals(
            R.string.reset_password_short,
            passwordFieldError("12345", isRegisterMode = true)
        )
        assertNull(passwordFieldError("12345", isRegisterMode = false))
        assertNull(passwordFieldError("123456", isRegisterMode = true))
    }

    @Test
    fun `password confirmation must match`() {
        assertEquals(
            R.string.auth_err_password_confirm_required,
            passwordConfirmFieldError("123456", "")
        )
        assertEquals(
            R.string.reset_password_mismatch,
            passwordConfirmFieldError("123456", "123457")
        )
        assertNull(passwordConfirmFieldError("123456", "123456"))
    }
}
