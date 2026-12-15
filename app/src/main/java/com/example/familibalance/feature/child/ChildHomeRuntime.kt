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
import com.example.familibalance.ui.components.OffsetRef
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.getCurrentDateString
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Состояние визуальных эффектов главного экрана: позиция бейджа баланса,
 * летящие монеты и конфетти. Вынесено из экрана, чтобы MainChildScreen
 * оставался компактным.
 */
@Stable
class ChildHomeEffectsState internal constructor(
    private val context: Context,
    private val haptic: HapticFeedback
) {
    /**
     * Позиция бейджа баланса для полёта монетки.
     *
     * Не Compose-state: обновляется в layout-фазе (onGloballyPositioned)
     * и читается только в момент запуска полёта. Иначе прокрутка главного
     * экрана инвалидировала бы весь MainChildScreen на каждом кадре.
     */
    val balanceBadgePosition = OffsetRef()

    var activeCoinFlights by mutableStateOf<List<CoinFlightData>>(emptyList())
        private set

    var confettiTrigger by mutableIntStateOf(0)
        private set

    fun updateBadgePosition(position: Offset) {
        balanceBadgePosition.value = position
    }

    fun launchConfetti() {
        confettiTrigger++
    }

    fun dismissConfetti() {
        confettiTrigger = 0
    }

    /** Запускает монетку к бейджу баланса и звук награды. */
    fun triggerCoinFlight(buttonOffset: Offset, onComplete: () -> Unit) {
        confettiTrigger++
        FeedbackManager.playLevelUp(context, haptic)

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

/**
 * Создаёт состояние эффектов и подписывается на события ViewModel:
 * level-up и отправленный подарок родителю.
 */
@Composable
fun rememberChildHomeEffects(
    viewModel: MainViewModel,
    context: Context,
    haptic: HapticFeedback
): ChildHomeEffectsState {
    val state = remember(context, haptic) { ChildHomeEffectsState(context, haptic) }

    val levelUpEvent by viewModel.levelUpEvent.collectAsStateWithLifecycle()
    LaunchedEffect(levelUpEvent) {
        if (levelUpEvent != null) {
            state.launchConfetti()
            FeedbackManager.playLevelUp(context, haptic)
            viewModel.consumeLevelUpEvent()
        }
    }

    val parentGiftEvent by viewModel.parentGiftEvent.collectAsStateWithLifecycle()
    LaunchedEffect(parentGiftEvent) {
        if (parentGiftEvent != null) {
            state.launchConfetti()
            FeedbackManager.playCoin(context, haptic)
            viewModel.consumeParentGiftEvent()
        }
    }

    LaunchedEffect(state.confettiTrigger) {
        if (state.confettiTrigger > 0) {
            delay(2500)
            state.dismissConfetti()
        }
    }

    return state
}

/**
 * Сбрасывает купленные минуты экранного времени при смене дня.
 * Хронологическое сравнение защищает от отката часового пояса.
 */
@Composable
fun DailyScreenTimeResetEffect(
    viewModel: MainViewModel,
    childId: String
) {
    var lastRecordedDate by remember(childId) { mutableStateOf(getCurrentDateString()) }
    val currentDate = getCurrentDateString()

    LaunchedEffect(currentDate, childId) {
        val fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")
        val lastParsed = runCatching { LocalDate.parse(lastRecordedDate, fmt) }.getOrNull()
        val currentParsed = runCatching { LocalDate.parse(currentDate, fmt) }.getOrNull()
        if (currentParsed != null && (lastParsed == null || currentParsed.isAfter(lastParsed))) {
            viewModel.resetDailyScreenTime(childId)
            lastRecordedDate = currentDate
        }
    }
}
