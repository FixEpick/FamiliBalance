package com.example.familibalance.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.familibalance.R
import com.example.familibalance.ui.components.CyberBackground
import com.example.familibalance.ui.components.ExitConfirmDialog
import com.example.familibalance.util.finishApp

/**
 * Онбординг: выбор роли, затем живые слайды возможностей
 * и финальная кнопка «Начать». Завершение обрабатывает вызывающий код.
 *
 * Реализация разделена на [OnboardingRoleSelect] и [OnboardingPager],
 * чтобы файл оставался компактным.
 */
@Composable
fun OnboardingScreen(
    onParentClick: () -> Unit,
    onChildClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var role by remember { mutableStateOf<OnboardingRole?>(null) }
    val activity = LocalActivity.current
    var showExitDialog by remember { mutableStateOf(false) }

    // На экране выбора роли системная «Назад» — диалог выхода.
    // На слайдах навигацией занимается OnboardingPager.
    BackHandler(enabled = role == null) { showExitDialog = true }

    Box(modifier = modifier.fillMaxSize()) {
        CyberBackground()

        // Контент начинается строго под системным статус-баром: там рисуется
        // непрозрачная полоса (SystemStatusBarScrim), и кнопка выбора языка
        // больше не прячется за ней.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (val currentRole = role) {
                null -> OnboardingRoleSelect(
                    onParentClick = { role = OnboardingRole.Parent },
                    onChildClick = { role = OnboardingRole.Child }
                )
                else -> OnboardingPager(
                    slides = onboardingSlidesFor(currentRole),
                    onFinish = {
                        if (currentRole == OnboardingRole.Parent) onParentClick() else onChildClick()
                    },
                    onFirstPageBack = { role = null },
                    onExitRequest = { showExitDialog = true }
                )
            }
        }

        if (showExitDialog) {
            ExitConfirmDialog(
                title = stringResource(R.string.exit_dialog_title),
                message = stringResource(R.string.exit_dialog_message),
                confirmText = stringResource(R.string.exit_dialog_confirm),
                cancelText = stringResource(R.string.action_cancel),
                onConfirm = {
                    showExitDialog = false
                    activity?.finishApp()
                },
                onDismiss = { showExitDialog = false }
            )
        }
    }
}
