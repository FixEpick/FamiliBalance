package com.example.familibalance.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.byValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.FieldErrorText
import com.example.familibalance.ui.components.FieldHintText
import com.example.familibalance.ui.components.GameButton
import com.example.familibalance.ui.components.GameButtonVariant
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.rememberBoundTextFieldState

/**
 * Форма входа ребёнка: email родителя, имя и 4-значный PIN.
 *
 * PIN вводится только цифрами; кнопка «Войти» активна, когда все поля
 * валидны. Ошибки под полями появляются после потери фокуса (onBlur):
 * пока пользователь просто печатает или стирает текст, форма не «краснеет».
 * Клавиатура после четвёртой цифры больше не скрывается принудительно —
 * именно этот рывок читался как «скачок» нижней части экрана.
 */
@Composable
fun PlayerLoginForm(
    parentEmail: String,
    onParentEmailChange: (String) -> Unit,
    childName: String,
    onChildNameChange: (String) -> Unit,
    pin: String,
    onPinChange: (String) -> Unit,
    isLoading: Boolean,
    serverErrorText: String?,
    onSubmit: () -> Unit
) {
    var pinVisible by remember { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var nameTouched by remember { mutableStateOf(false) }
    var pinTouched by remember { mutableStateOf(false) }

    val emailFieldState = rememberBoundTextFieldState(
        value = parentEmail,
        onValueChange = onParentEmailChange,
        onProgrammaticChange = { emailTouched = false }
    )
    val nameFieldState = rememberBoundTextFieldState(
        value = childName,
        onValueChange = onChildNameChange,
        onProgrammaticChange = { nameTouched = false }
    )
    val pinFieldState = rememberBoundTextFieldState(
        value = pin,
        onValueChange = onPinChange,
        // Программный сброс PIN (например, после неудачного входа) —
        // ошибка «Введите PIN-код» под пустым полем не появляется.
        onProgrammaticChange = { pinTouched = false }
    )

    // Валидность считаем по сырым значениям: иначе пустая форма выглядела
    // валидной и кнопка «Войти» оставалась активной.
    val emailError = if (emailTouched) emailFieldError(parentEmail) else null
    val nameError = if (nameTouched) playerNameFieldError(childName) else null
    val pinError = if (pinTouched) pinFieldError(pin) else null
    val formValid = isPlayerLoginFormValid(parentEmail, childName, pin)

    Surface(
        // Новая ошибка сервера — короткий «отказ» всей панели.
        modifier = Modifier.shakeOn(serverErrorText),
        shape = RoundedCornerShape(20.dp),
        color = AuthPanelBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, AuthPanelBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            OutlinedTextField(
                state = emailFieldState,
                label = { Text(stringResource(R.string.login_field_email)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                isError = emailError != null,
                supportingText = if (emailError != null) {
                    { FieldErrorText(stringResource(emailError)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false
                ),
                colors = authFieldColors(emailError != null),
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), AuthFieldAccent)
                    .onFieldBlur { emailTouched = true }
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                state = nameFieldState,
                label = { Text(stringResource(R.string.login_field_name)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                isError = nameError != null,
                supportingText = if (nameError != null) {
                    { FieldErrorText(stringResource(nameError)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false
                ),
                colors = authFieldColors(nameError != null),
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), AuthFieldAccent)
                    .onFieldBlur { nameTouched = true }
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedSecureTextField(
                state = pinFieldState,
                label = { Text(stringResource(R.string.login_field_pin)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                inputTransformation = InputTransformation.byValue { _, proposed ->
                    proposed.filter { it.isDigit() }.take(4)
                },
                textObfuscationMode = if (pinVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                colors = authFieldColors(pinError != null),
                trailingIcon = {
                    IconButton(onClick = { pinVisible = !pinVisible }) {
                        GameIcon(
                            icon = if (pinVisible) GameIconType.EyeOff else GameIconType.Eye,
                            tint = AuthFieldLabel,
                            size = 20.dp
                        )
                    }
                },
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), AuthFieldAccent)
                    .onFieldBlur { pinTouched = true }
                    .fillMaxWidth()
            )

            FieldErrorText(
                text = pinError?.let { stringResource(it) },
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))
            FieldHintText(text = stringResource(R.string.child_pin_hint))

            if (serverErrorText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = serverErrorText,
                    color = AuthErrorColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Подсказка вместо ложной серверной ошибки: пока форма не готова,
            // пользователь сразу видит, чего не хватает для входа.
            if (!formValid && !isLoading) {
                FieldHintText(
                    text = stringResource(R.string.auth_form_incomplete_hint),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }

            GameButton(
                text = if (isLoading) stringResource(R.string.login_loading) else stringResource(R.string.login_submit),
                variant = GameButtonVariant.Electric,
                enabled = formValid && !isLoading,
                showLock = !formValid && !isLoading,
                loading = isLoading,
                onClick = onSubmit
            )
        }
    }
}
