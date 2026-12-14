package com.example.familibalance.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary

/**
 * Подтверждение отправки письма для сброса пароля.
 *
 * Раньше диалог жил прямо внутри формы входа: его показ/скрытие
 * перерисовывало форму целиком (сбрасывались видимость пароля и
 * фокус поля), а отмена возвращала пользователя к пустому паролю
 * с ошибкой «Введите пароль». Теперь это отдельное окно со своими
 * кнопками — состояние формы входа не трогается вообще.
 */
@Composable
fun ResetPasswordConfirmDialog(
    email: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.reset_confirm_title),
                color = AccentColor,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.reset_confirm_message, email.trim()),
                color = TextPrimary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentColor,
                    contentColor = AccentOnColor
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.reset_confirm_send),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, GlassStroke),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
