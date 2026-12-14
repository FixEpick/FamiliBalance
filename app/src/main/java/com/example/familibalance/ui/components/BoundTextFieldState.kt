package com.example.familibalance.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop

/**
 * Мост между обычным String-состоянием (ViewModel / remember) и новым
 * state-based [TextFieldState], который требуют SecureTextField-компоненты.
 *
 * - Правки пользователя в поле → [onValueChange]
 * - Внешнее изменение [value] (сброс, синхронизация) → текст поля и
 *   [onProgrammaticChange] (если передан)
 *
 * Первый эмит `snapshotFlow` — это начальное содержимое поля, а не действие
 * пользователя. Его нельзя отдавать в [onValueChange]: иначе формы помечают
 * поле «тронутым» сразу после открытия и показывают ошибку под пустым полем.
 *
 * Изменения, пришедшие извне (например, сброс PIN после неудачного входа),
 * тоже не считаются вводом пользователя: раньше они взводили «поле тронуто»
 * и под пустым полем загоралась ошибка «Введите PIN-код».
 */
@Composable
fun rememberBoundTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
    onProgrammaticChange: (() -> Unit)? = null
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    // true — ближайший эмит текста вызван нами (синхронизация извне),
    // а не набором пользователя.
    val syncing = remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect {
                val fromOutside = syncing.value
                syncing.value = false
                if (fromOutside) onProgrammaticChange?.invoke() else onValueChange(it)
            }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            syncing.value = true
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    return state
}
