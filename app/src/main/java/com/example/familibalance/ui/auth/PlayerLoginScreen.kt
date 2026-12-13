package com.example.familibalance.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.LoginResult
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.components.CyberBackground
import com.example.familibalance.ui.components.ExitConfirmDialog
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.LanguageSelectorButton
import com.example.familibalance.viewmodel.AuthViewModel
import com.example.familibalance.viewmodel.actions.createChildProfile
import com.example.familibalance.viewmodel.actions.loginChild
import com.example.familibalance.viewmodel.actions.retryPendingRegistration

private val CyberTextPrimary = Color(0xFFE2E8F0)
private val CyberTextSecondary = Color(0xFF94A3B8)
private val CyberLime = Color(0xFFA3E635)
private val CyberSlate = Color(0xFF1E293B)
private val CyberSlateBorder = Color(0xFF334155)

/**
 * Единый экран ребёнка: вкладки «Вход» (email родителя + имя + PIN)
 * и «Регистрация» (герой: никнейм, PIN, аватар, интересы, email родителя).
 * Поиск профиля — в Supabase через [MainViewModel.loginChild].
 */
@Composable
fun PlayerLoginScreen(
    viewModel: MainViewModel,
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    // Профиль, отправленный на подтверждение родителю (status = "pending")
    var pendingChild by remember { mutableStateOf<ChildProfileState?>(null) }
    // Заявка не дошла до облака — показываем ошибку и кнопку повтора
    var pendingSyncFailed by remember { mutableStateOf(false) }
    val authState by authViewModel.uiState.collectAsState()

    var parentEmail by remember { mutableStateOf("") }
    var childName by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<LoginResult?>(null) }
    var showExitDialog by remember { mutableStateOf(false) }
    BackHandler { showExitDialog = true }

    /** Форма валидна: корректный email, имя не пусто, PIN ровно 4 цифры. */
    val loginFormValid = isPlayerLoginFormValid(parentEmail, childName, pin)

    fun submitLogin() {
        if (isLoading) return
        // Кнопка «Войти» заблокирована, пока форма невалидна. Страховка без
        // подмены серверной ошибки: раньше здесь выставлялся
        // LoginResult.InvalidCredentials, и пользователь с пустыми полями
        // читал «Неверный email, никнейм или PIN-код».
        if (!loginFormValid) return
        isLoading = true
        loginError = null
        viewModel.loginChild(parentEmail, childName, pin) { result ->
            isLoading = false
            when (result) {
                LoginResult.Success -> onLoginSuccess()
                else -> {
                    loginError = result
                    pin = ""
                }
            }
        }
    }

    val errorText = when (loginError) {
        LoginResult.RateLimited -> stringResource(R.string.error_rate_limited)
        LoginResult.NetworkError -> stringResource(R.string.error_network)
        LoginResult.InvalidCredentials -> stringResource(R.string.error_invalid_credentials)
        else -> null
    }

    val focusManager = LocalFocusManager.current

    Box(
        modifier = modifier
            .fillMaxSize()
            // Тап по свободному месту экрана снимает фокус и прячет клавиатуру.
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { focusManager.clearFocus() }
    ) {
        CyberBackground()

        val pending = pendingChild
        if (pending != null) {
            PendingRequestScreen(
                child = pending,
                mainViewModel = viewModel,
                onApproved = onLoginSuccess,
                syncFailed = pendingSyncFailed,
                onRetrySync = {
                    // Сразу прячем ошибку: видно, что запрос действительно ушёл.
                    // Если снова не удалось — текст вернётся с новой причиной.
                    pendingSyncFailed = false
                    viewModel.retryPendingRegistration(pending) { ok ->
                        pendingSyncFailed = !ok
                    }
                }
            )
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                // imePadding ДО verticalScroll: иначе отступ клавиатуры добавляется
                // внутрь прокрутки и видимая область не сжимается — кнопка «Войти»
                // оставалась под клавиатурой, а поле в фокусе не подскролливалось.
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 24.dp)
        ) {
            // Верхняя панель
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.login_title),
                    color = CyberTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                LanguageSelectorButton()
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Табы: Вход / Регистрация
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberSlate)
                    .border(1.dp, CyberSlateBorder, RoundedCornerShape(12.dp))
                    .padding(3.dp)
            ) {
                listOf(
                    Triple(false, R.string.parent_login, GameIconType.Lock),
                    Triple(true, R.string.parent_register, GameIconType.Rocket)
                ).forEach { (isReg, labelRes, tabIcon) ->
                    val selected = isRegisterMode == isReg
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) CyberLime.copy(alpha = 0.15f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) CyberLime else Color.Transparent,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable { isRegisterMode = isReg }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GameIcon(
                                icon = tabIcon,
                                tint = if (selected) CyberLime else CyberTextSecondary,
                                size = 16.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(labelRes),
                                color = if (selected) CyberLime else CyberTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isRegisterMode) {
                PlayerRegisterForm(
                    state = authState,
                    viewModel = authViewModel,
                    onSubmit = {
                        viewModel.createChildProfile(
                            nickname = authState.nickname,
                            pin = authState.pin,
                            avatar = authState.avatar,
                            parentEmail = authState.parentEmail,
                            onResult = { profile, cloudOk ->
                                if (profile.status == "pending") {
                                    pendingChild = profile
                                    pendingSyncFailed = !cloudOk
                                } else {
                                    onLoginSuccess()
                                }
                            }
                        )
                    }
                )
            } else {
                // Форма входа
                PlayerLoginForm(
                    parentEmail = parentEmail,
                    onParentEmailChange = { parentEmail = it; loginError = null },
                    childName = childName,
                    onChildNameChange = { childName = it; loginError = null },
                    pin = pin,
                    onPinChange = { pin = it; loginError = null },
                    isLoading = isLoading,
                    serverErrorText = errorText,
                    onSubmit = { submitLogin() }
                )
            }
        }

        if (showExitDialog) {
            ExitConfirmDialog(
                title = stringResource(R.string.auth_exit_title),
                message = stringResource(R.string.auth_exit_message),
                confirmText = stringResource(R.string.auth_exit_confirm),
                cancelText = stringResource(R.string.action_cancel),
                onConfirm = {
                    showExitDialog = false
                    onBack()
                },
                onDismiss = { showExitDialog = false }
            )
        }
    }
}
