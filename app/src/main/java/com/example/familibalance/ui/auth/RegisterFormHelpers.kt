package com.example.familibalance.ui.auth

import com.example.familibalance.viewmodel.AuthUiState

/**
 * Простая проверка формата email для UI-валидации.
 * Без Android-зависимостей, чтобы helper можно было покрыть обычными JVM-тестами.
 */
private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

fun isValidEmail(value: String): Boolean = EMAIL_REGEX.matches(value.trim())

/** Валидация формы «Новый игрок»: никнейм, PIN ровно 4 цифры и корректный email родителя. */
fun isPlayerFormValid(state: AuthUiState): Boolean =
    !state.isLoading &&
        state.nickname.isNotBlank() &&
        state.pin.length == 4 &&
        isValidEmail(state.parentEmail)

/**
 * Валидация формы родителя: корректный email и непустой пароль.
 * При регистрации дополнительно требуем пароль не короче 6 символов
 * (ограничение Supabase Auth); при входе длину не проверяем,
 * чтобы не блокировать существующие аккаунты.
 */
fun isParentFormEnabled(state: AuthUiState): Boolean =
    !state.isLoading &&
        isValidEmail(state.email) &&
        state.password.isNotBlank() &&
        (!state.isParentRegisterMode || state.password.length >= 6)
