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
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.ExitConfirmDialog
import com.example.familibalance.ui.components.GameButton
import com.example.familibalance.ui.components.GameButtonVariant
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.rememberBoundTextFieldState
import com.example.familibalance.util.asString
import com.example.familibalance.viewmodel.AuthUiState
import com.example.familibalance.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

private val ParentTextPrimary = Color(0xFFE2E8F0)
private val ParentTextSecondary = Color(0xFF94A3B8)
private val ParentPanelBg = Color(0xFF0F172A).copy(alpha = 0.85f)
private val ParentSlateBorder = Color(0xFF334155)
private val ParentLime = Color(0xFFA3E635)
private val ParentRed = Color(0xFFEF4444)
private val ParentSlate = Color(0xFF1E293B)

@Composable
private fun parentFieldColors(hasError: Boolean) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = if (hasError) ParentRed else ParentLime,
    unfocusedBorderColor = if (hasError) ParentRed else ParentSlateBorder,
    focusedLabelColor = if (hasError) ParentRed else ParentLime,
    unfocusedLabelColor = ParentTextSecondary,
    focusedTextColor = ParentTextPrimary,
    unfocusedTextColor = ParentTextPrimary,
    cursorColor = if (hasError) ParentRed else ParentLime,
    // Без явного errorTextColor Material3 берёт цвет из светлой схемы —
    // чёрный текст на тёмном фоне виден только в состоянии ошибки.
    errorTextColor = ParentTextPrimary,
    errorCursorColor = ParentRed
)

/**
 * Форма входа/регистрации родителя (Supabase Auth).
 * Ошибки полей показываются под полями; кнопка заблокирована,
 * пока email/пароль невалидны или не отмечено согласие при регистрации.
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

    val passwordFieldState = rememberBoundTextFieldState(
        value = state.password,
        onValueChange = {
            passwordTouched = true
            viewModel.onPasswordChange(it)
        }
    )

    val emailError = if (emailTouched) emailFieldError(state.email) else null
    val passwordError = if (passwordTouched) {
        passwordFieldError(state.password, state.isParentRegisterMode)
    } else {
        null
    }
    val formEnabled = isParentFormEnabled(state) &&
        (!state.isParentRegisterMode || consent)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ParentPanelBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, ParentSlateBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Переключатель Вход / Регистрация для родителя — над полями
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ParentSlate)
                    .border(1.dp, ParentSlateBorder, RoundedCornerShape(12.dp))
                    .padding(3.dp)
            ) {
                listOf(
                    Triple(false, R.string.parent_login, GameIconType.Lock),
                    Triple(true, R.string.parent_register, GameIconType.Rocket)
                ).forEach { (isReg, labelRes, tabIcon) ->
                    val selected = state.isParentRegisterMode == isReg
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) ParentLime.copy(alpha = 0.15f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) ParentLime else Color.Transparent,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable { if (!selected) viewModel.toggleParentMode() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GameIcon(
                                icon = tabIcon,
                                tint = if (selected) ParentLime else ParentTextSecondary,
                                size = 16.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(labelRes),
                                color = if (selected) ParentLime else ParentTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = state.email,
                onValueChange = {
                    emailTouched = true
                    viewModel.onEmailChange(it)
                },
                label = { Text(stringResource(R.string.parent_email)) },
                singleLine = true,
                isError = emailError != null || credentialsError,
                supportingText = if (emailError != null) {
                    { Text(stringResource(emailError), color = ParentRed, fontSize = 11.sp) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                colors = parentFieldColors(emailError != null || credentialsError),
                modifier = Modifier.fillMaxWidth()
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
                colors = parentFieldColors(passwordError != null || credentialsError),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        GameIcon(
                            icon = if (passwordVisible) GameIconType.EyeOff else GameIconType.Eye,
                            tint = ParentTextSecondary,
                            size = 20.dp
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (passwordError != null) {
                Text(
                    text = stringResource(passwordError),
                    color = ParentRed,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }

            if (!state.isParentRegisterMode) {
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
                        color = ParentTextSecondary,
                        fontSize = 11.sp,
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
                            .clickable { showResetDialog = true }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = stringResource(R.string.auth_forgot_password),
                            color = ParentLime,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            state.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ParentRed.copy(alpha = 0.12f))
                        .border(1.dp, ParentRed.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GameIcon(icon = GameIconType.Warning, tint = ParentRed, size = 18.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = error.asString(),
                        color = ParentRed,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            state.noticeMessage?.let { notice ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = notice.asString(),
                    color = ParentLime,
                    fontSize = 13.sp,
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
                            checkedColor = ParentLime,
                            uncheckedColor = ParentTextSecondary
                        )
                    )
                    Text(
                        text = stringResource(R.string.parent_consent),
                        color = ParentTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            GameButton(
                text = stringResource(
                    if (state.isParentRegisterMode) R.string.parent_btn_register else R.string.parent_btn_login
                ),
                variant = GameButtonVariant.Electric,
                enabled = formEnabled,
                showLock = !formEnabled,
                onClick = {
                    if (state.isParentRegisterMode) viewModel.signUpParent() else viewModel.signIn()
                }
            )

            if (showResetDialog) {
                ExitConfirmDialog(
                    title = stringResource(R.string.reset_confirm_title),
                    message = stringResource(R.string.reset_confirm_message, state.email.trim()),
                    confirmText = stringResource(R.string.reset_confirm_send),
                    cancelText = stringResource(R.string.action_cancel),
                    onConfirm = {
                        showResetDialog = false
                        viewModel.resetPassword()
                    },
                    onDismiss = { showResetDialog = false }
                )
            }
        }
    }
}
