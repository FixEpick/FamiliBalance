package com.example.familibalance.ui.auth

import com.example.familibalance.viewmodel.AuthUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тесты клиентской валидации форм авторизации:
 * формат email, обязательность полей и минимальная длина пароля при регистрации.
 */
class RegisterFormHelpersTest {

    @Test
    fun `isValidEmail accepts normal addresses`() {
        assertTrue(isValidEmail("parent@example.com"))
        assertTrue(isValidEmail("a.b+tag@sub.example.co"))
        assertTrue(isValidEmail("  parent@example.com  "))
    }

    @Test
    fun `isValidEmail rejects blank and malformed addresses`() {
        assertFalse(isValidEmail(""))
        assertFalse(isValidEmail("   "))
        assertFalse(isValidEmail("parent"))
        assertFalse(isValidEmail("parent@"))
        assertFalse(isValidEmail("@example.com"))
        assertFalse(isValidEmail("parent@example"))
        assertFalse(isValidEmail("parent @example.com"))
        assertFalse(isValidEmail("parent@exa mple.com"))
    }

    @Test
    fun `player form is valid only with nickname pin and parent email`() {
        val valid = AuthUiState(
            nickname = "Hero",
            pin = "1234",
            parentEmail = "parent@example.com"
        )
        assertTrue(isPlayerFormValid(valid))

        assertFalse(isPlayerFormValid(valid.copy(nickname = " ")))
        assertFalse(isPlayerFormValid(valid.copy(pin = "123")))
        assertFalse(isPlayerFormValid(valid.copy(parentEmail = "")))
        assertFalse(isPlayerFormValid(valid.copy(parentEmail = "parent@example")))
        assertFalse(isPlayerFormValid(valid.copy(isLoading = true)))
    }

    @Test
    fun `parent login requires valid email and non blank password`() {
        val state = AuthUiState(
            email = "parent@example.com",
            password = "secret",
            isParentRegisterMode = false
        )
        assertTrue(isParentFormEnabled(state))

        assertFalse(isParentFormEnabled(state.copy(email = "")))
        assertFalse(isParentFormEnabled(state.copy(email = "parent@example")))
        assertFalse(isParentFormEnabled(state.copy(password = "")))
        assertFalse(isParentFormEnabled(state.copy(isLoading = true)))
    }

    @Test
    fun `parent registration requires password at least six chars`() {
        val base = AuthUiState(
            email = "parent@example.com",
            password = "12345",
            isParentRegisterMode = true
        )
        assertFalse(isParentFormEnabled(base))
        assertTrue(isParentFormEnabled(base.copy(password = "123456")))
    }

    @Test
    fun `parent login allows existing short password`() {
        val state = AuthUiState(
            email = "parent@example.com",
            password = "12345",
            isParentRegisterMode = false
        )
        assertTrue(isParentFormEnabled(state))
    }
}
