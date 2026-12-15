package com.example.familibalance.feature.child.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.familibalance.R
import com.example.familibalance.data.model.QuestStatus

/**
 * Блок «Цели и время»: карточка мечты и покупка экранного времени.
 * Отступы и заголовок — единые для всего главного экрана.
 */
@Composable
fun ChildHomeGoalsSection(
    dreamTitle: String,
    dreamTarget: Int,
    dreamSaved: Int,
    isProcessingAction: Boolean,
    dreamCooldownDaysLeft: Int,
    boughtMinutesToday: Int,
    dailyLimit: Int,
    /** Лямбда-провайдер прогресса: анимация читается в Draw-фазе. */
    screenTimeProgress: () -> Float,
    canBuyTime: Boolean,
    onEditDream: () -> Unit,
    onDepositDream: () -> Unit,
    onWithdrawDream: () -> Unit,
    onClaimDream: () -> Unit,
    onBuyTime: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HomeSectionHeader(title = stringResource(R.string.home_goals_title))

        if (dreamTarget > 0) {
            DreamGoalCard(
                dreamTitle = dreamTitle,
                dreamTarget = dreamTarget,
                dreamSaved = dreamSaved,
                isProcessingAction = isProcessingAction,
                cooldownDaysLeft = dreamCooldownDaysLeft,
                onEdit = onEditDream,
                onDeposit = onDepositDream,
                onWithdraw = onWithdrawDream,
                onClaim = onClaimDream
            )
        } else {
            DreamGoalEmptyCard(onClick = onEditDream)
        }

        ScreenTimeCard(
            boughtMinutesToday = boughtMinutesToday,
            dailyLimit = dailyLimit,
            progress = screenTimeProgress,
            canBuyTime = canBuyTime,
            onBuyTime = onBuyTime
        )
    }
}

/** Блок «Ещё»: честное признание и подарки родителям. */
@Composable
fun ChildHomeMoreSection(
    showHonesty: Boolean,
    honestyStatus: QuestStatus,
    honestCooldownDaysLeft: Int,
    honestyTokens: Int,
    honestyShields: Int,
    balance: Int,
    onOpenHonesty: () -> Unit,
    onOpenGifts: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeSectionHeader(title = stringResource(R.string.home_more_title))

        if (showHonesty) {
            HonestCatEntry(
                status = honestyStatus,
                cooldownDaysLeft = honestCooldownDaysLeft,
                onOpen = onOpenHonesty,
                honestyTokens = honestyTokens,
                honestyShields = honestyShields
            )
        }

        ParentGiftEntry(
            balance = balance,
            onOpen = onOpenGifts
        )
    }
}
