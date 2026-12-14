package com.example.familibalance.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.familibalance.util.asString
import com.example.familibalance.viewmodel.AuthUiState
import com.example.familibalance.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

/**
 * Форма входа/регистрации родителя (Supabase Auth).
 *
 * Ошибки полей показываются под полями только после потери фокуса
 * (onBlur) или программной попытки отправки — при простом наборе и
 * очистке полей красные рамки не мигают. Кнопка заблокирована, пока
 * email/пароль невалидны, не отмечено согласие или идёт запрос.
 */
@Composable
fun ParentLoginForm(
    state: AuthUiState,
    viewModel: AuthViewModel,
    credentialsError: Boolean
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }

    val emailFieldState = rememberBoundTextFieldState(
        value = state.email,
        onValueChange = viewModel::onEmailChange,
        // Программное изменение (сброс/синхронизация) снимает «тронутость»,
        // иначе под пустым полем оставалась ошибка «Введите email».
        onProgrammaticChange = { emailTouched = false }
    )
    val passwordFieldState = rememberBoundTextFieldState(
        value = state.password,
        onValueChange = viewModel::onPasswordChange,
        onProgrammaticChange = { passwordTouched = false }
    )

    val emailError = if (emailTouched) emailFieldError(state.email) else null
    val passwordError = if (passwordTouched) {
        passwordFieldError(state.password, state.isParentRegisterMode)
    } else {
        null
    }
    val emailValid = emailFieldError(state.email) == null
    val formEnabled = isParentFormEnabled(state) &&
        (!state.isParentRegisterMode || consent)
    val busy = state.isLoading

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AuthPanelBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, AuthPanelBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Переключатель Вход / Регистрация для родителя — над полями.
            // Общий компонент с экраном ребёнка: «пилюля» переезжает,
            // а не просто перекрашивается.
            AuthTabs(
                isRegisterMode = state.isParentRegisterMode,
                onModeChange = { isReg ->
                    if (isReg != state.isParentRegisterMode) {
                        // Смена режима — это не ошибка ввода: снимаем
                        // подсветку, чтобы форма не «краснела» при переключении.
                        emailTouched = false
                        passwordTouched = false
                        viewModel.toggleParentMode()
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                state = emailFieldState,
                label = { Text(stringResource(R.string.parent_email)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                isError = emailError != null || credentialsError,
                supportingText = if (emailError != null) {
                    { FieldErrorText(stringResource(emailError)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    // Автокоррекция и подсказки в email-поле мешали
                    // посимвольному удалению (клавиатура «съедала» строку).
                    autoCorrectEnabled = false
                ),
                colors = authFieldColors(emailError != null || credentialsError),
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), AuthFieldAccent)
                    .onFieldBlur { emailTouched = true }
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedSecureTextField(
                state = passwordFieldState,
                label = { Text(stringResource(R.string.parent_password)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                textObfuscationMode = if (passwordVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                colors = authFieldColors(passwordError != null || credentialsError),
                modifier = Modifier
                    .fieldFocusLift(RoundedCornerShape(4.dp), AuthFieldAccent)
                    .onFieldBlur { passwordTouched = true }
                    .fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        GameIcon(
                            icon = if (passwordVisible) GameIconType.EyeOff else GameIconType.Eye,
                            tint = AuthFieldLabel,
                            size = 20.dp
                        )
                    }
                }
            )
            FieldErrorText(
                text = passwordError?.let { stringResource(it) },
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            if (!state.isParentRegisterMode) {
                ResetPasswordLink(
                    state = state,
                    onClick = {
                        // Письмо отправляется только на корректный адрес —
                        // без него подсвечиваем поле и диалог не открываем.
                        if (emailValid) {
                            showResetDialog = true
                        } else {
                            emailTouched = true
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            state.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AuthErrorColor.copy(alpha = 0.12f))
                        .border(1.dp, AuthErrorColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GameIcon(icon = GameIconType.Warning, tint = AuthErrorColor, size = 18.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = error.asString(),
                        color = AuthErrorColor,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            state.noticeMessage?.let { notice ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = notice.asString(),
                    color = AuthFieldAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.isParentRegisterMode) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { consent = !consent }
                        .padding(vertical = 2.dp)
                ) {
                    Checkbox(
                        checked = consent,
                        onCheckedChange = { consent = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = AuthFieldAccent,
                            uncheckedColor = AuthFieldLabel
                        )
                    )
                    Text(
                        text = stringResource(R.string.parent_consent),
                        color = AuthFieldLabel,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            GameButton(
                text = stringResource(
                    if (state.isParentRegisterMode) R.string.parent_btn_register else R.string.parent_btn_login
                ),
                variant = GameButtonVariant.Electric,
                enabled = formEnabled && !busy,
                showLock = !formEnabled && !busy,
                loading = busy,
                onClick = {
                    if (state.isParentRegisterMode) viewModel.signUpParent() else viewModel.signIn()
                }
            )
        }
    }

    // Диалог сброса — отдельное окно: показ и отмена не трогают
    // состояние полей формы (пароль остаётся введённым и видимым).
    if (showResetDialog) {
        ResetPasswordConfirmDialog(
            email = state.email,
            onConfirm = {
                showResetDialog = false
                viewModel.resetPassword()
            },
            onDismiss = { showResetDialog = false }
        )
    }
}

/** Ссылка «Забыли пароль?» с учётом клиентского cooldown на отправку писем. */
@Composable
private fun ResetPasswordLink(
    state: AuthUiState,
    onClick: () -> Unit
) {
    val cooldownUntil = state.resetCooldownUntilMs
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(cooldownUntil) {
        while (cooldownUntil > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1000)
        }
        nowMs = System.currentTimeMillis()
    }
    if (cooldownUntil > nowMs) {
        val remainingSec = ((cooldownUntil - nowMs) / 1000).coerceAtLeast(0)
        Text(
            text = stringResource(
                R.string.auth_reset_cooldown,
                remainingSec / 60,
                remainingSec % 60
            ),
            color = AuthHintColor,
            fontSize = 12.sp,
            textAlign = TextAlign.End,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = stringResource(R.string.auth_forgot_password),
                color = AuthFieldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
