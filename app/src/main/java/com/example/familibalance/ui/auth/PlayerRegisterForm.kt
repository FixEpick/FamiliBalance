package com.example.familibalance.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.cloudAvatarTypeOf
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.asString
import com.example.familibalance.viewmodel.AuthUiState
import com.example.familibalance.viewmodel.AuthViewModel

private val freeCloudAvatars = CloudAvatarType.entries
    .filter { it.unlockRule is ThemeUnlockRule.Free }

/**
 * Форма создания профиля ребёнка: аватар, никнейм, PIN и email родителя.
 *
 * Все поля обязательны; ошибки показываются под полями после потери
 * фокуса (onBlur), а не на первом введённом символе. Клавиатура после
 * четвёртой цифры PIN больше не скрывается принудительно — этот рывок
 * читался как «скачок» нижней части экрана.
 */
@Composable
fun PlayerRegisterForm(
    state: AuthUiState,
    viewModel: AuthViewModel,
    onSubmit: () -> Unit
) {
    var pinVisible by remember { mutableStateOf(false) }
    var nicknameTouched by remember { mutableStateOf(false) }
    var pinTouched by remember { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }

    val nicknameFieldState = rememberBoundTextFieldState(
        value = state.nickname,
        onValueChange = viewModel::onNicknameChange,
        onProgrammaticChange = { nicknameTouched = false }
    )
    val pinFieldState = rememberBoundTextFieldState(
        value = state.pin,
        onValueChange = viewModel::onPinChange,
        onProgrammaticChange = { pinTouched = false }
    )
    val emailFieldState = rememberBoundTextFieldState(
        value = state.parentEmail,
        onValueChange = viewModel::onParentEmailChange,
        onProgrammaticChange = { emailTouched = false }
    )

    val nicknameError = if (nicknameTouched) nicknameFieldError(state.nickname) else null
    val pinError = if (pinTouched) pinFieldError(state.pin) else null
    val emailError = if (emailTouched) emailFieldError(state.parentEmail) else null
    val formValid = isPlayerFormValid(state)
    val busy = state.isLoading

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AuthPanelBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, AuthPanelBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Стартовый аватар — 4 бесплатных Cloud-персонажа в один ряд
            val context = LocalContext.current
            val haptic = LocalHapticFeedback.current
            Text(
                text = stringResource(R.string.avatar_choose_title),
                color = AuthFieldLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                freeCloudAvatars.forEach { type ->
                    val selected = cloudAvatarTypeOf(state.avatar) == type
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) AccentColor.copy(alpha = 0.15f) else AuthPanelBg)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) AccentColor else AuthPanelBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .glassCard()
                            .bounceClick()
                            .clickable {
                                FeedbackManager.playLaser(context, haptic)
                                viewModel.onAvatarSelected(type.name)
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CloudAvatar(avatarId = type.name, size = 44.dp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(type.titleRes),
                            color = if (selected) AccentColor else AuthFieldLabel,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Никнейм на отдельной полной строке
            OutlinedTextField(
                state = nicknameFieldState,
                label = { Text(stringResource(R.string.reg_nickname)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                isError = nicknameError != null,
                supportingText = if (nicknameError != null) {
                    { FieldErrorText(stringResource(nicknameError)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false
                ),
                colors = authFieldColors(nicknameError != null),
                modifier = Modifier
                    .onFieldBlur { nicknameTouched = true }
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ПИН-код на отдельной полной строке
            OutlinedSecureTextField(
                state = pinFieldState,
                label = { Text(stringResource(R.string.reg_pin)) },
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
                    .onFieldBlur { pinTouched = true }
                    .fillMaxWidth()
            )
            if (pinError != null) {
                FieldErrorText(
                    text = stringResource(pinError),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            } else {
                FieldHintText(
                    text = stringResource(R.string.reg_pin_hint),
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Email родителя — на него придёт запрос на подтверждение
            OutlinedTextField(
                state = emailFieldState,
                label = { Text(stringResource(R.string.reg_parent_email)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                isError = emailError != null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                    autoCorrectEnabled = false
                ),
                colors = authFieldColors(emailError != null),
                supportingText = {
                    if (emailError != null) {
                        FieldErrorText(stringResource(emailError))
                    } else {
                        FieldHintText(stringResource(R.string.reg_parent_email_hint))
                    }
                },
                modifier = Modifier
                    .onFieldBlur { emailTouched = true }
                    .fillMaxWidth()
            )

            state.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = error.asString(),
                    color = AuthErrorColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            GameButton(
                text = stringResource(R.string.reg_submit),
                icon = GameIconType.Rocket,
                variant = GameButtonVariant.Lime,
                enabled = formValid && !busy,
                showLock = !formValid && !busy,
                loading = busy,
                onClick = onSubmit,
                modifier = Modifier.shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = AuthFieldAccent,
                    spotColor = AuthFieldAccent
                )
            )
        }
    }
}
