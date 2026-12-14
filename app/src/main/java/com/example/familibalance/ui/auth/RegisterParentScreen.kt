package com.example.familibalance.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.components.CyberBackground
import com.example.familibalance.ui.components.ExitConfirmDialog
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.LanguageSelectorButton
import com.example.familibalance.viewmodel.AuthEvent
import com.example.familibalance.viewmodel.AuthViewModel
import com.example.familibalance.viewmodel.actions.createChildProfile
import com.example.familibalance.viewmodel.actions.retryPendingRegistration

private val CyberTextPrimary = Color(0xFFE2E8F0)
private val CyberTextSecondary = Color(0xFF94A3B8)

/**
 * Экран регистрации/входа в стиле Family Balance.
 * Табы: «Новый игрок» (форма героя) и «Родитель» (Supabase Auth).
 *
 * Формы вынесены в отдельные файлы [PlayerRegisterForm] и [ParentLoginForm],
 * чтобы экран оставался компактным.
 */
@Composable
fun RegisterParentScreen(
    viewModel: AuthViewModel,
    mainViewModel: MainViewModel,
    onPlayerSuccess: () -> Unit,
    onParentSuccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialParentLogin: Boolean = false
) {
    val state by viewModel.uiState.collectAsState()
    // Профиль, отправленный на подтверждение родителю (status = "pending")
    var pendingChild by remember { mutableStateOf<ChildProfileState?>(null) }
    // Заявка не дошла до облака — показываем ошибку и кнопку повтора
    var pendingSyncFailed by remember { mutableStateOf(false) }

    // Вход родителя по email/паролю — доступен по ссылке внизу формы
    var showParentLogin by remember { mutableStateOf(initialParentLogin) }
    var showExitDialog by remember { mutableStateOf(false) }
    BackHandler { showExitDialog = true }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                AuthEvent.AuthSuccess -> onParentSuccess()
                AuthEvent.PlayerSuccess -> onPlayerSuccess()
            }
        }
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
                mainViewModel = mainViewModel,
                onApproved = onPlayerSuccess,
                syncFailed = pendingSyncFailed,
                onRetrySync = {
                    // Сразу прячем ошибку: видно, что запрос действительно ушёл.
                    // Если снова не удалось — текст вернётся с новой причиной.
                    pendingSyncFailed = false
                    mainViewModel.retryPendingRegistration(pending) { ok ->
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
                // imePadding ДО verticalScroll: видимая область сжимается под
                // клавиатуру, контент не перекрывается. consumeWindowInsets —
                // чтобы отступ клавиатуры не учитывался второй раз внутри.
                .imePadding()
                .consumeWindowInsets(WindowInsets.ime)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 32.dp)
        ) {
            // Шапка
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (showParentLogin) R.string.parent_area_title else R.string.register_title
                    ),
                    color = CyberTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                LanguageSelectorButton()
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (showParentLogin) {
                ParentLoginForm(
                    state = state,
                    viewModel = viewModel,
                    credentialsError = state.highlightCredentials
                )
            } else {
                PlayerRegisterForm(
                    state = state,
                    viewModel = viewModel,
                    onSubmit = {
                        mainViewModel.createChildProfile(
                            nickname = state.nickname,
                            pin = state.pin,
                            avatar = state.avatar,
                            parentEmail = state.parentEmail,
                            onResult = { profile, cloudOk ->
                                if (profile.status == "pending") {
                                    pendingChild = profile
                                    pendingSyncFailed = !cloudOk
                                } else {
                                    onPlayerSuccess()
                                }
                            }
                        )
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Скрытый вход для родителя (email/пароль Supabase Auth)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showParentLogin = true }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameIcon(icon = GameIconType.Trophy, tint = CyberTextSecondary, size = 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.parent_area_link),
                            color = CyberTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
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
