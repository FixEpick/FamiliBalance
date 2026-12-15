package com.example.familibalance.feature.child.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.AppBottomSheet
import com.example.familibalance.ui.components.AppOutlinedField
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.components.FormSubmitButton
import com.example.familibalance.ui.components.appOutlinedFieldColorsNeon
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.util.rewardCurrencySymbol

/** Направление операции с копилкой цели-мечты. */
enum class DreamGoalMode {
    /** Свободный баланс → копилка. */
    DEPOSIT,

    /** Копилка → свободный баланс. */
    WITHDRAW
}

/** Быстрые суммы для шторки копилки. */
private val QUICK_AMOUNTS = listOf(10, 25, 50)

/**
 * Шторка копилки цели-мечты: отложить деньги на цель или вернуть их
 * в свободный баланс. Быстрые суммы + ручной ввод.
 */
@Composable
fun DreamGoalSheet(
    mode: DreamGoalMode,
    dreamTitle: String,
    dreamTarget: Int,
    dreamSaved: Int,
    balance: Int,
    isProcessing: Boolean,
    errorText: String?,
    onConfirm: (Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    val maxAmount = if (mode == DreamGoalMode.DEPOSIT) {
        minOf(balance, (dreamTarget - dreamSaved).coerceAtLeast(0))
    } else {
        dreamSaved
    }
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toIntOrNull() ?: 0
    val canConfirm = amount in 1..maxAmount && !isProcessing
    val fieldColors = appOutlinedFieldColorsNeon()

    AppBottomSheet(onDismissRequest = onDismissRequest, imeAware = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FixIcon(type = FixIconType.DREAM_GOAL, size = 32.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(
                    if (mode == DreamGoalMode.DEPOSIT) R.string.dream_sheet_deposit_title
                    else R.string.dream_sheet_withdraw_title
                ),
                color = AccentColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = dreamTitle.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.child_dream_default_title),
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(
                R.string.dream_sheet_free_money,
                "$balance ${rewardCurrencySymbol()}"
            ),
            color = TextSecondary,
            fontSize = 13.sp
        )
        Text(
            text = stringResource(
                R.string.dream_sheet_in_savings,
                "$dreamSaved ${rewardCurrencySymbol()}",
                "$dreamTarget ${rewardCurrencySymbol()}"
            ),
            color = TextSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        AppOutlinedField(
            value = amountText,
            onValueChange = { amountText = it.filter(Char::isDigit).take(7) },
            label = { Text(stringResource(R.string.dream_sheet_amount_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            errorText = errorText
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_AMOUNTS.filter { it <= maxAmount }.forEach { quick ->
                FilterChip(
                    selected = amount == quick,
                    onClick = { amountText = quick.toString() },
                    label = {
                        Text(
                            text = "$quick ${rewardCurrencySymbol()}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentColor,
                        selectedLabelColor = AccentOnColor,
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        labelColor = TextPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = amount == quick,
                        borderColor = GlassStroke,
                        selectedBorderColor = AccentColor
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            if (maxAmount > 0) {
                FilterChip(
                    selected = amount == maxAmount,
                    onClick = { amountText = maxAmount.toString() },
                    label = {
                        Text(
                            text = stringResource(R.string.dream_sheet_all_btn),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentColor,
                        selectedLabelColor = AccentOnColor,
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        labelColor = TextPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = amount == maxAmount,
                        borderColor = GlassStroke,
                        selectedBorderColor = AccentColor
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(
                if (mode == DreamGoalMode.DEPOSIT) R.string.dream_sheet_deposit_hint
                else R.string.dream_sheet_withdraw_hint
            ),
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Форма блокируется только во время операции: незаполненное поле —
        // обычная валидация, а не «замок».
        FormSubmitButton(
            text = stringResource(
                if (mode == DreamGoalMode.DEPOSIT) R.string.dream_save_btn
                else R.string.dream_withdraw_btn
            ),
            enabled = canConfirm,
            locked = false,
            isLoading = isProcessing,
            onClick = { if (canConfirm) onConfirm(amount) }
        )

        Spacer(modifier = Modifier.height(4.dp))

        TextButton(
            onClick = onDismissRequest,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                text = stringResource(R.string.action_cancel),
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
