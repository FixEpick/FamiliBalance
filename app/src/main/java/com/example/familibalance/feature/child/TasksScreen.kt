package com.example.familibalance.feature.child

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.feature.child.components.BonusChestDialog
import com.example.familibalance.feature.child.components.CoinFlightOverlay
import com.example.familibalance.ui.components.ConfettiOverlay
import com.example.familibalance.ui.components.MiniBalanceBar
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.viewmodel.actions.*

/**
 * Экран заданий ребёнка: состояние, эффекты и доставка фото.
 * Список и diary-логика вынесены в [TasksList] и [DiaryTaskCard].
 */
@Composable
fun TasksScreen(
    modifier: Modifier = Modifier,
    onScrollToRules: () -> Unit = {},
    /** Ключ задания из превью на главной — к нему нужно сразу перейти. */
    pendingTaskKey: String? = null,
    /** Вызывается после того, как переход выполнен (ключ можно сбросить). */
    onPendingTaskHandled: () -> Unit = {},
    viewModel: MainViewModel
) {
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val isProcessingAction by viewModel.isProcessingAction.collectAsStateWithLifecycle()
    val child = familyState.children[familyState.selectedChildId]
        ?: familyState.children.values.firstOrNull()
    if (child == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.admin_no_data),
                color = TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val effects = rememberTasksEffects(viewModel, context, haptic)

    var activeDeliveryKey by rememberSaveable { mutableStateOf<String?>(null) }
    val activeDeliveryQuest = rememberQuestDeliveryTarget(child, activeDeliveryKey)

    fun executeQuest(key: String) {
        when {
            key == "closet" || key == "room" || key == "diary" -> {
                activeDeliveryKey = key
            }
            key.startsWith("bonus:") -> {
                val id = key.removePrefix("bonus:")
                val quest = child.bonusQuests.firstOrNull { it.id == id }
                if (quest?.requiresPhoto == true) {
                    activeDeliveryKey = key
                } else if (quest != null) {
                    effects.triggerCoinFlight(Offset.Zero) {
                        viewModel.submitBonusQuestByChild(child.id, quest.id, null, "")
                    }
                }
            }
            key.startsWith("custom:") -> {
                val id = key.removePrefix("custom:")
                val quest = child.customQuests.firstOrNull { it.id == id }
                if (quest?.requiresPhoto == true) {
                    activeDeliveryKey = key
                } else if (quest != null) {
                    effects.triggerCoinFlight(Offset.Zero) {
                        viewModel.submitCustomQuestPhoto(child.id, quest.id, "", "")
                    }
                }
            }
        }
    }

    fun claimQuest(key: String, offset: Offset) {
        when {
            key == "closet" -> effects.triggerCoinFlight(offset) {
                viewModel.claimQuestReward(child.id, "closet")
            }
            key == "room" -> effects.triggerCoinFlight(offset) {
                viewModel.claimQuestReward(child.id, "room")
            }
            key == "diary" -> effects.triggerCoinFlight(offset) {
                viewModel.claimQuestReward(child.id, "diary")
            }
            key.startsWith("bonus:") -> effects.triggerCoinFlight(offset) {
                viewModel.claimBonusQuestReward(child.id, key.removePrefix("bonus:"))
            }
            key.startsWith("custom:") -> effects.triggerCoinFlight(offset) {
                viewModel.claimCustomQuestReward(child.id, key.removePrefix("custom:"))
            }
        }
    }

    val listState = rememberLazyListState()

    // Переход с главной в конкретное задание:
    // доступное — сразу открываем экран отправки, остальные —
    // прокручиваем список к нужной карточке.
    LaunchedEffect(pendingTaskKey) {
        val key = pendingTaskKey ?: return@LaunchedEffect
        if (questStatusForKey(child, key) == QuestStatus.AVAILABLE) {
            executeQuest(key)
        } else {
            tasksListIndexOf(child, key)?.let { listState.animateScrollToItem(it) }
        }
        onPendingTaskHandled()
    }

    if (activeDeliveryQuest != null) {
        val target = activeDeliveryQuest
        QuestDeliveryScreen(
            questName = target.displayName,
            rewardText = target.rewardText,
            photoRequired = target.requiresPhoto,
            initialPhotoUrl = target.initialPhotoUrl,
            initialComment = target.initialComment,
            questDescription = target.questDescription,
            onSendClick = { comment, photoUri ->
                val photoUrl = photoUri?.toString()
                when (target.key) {
                    "closet", "room", "diary" -> {
                        viewModel.submitQuestForReview(child.id, target.key, photoUrl, comment)
                    }
                    else -> when {
                        target.key.startsWith("bonus:") -> viewModel.submitBonusQuestByChild(
                            child.id,
                            target.key.removePrefix("bonus:"),
                            photoUri,
                            comment
                        )
                        target.key.startsWith("custom:") -> viewModel.submitCustomQuestPhoto(
                            child.id,
                            target.key.removePrefix("custom:"),
                            photoUrl.orEmpty(),
                            comment
                        )
                    }
                }
                effects.launchConfetti()
                activeDeliveryKey = null
            },
            onBackClick = { activeDeliveryKey = null },
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        MiniBalanceBar(balance = child.balance)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            TasksList(
                child = child,
                isProcessingAction = isProcessingAction,
                listState = listState,
                onExecuteQuest = { executeQuest(it) },
                onClaimQuest = { key, offset -> claimQuest(key, offset) },
                modifier = Modifier.fillMaxSize()
            )

            CoinFlightOverlay(
                flights = effects.activeCoinFlights,
                badgePosition = Offset.Zero,
                onFlightFinished = { flight -> flight.onFinished() }
            )
            if (effects.confettiTrigger > 0) {
                ConfettiOverlay(
                    trigger = effects.confettiTrigger,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    effects.bonusChestReward?.let { reward ->
        BonusChestDialog(
            reward = reward,
            onDismiss = { effects.dismissBonusChest() }
        )
    }
}
