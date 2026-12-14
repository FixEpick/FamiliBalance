package com.example.familibalance.ui.auth

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.familibalance.ui.theme.AuthErrorText
import com.example.familibalance.ui.theme.AuthHintText

/**
 * Палитра форм входа/регистрации/сброса пароля.
 *
 * Вынесена из экранов в один файл: раньше в каждой форме лежали свои
 * копии `ParentRed`, `LoginTextSecondary` и т.д., и цвета ошибок
 * разъезжались по контрасту. Панель формы тёмная и не зависит от темы,
 * поэтому цвета — константы.
 */

/** Фон панели формы. */
val AuthPanelBg = Color(0xFF0F172A).copy(alpha = 0.85f)

/** Рамка панели и неактивных полей. */
val AuthPanelBorder = Color(0xFF334155)

/** Акцент полей в фокусе и позитивных действий. */
val AuthFieldAccent = Color(0xFFA3E635)

/** Рамка/курсор поля в состоянии ошибки. */
val AuthFieldErrorBorder = Color(0xFFEF4444)

/** Подпись неактивного поля. */
val AuthFieldLabel = Color(0xFF94A3B8)

/** Основной текст полей панели. */
val AuthFieldText = Color(0xFFE2E8F0)

/** Текст ошибки/подсказки — те же токены, что у [FieldErrorText]. */
val AuthErrorColor = AuthErrorText
val AuthHintColor = AuthHintText

/** Цвета поля ввода формы авторизации. */
@Composable
fun authFieldColors(hasError: Boolean): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = if (hasError) AuthFieldErrorBorder else AuthFieldAccent,
    unfocusedBorderColor = if (hasError) AuthFieldErrorBorder else AuthPanelBorder,
    focusedLabelColor = if (hasError) AuthFieldErrorBorder else AuthFieldAccent,
    unfocusedLabelColor = AuthFieldLabel,
    focusedTextColor = AuthFieldText,
    unfocusedTextColor = AuthFieldText,
    cursorColor = if (hasError) AuthFieldErrorBorder else AuthFieldAccent,
    // Без явного errorTextColor Material3 берёт цвет из светлой схемы —
    // в состоянии ошибки вводимый текст становится чёрным на тёмном фоне.
    errorTextColor = AuthFieldText,
    errorCursorColor = AuthFieldErrorBorder
)
