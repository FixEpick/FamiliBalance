package com.example.familibalance.feature.child.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.components.AppOutlinedField
import com.example.familibalance.ui.components.FormSubmitButton
import com.example.familibalance.ui.components.appOutlinedFieldColorsNeon
import com.example.familibalance.ui.theme.*
import com.example.familibalance.util.*

/**
 * Диалог вывода наличных: сумма + комментарий.
 *
 * Правило: одновременно допускается только одна заявка в статусе PENDING.
 * Свободный остаток = баланс минус уже ожидающие заявки, поэтому повторная
 * заявка не может «забронировать» одни и те же деньги дважды.
 */
@Composable
fun CashOutDialog(
    balance: Int,
    pendingTotal: Int,
    isProcessing: Boolean,
    onSubmit: (Int, String) -> Boolean,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    var amountTouched by remember { mutableStateOf(false) }
    // Заявку не удалось создать (например, гонка с другим устройством).
    var submitFailed by remember { mutableStateOf(false) }

    val hasPendingRequest = pendingTotal > 0
    val availableBalance = availableCashoutBalance(balance, pendingTotal)
    val validation = validateCashoutAmount(amountText, availableBalance)
    val canSubmit = validation == null && !hasPendingRequest

    // Закрывать клавиатуру нужно самим: диалог живёт в отдельном окне,
    // и без явного hide() она остаётся висеть над уже закрытой шторкой.
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    fun hideKeyboard() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val errorText: String? = when {
        hasPendingRequest || submitFailed -> stringResource(R.string.cashout_err_pending_exists)
        !amountTouched -> null
        validation is CashoutValidationError.AmountRequired ->
            stringResource(R.string.cashout_err_amount_required)
        validation is CashoutValidationError.NotPositive ->
            stringResource(R.string.cashout_err_amount_positive)
        validation is CashoutValidationError.ExceedsAvailable ->
            currencyString(R.string.cashout_err_exceeds_available, validation.available)
        else -> null
    }

    AppDialog(
        // imePadding на окне, а не на колонке контента: иначе кнопки
        // «Отправить заявку»/«Отмена» прижимаются к краю клавиатуры.
        modifier = Modifier.imePadding(),
        onDismissRequest = {
            hideKeyboard()
            onDismiss()
        },
        title = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                CloudBadge(type = CloudIconType.BANK, size = 32.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.child_cashout_dialog_title),
                    color = LocalAppPalette.current.primaryNeon,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = currencyString(R.string.cashout_available_hint, availableBalance),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                AppOutlinedField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter(Char::isDigit).take(7)
                        amountTouched = true
                        submitFailed = false
                    },
                    label = { Text(currencyString(R.string.child_cashout_amount_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    colors = appOutlinedFieldColorsNeon(),
                    shape = RoundedCornerShape(12.dp),
                    errorText = errorText
                )
                Spacer(modifier = Modifier.height(8.dp))
                AppOutlinedField(
                    value = commentText,
                    onValueChange = { commentText = it.take(120) },
                    label = { Text(stringResource(R.string.child_cashout_comment_label)) },
                    singleLine = true,
                    colors = appOutlinedFieldColorsNeon(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            // Кнопки стопкой на всю ширину: «Отправить» сверху,
            // «Отмена» по центру снизу — симметрично и без прилипания к краю.
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                FormSubmitButton(
                    text = if (hasPendingRequest) {
                        stringResource(R.string.cashout_btn_pending)
                    } else {
                        stringResource(R.string.child_cashout_submit)
                    },
                    enabled = canSubmit && !isProcessing,
                    // Замок — только при внешней блокировке (уже есть заявка
                    // на проверке). Незаполненная сумма — обычная валидация,
                    // а не «замок»: иначе он висел даже при валидных данных.
                    locked = hasPendingRequest,
                    isLoading = isProcessing,
                    onClick = {
                        val amount = amountText.toIntOrNull()
                        if (amount != null && canSubmit) {
                            hideKeyboard()
                            val success = onSubmit(amount, commentText)
                            if (!success) submitFailed = true
                        }
                    }
                )
                TextButton(
                    onClick = {
                        hideKeyboard()
                        onDismiss()
                    },
                    modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally),
                    colors = ButtonDefaults.textButtonColors(contentColor = TextMuted)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}
