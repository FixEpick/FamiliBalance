package com.example.familibalance.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Скрывает клавиатуру и снимает фокус при тапе по пустому месту.
 *
 * Проблема: на экранах с полями ввода клавиатура «залипала» — оставалась
 * открытой после тапа вне поля, пока пользователь не нажмёт «назад».
 * Локальные `clearFocus()` были только на части экранов.
 *
 * Решение: один модификатор на корне приложения ([MainActivity]) плюс на
 * слоте контента [AppDialog] (диалог живёт в отдельном окне, поэтому
 * корневой модификатор до него не достаёт).
 *
 * Почему это не ломает клики по кнопкам: дочерние элементы получают событие
 * раньше родителя; если ребёнок «съел» tap (кликабельная кнопка/строка),
 * `detectTapGestures` родителя отменяется. Скролл тоже не страдает —
 * жест-драг отменяет распознавание тапа.
 */
@Composable
fun Modifier.hideKeyboardOnTap(): Modifier {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return pointerInput(Unit) {
        detectTapGestures(
            onTap = {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        )
    }
}
