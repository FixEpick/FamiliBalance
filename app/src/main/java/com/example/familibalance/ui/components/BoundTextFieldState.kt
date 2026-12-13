package com.example.familibalance.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop

/**
 * Мост между обычным String-состоянием (ViewModel / remember) и новым
 * state-based [TextFieldState], который требуют SecureTextField-компоненты.
 *
 * - Правки пользователя в поле → [onValueChange]
 * - Внешнее изменение [value] (сброс, синхронизация) → текст поля
 *
 * Первый эмит `snapshotFlow` — это начальное содержимое поля, а не действие
 * пользователя. Его нельзя отдавать в [onValueChange]: иначе формы помечают
 * поле «тронутым» сразу после открытия и показывают ошибку под пустым полем.
 */
@Composable
fun rememberBoundTextFieldState(
    value: String,
    onValueChange: (String) -> Unit
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect { onValueChange(it) }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    return state
}
