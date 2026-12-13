package com.example.familibalance.feature.child

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familibalance.MainViewModel
import com.example.familibalance.feature.child.components.CoinFlightData
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.GamificationEngine
import kotlinx.coroutines.delay

/**
 * Визуальные эффекты и события экрана заданий: монеты, конфетти
 * и бонусный сундук. Вынесено из TasksScreen для компактности.
 */
@Stable
internal class TasksEffectsState(
    private val context: Context,
    private val haptic: HapticFeedback
) {
    var activeCoinFlights by mutableStateOf<List<CoinFlightData>>(emptyList())
        private set

    var confettiTrigger by mutableIntStateOf(0)
        private set

    var bonusChestReward by mutableStateOf<GamificationEngine.BonusChestReward?>(null)
        private set

    fun launchConfetti() {
        confettiTrigger++
    }

    fun dismissConfetti() {
        confettiTrigger = 0
    }

    fun showBonusChest(reward: GamificationEngine.BonusChestReward) {
        bonusChestReward = reward
    }

    fun dismissBonusChest() {
        bonusChestReward = null
    }

    fun triggerCoinFlight(buttonOffset: Offset, onComplete: () -> Unit) {
        confettiTrigger++
        FeedbackManager.playCoin(context, haptic)

        lateinit var flight: CoinFlightData
        flight = CoinFlightData(
            startX = if (buttonOffset != Offset.Zero) buttonOffset.x else 200f,
            startY = if (buttonOffset != Offset.Zero) buttonOffset.y else 500f,
            onFinished = {
                onComplete()
                activeCoinFlights = activeCoinFlights.filter { it != flight }
            }
        )
        activeCoinFlights = activeCoinFlights + flight
    }
}

@Composable
internal fun rememberTasksEffects(
    viewModel: MainViewModel,
    context: Context,
    haptic: HapticFeedback
): TasksEffectsState {
    val state = remember(context, haptic) { TasksEffectsState(context, haptic) }

    val levelUpEvent by viewModel.levelUpEvent.collectAsStateWithLifecycle()
    LaunchedEffect(levelUpEvent) {
        if (levelUpEvent != null) {
            state.launchConfetti()
            FeedbackManager.playLevelUp(context, haptic)
            viewModel.consumeLevelUpEvent()
        }
    }

    val bonusChestEvent by viewModel.bonusChestEvent.collectAsStateWithLifecycle()
    LaunchedEffect(bonusChestEvent) {
        val reward = bonusChestEvent ?: return@LaunchedEffect
        state.showBonusChest(reward)
        state.launchConfetti()
        FeedbackManager.playCoin(context, haptic)
        viewModel.consumeBonusChestEvent()
    }

    LaunchedEffect(state.confettiTrigger) {
        if (state.confettiTrigger > 0) {
            delay(2500)
            state.dismissConfetti()
        }
    }

    return state
}
