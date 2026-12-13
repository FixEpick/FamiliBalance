package com.example.familibalance.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.DialogProperties
import com.example.familibalance.AppLocaleContent
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.glassCard
import androidx.compose.ui.Modifier

/**
 * Единый стиль диалогов приложения: тёмный космический фон
 * ([SpaceBgStart]) и полноширинный layout (usePlatformDefaultWidth = false).
 *
 * Каждый переданный слот автоматически оборачивается в [AppLocaleContent],
 * поэтому stringResource() внутри корректно резолвится в локаль приложения
 * (диалоги живут в отдельном окне с системной локалью).
 *
 * Внутренние AppLocaleContent-обёртки в слотах допустимы и безвредны
 * (вложенный провайдер с тем же значением), но не нужны.
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    /**
     * Дополнительный модификатор окна диалога. Нужен диалогам с полями ввода:
     * `Modifier.imePadding()` поднимает всё окно над клавиатурой, иначе
     * кнопки прижимаются к её верхнему краю.
     */
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: (@Composable () -> Unit)? = null,
    containerColor: Color = GlassBackground,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false)
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
        // imePadding применяется ко ВСЕМ диалогам приложения: диалог живёт
        // в отдельном окне, и без него кнопки прижимаются к клавиатуре.
        // Внутри слотов (text/confirmButton) imePadding больше добавлять не нужно.
        modifier = modifier.imePadding().glassCard(),
        shape = GlassCardShape,
        containerColor = containerColor,
        title = title?.let { slot -> { AppLocaleContent { slot() } } },
        // Диалог — отдельное окно: корневой модификатор приложения до него
        // не достаёт, поэтому тап вне поля ввода гасит клавиатуру здесь.
        text = text?.let { slot -> { Box(modifier = Modifier.hideKeyboardOnTap()) { AppLocaleContent { slot() } } } },
        confirmButton = { AppLocaleContent { confirmButton() } },
        dismissButton = dismissButton?.let { slot -> { AppLocaleContent { slot() } } }
    )
}
