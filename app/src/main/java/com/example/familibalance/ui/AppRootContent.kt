package com.example.familibalance.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.navigation.AdminRoute
import com.example.familibalance.navigation.AppNavGraph
import com.example.familibalance.navigation.ChildRoute
import com.example.familibalance.ui.auth.ResetPasswordScreen
import com.example.familibalance.ui.components.ExitConfirmDialog
import com.example.familibalance.ui.update.UpdateDialog
import com.example.familibalance.util.finishApp
import com.example.familibalance.viewmodel.AuthViewModel
import com.example.familibalance.viewmodel.UpdateViewModel
import io.github.jan.supabase.auth.status.SessionStatus

/**
 * Корневой контент, который показывается после заставки: сброс пароля
 * по deep link, NavHost с маршрутами, диалог выхода и диалог обновления.
 *
 * Вынесен из MainActivity по двум причинам:
 * 1. Заставка и контент — две ветки одного [androidx.compose.animation.Crossfade],
 *    поэтому нужен отдельный composable, а не ранний `return` из темы;
 * 2. Activity остаётся про окно и системные бары (файл не разрастается).
 */
@Composable
fun AppRootContent(
    viewModel: MainViewModel,
    authViewModel: AuthViewModel,
    updateViewModel: UpdateViewModel,
    sessionStatus: SessionStatus,
    autoLoginChildId: String?,
    /** Открыт сценарий сброса пароля по deep link familibalance://auth. */
    passwordResetPending: Boolean,
    onPasswordResetFinished: () -> Unit
) {
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()

    // Сценарий сброса пароля по deep link: recovery-сессия уже импортирована,
    // показываем экран нового пароля вместо NavHost.
    if (passwordResetPending) {
        ResetPasswordScreen(
            viewModel = authViewModel,
            onDone = onPasswordResetFinished,
            onCancel = onPasswordResetFinished
        )
        return
    }

    val navController = rememberNavController()

    // «Назад» на главных разделах (ChildRoute / AdminRoute) —
    // диалог подтверждения выхода вместо двойного нажатия.
    // На экранах входа/регистрации и внутренних маршрутах
    // работает обычная навигация (popBackStack).
    val topBackStackEntry by navController.currentBackStackEntryAsState()
    val isMainSection = topBackStackEntry?.destination?.let {
        it.hasRoute<ChildRoute>() || it.hasRoute<AdminRoute>()
    } == true
    // Родительский предпросмотр детского интерфейса: «Назад»
    // возвращает в админку, а не показывает диалог выхода.
    val isChildPreview = topBackStackEntry?.let { entry ->
        entry.destination.hasRoute<ChildRoute>() &&
            runCatching { entry.toRoute<ChildRoute>().asParent }.getOrDefault(false)
    } == true
    var showExitDialog by remember { mutableStateOf(false) }
    val activity = LocalActivity.current
    BackHandler(enabled = isMainSection) {
        if (isChildPreview) {
            while (navController.popBackStack()) {
                // pop до пустого стека, затем чистый корень
            }
            navController.navigate(AdminRoute)
        } else {
            showExitDialog = true
        }
    }

    // Жизненный цикл синхронизации (Realtime + forceSync +
    // проверка обновлений) — в AppSessionEffects.
    AppSessionEffects(
        viewModel = viewModel,
        updateViewModel = updateViewModel,
        sessionStatus = sessionStatus
    )

    // Анонимная сессия (устройство ребёнка) не считается родительской:
    // в AdminRoute пускаем только пользователей с email.
    val isParentSession = (sessionStatus as? SessionStatus.Authenticated)
        ?.session?.user?.email?.isNotBlank() == true

    AppNavGraph(
        navController = navController,
        viewModel = viewModel,
        authViewModel = authViewModel,
        isParentSession = isParentSession,
        autoLoginChildId = autoLoginChildId,
        sessionStatus = sessionStatus
    )

    // Строки диалога выхода вычисляем здесь, а не внутри AlertDialog:
    // Dialog создаёт отдельное окно и может потерять локализованный контекст.
    val exitDialogTitle = stringResource(R.string.exit_dialog_title)
    val exitDialogMessage = stringResource(R.string.exit_dialog_message)
    val exitDialogConfirm = stringResource(R.string.exit_dialog_confirm)
    val exitDialogCancel = stringResource(R.string.action_cancel)

    if (showExitDialog) {
        ExitConfirmDialog(
            title = exitDialogTitle,
            message = exitDialogMessage,
            confirmText = exitDialogConfirm,
            cancelText = exitDialogCancel,
            onConfirm = {
                showExitDialog = false
                activity?.finishApp()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    UpdateDialog(
        state = updateState,
        onUpdate = { updateViewModel.startDownload() },
        onDismiss = { updateViewModel.dismiss() }
    )
}
