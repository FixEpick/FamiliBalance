package com.example.familibalance.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.byValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.FieldErrorText
import com.example.familibalance.ui.components.GameButton
import com.example.familibalance.ui.components.GameButtonVariant
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.rememberBoundTextFieldState

private val LoginTextPrimary = Color(0xFFE2E8F0)
private val LoginTextSecondary = Color(0xFF94A3B8)
private val LoginPanelBg = Color(0xFF0F172A).copy(alpha = 0.85f)
private val LoginSlateBorder = Color(0xFF334155)
private val LoginLime = Color(0xFFA3E635)
private val LoginRed = Color(0xFFEF4444)

@Composable
private fun loginFieldColors(hasError: Boolean) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = if (hasError) LoginRed else LoginLime,
    unfocusedBorderColor = if (hasError) LoginRed else LoginSlateBorder,
    focusedLabelColor = if (hasError) LoginRed else LoginLime,
    unfocusedLabelColor = LoginTextSecondary,
    focusedTextColor = LoginTextPrimary,
    unfocusedTextColor = LoginTextPrimary,
    cursorColor = if (hasError) LoginRed else LoginLime,
    // Иначе в состоянии ошибки Material3 красит вводимый текст в цвет
    // error из светлой схемы — тёмный текст на тёмном фоне.
    errorTextColor = LoginTextPrimary,
    errorCursorColor = LoginRed
)

/**
 * Форма входа ребёнка: email родителя, имя и 4-значный PIN.
 *
 * PIN вводится только цифрами; после четвёртой цифры клавиатура
 * автоматически скрывается, а кнопка входа становится активной
 * (вход выполняется по нажатию кнопки).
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

    val pinFieldState = rememberBoundTextFieldState(
        value = pin,
        onValueChange = {
            onPinChange(it)
            pinTouched = true
        }
    )
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Четвёртая цифра PIN: прячем клавиатуру и снимаем фокус.
    LaunchedEffect(pin.length) {
        if (pin.length == 4) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    // Ошибки под полями показываем только после того, как пользователь тронул
    // поле, а вот саму валидность считаем по сырым значениям: иначе пустая
    // форма выглядела валидной и кнопка «Войти» была активна.
    val emailError = if (emailTouched) emailFieldError(parentEmail) else null
    val nameError = if (nameTouched) playerNameFieldError(childName) else null
    val pinError = if (pinTouched) pinFieldError(pin) else null
    val formValid = isPlayerLoginFormValid(parentEmail, childName, pin)

    Surface(
        // Новая ошибка сервера — короткий «отказ» всей панели.
        modifier = Modifier.shakeOn(serverErrorText),
        shape = RoundedCornerShape(20.dp),
        color = LoginPanelBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, LoginSlateBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            OutlinedTextField(
                value = parentEmail,
                onValueChange = {
                    emailTouched = true
                    onParentEmailChange(it)
                },
                label = { Text(stringResource(R.string.login_field_email)) },
                singleLine = true,
                isError = emailError != null,
                supportingText = if (emailError != null) {
                    { Text(stringResource(emailError), color = LoginRed, fontSize = 11.sp) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                colors = loginFieldColors(emailError != null),
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), LoginLime)
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = childName,
                onValueChange = {
                    nameTouched = true
                    onChildNameChange(it)
                },
                label = { Text(stringResource(R.string.login_field_name)) },
                singleLine = true,
                isError = nameError != null,
                supportingText = if (nameError != null) {
                    { Text(stringResource(nameError), color = LoginRed, fontSize = 11.sp) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                colors = loginFieldColors(nameError != null),
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), LoginLime)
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
                colors = loginFieldColors(pinError != null),
                trailingIcon = {
                    IconButton(onClick = { pinVisible = !pinVisible }) {
                        GameIcon(
                            icon = if (pinVisible) GameIconType.EyeOff else GameIconType.Eye,
                            tint = LoginTextSecondary,
                            size = 20.dp
                        )
                    }
                },
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), LoginLime)
                    .fillMaxWidth()
            )

            if (pinError != null) {
                FieldErrorText(
                    text = stringResource(pinError),
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.child_pin_hint),
                color = LoginTextSecondary,
                fontSize = 11.sp
            )

            if (serverErrorText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = serverErrorText,
                    color = LoginRed,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Подсказка вместо ложной серверной ошибки: пока форма не готова,
            // пользователь сразу видит, чего не хватает для входа.
            if (!formValid) {
                Text(
                    text = stringResource(R.string.auth_form_incomplete_hint),
                    color = LoginTextSecondary,
                    fontSize = 11.sp,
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
                showLock = !formValid,
                onClick = onSubmit
            )
        }
    }
}
