package com.example.familibalance.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.AppLocaleContent
import com.example.familibalance.R
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.components.FormSubmitButton
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.SpaceBgStart
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.util.currencyString

/**
 * Диалог выдачи наличных родителем: сумма ограничена балансом ребёнка.
 * Кнопка заблокирована с замком, пока сумма невалидна.
 */
@Composable
fun AdminCashoutDialog(
    balance: Int,
    isProcessingAction: Boolean,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var cashoutAmountText by remember(balance) { mutableStateOf(balance.toString()) }
    val cashoutAmount = cashoutAmountText.toIntOrNull()
    val cashoutValid = cashoutAmount != null && cashoutAmount > 0 && cashoutAmount <= balance
    val cashoutRemaining = balance - (cashoutAmount ?: 0)
    val cashoutError = when {
        cashoutAmountText.isBlank() -> null
        cashoutAmount == null || cashoutAmount <= 0 -> stringResource(R.string.admin_err_amount_positive)
        cashoutAmount > balance -> currencyString(R.string.cashout_err_exceeds_available, balance)
        else -> null
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            AppLocaleContent {
                Text(
                    stringResource(R.string.admin_cashout_title),
                    color = AccentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            AppLocaleContent {
                Column(
                    modifier = Modifier.imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        currencyString(
                            R.string.admin_cashout_available,
                            balance,
                            cashoutRemaining
                        ),
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = cashoutAmountText,
                            onValueChange = { cashoutAmountText = it.filter(Char::isDigit).take(7) },
                            label = {
                                Text(
                                    currencyString(R.string.admin_cashout_amount_label),
                                    color = TextPrimary
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = cashoutError != null,
                            supportingText = if (cashoutError != null) {
                                { Text(cashoutError, color = PenaltyRed, fontSize = 11.sp) }
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SpaceBgStart,
                                unfocusedContainerColor = SpaceBgStart,
                                focusedBorderColor = AccentColor,
                                unfocusedBorderColor = GlassStroke,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Surface(
                            onClick = { cashoutAmountText = balance.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = AccentColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, AccentColor.copy(alpha = 0.6f))
                        ) {
                            Text(
                                stringResource(R.string.admin_cashout_max),
                                color = AccentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            AppLocaleContent {
                FormSubmitButton(
                    text = if (cashoutAmount == balance) {
                        stringResource(R.string.admin_cashout_confirm)
                    } else {
                        currencyString(R.string.admin_cashout_submit_partial, cashoutAmount ?: 0)
                    },
                    enabled = cashoutValid && !isProcessingAction,
                    isLoading = isProcessingAction,
                    onClick = {
                        cashoutAmount?.let(onConfirm)
                    }
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, GlassStroke),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = TextSecondary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                AppLocaleContent { Text(stringResource(R.string.action_cancel)) }
            }
        }
    )
}
