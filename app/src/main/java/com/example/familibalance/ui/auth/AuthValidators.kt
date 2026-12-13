package com.example.familibalance.ui.auth

import androidx.annotation.StringRes
import com.example.familibalance.R

/**
 * Валидаторы полей форм авторизации.
 *
 * Каждая функция возвращает ресурс понятного сообщения об ошибке
 * или null, если поле валидно. Чистые функции без Android-зависимостей —
 * покрываются обычными JVM-тестами.
 */

/** Ошибка поля email: пустое значение или неверный формат. */
@StringRes
fun emailFieldError(value: String): Int? = when {
    value.isBlank() -> R.string.auth_err_email
    !isValidEmail(value) -> R.string.auth_err_email_invalid
    else -> null
}

/** Ошибка поля никнейма игрока. */
@StringRes
fun nicknameFieldError(value: String): Int? =
    if (value.isBlank()) R.string.auth_err_nickname else null

/** Ошибка поля имени при входе ребёнка. */
@StringRes
fun playerNameFieldError(value: String): Int? =
    if (value.isBlank()) R.string.auth_err_name_required else null

/** Ошибка PIN-кода: пусто или не ровно 4 цифры. */
@StringRes
fun pinFieldError(value: String): Int? = when {
    value.isBlank() -> R.string.auth_err_pin_required
    value.length != 4 -> R.string.auth_err_pin
    else -> null
}

/**
 * Валидность формы входа ребёнка целиком (email родителя + имя + PIN).
 *
 * Считать её нужно именно по сырым значениям полей, а не по результатам
 * валидаторов, «заглушённых» состоянием «поле тронуто»: иначе пустая форма
 * выглядит валидной, кнопка «Войти» остаётся активной и сервер отвечает
 * «Неверный email, никнейм или PIN-код» вместо подсказки заполнить поля.
 */
fun isPlayerLoginFormValid(parentEmail: String, childName: String, pin: String): Boolean =
    emailFieldError(parentEmail) == null &&
        playerNameFieldError(childName) == null &&
        pinFieldError(pin) == null

/**
 * Ошибка пароля родителя.
 * Минимальная длина 6 символов проверяется только при регистрации,
 * чтобы не блокировать вход в существующие аккаунты.
 */
@StringRes
fun passwordFieldError(value: String, isRegisterMode: Boolean): Int? = when {
    value.isBlank() -> R.string.auth_err_password_required
    isRegisterMode && value.length < 6 -> R.string.reset_password_short
    else -> null
}

/** Ошибка подтверждения пароля: пусто или не совпадает с основным. */
@StringRes
fun passwordConfirmFieldError(password: String, confirm: String): Int? = when {
    confirm.isBlank() -> R.string.auth_err_password_confirm_required
    confirm != password -> R.string.reset_password_mismatch
    else -> null
}
