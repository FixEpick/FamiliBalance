package com.example.familibalance.feature.child

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.familibalance.R
import com.example.familibalance.data.model.CashoutStatus
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.ParentGiftType
import com.example.familibalance.feature.child.components.BuyTimeBottomSheet
import com.example.familibalance.feature.child.components.CashOutDialog
import com.example.familibalance.feature.child.components.DreamGoalDialog
import com.example.familibalance.feature.child.components.DreamGoalMode
import com.example.familibalance.feature.child.components.DreamGoalSheet
import com.example.familibalance.feature.child.components.ParentGiftCard
import com.example.familibalance.feature.child.components.XpLevelHistoryDialog
import com.example.familibalance.ui.components.AppBottomSheet
import com.example.familibalance.viewmodel.actions.DreamMoneyResult

/**
 * Текст ошибки для результата операции с копилкой цели-мечты.
 * null — операция успешна, показывать нечего.
 */
internal fun dreamResultErrorRes(result: DreamMoneyResult): Int? = when (result) {
    DreamMoneyResult.SUCCESS -> null
    DreamMoneyResult.INVALID_AMOUNT -> R.string.dream_err_invalid_amount
    DreamMoneyResult.NOT_ENOUGH_BALANCE -> R.string.dream_err_not_enough_balance
    DreamMoneyResult.NOT_ENOUGH_SAVED -> R.string.dream_err_not_enough_saved
    DreamMoneyResult.NO_GOAL -> R.string.dream_err_no_goal
    DreamMoneyResult.GOAL_FULL -> R.string.dream_err_goal_full
    DreamMoneyResult.BUSY -> R.string.dream_err_busy
}

/** Верхние диалоги и шторки главного экрана ребёнка. */
@Composable
fun MainChildTopDialogs(
    child: ChildProfileState,
    showHonestCatScreen: Boolean,
    catAdmissionText: String,
    onCatAdmissionTextChange: (String) -> Unit,
    onHonestSend: () -> Unit,
    onHonestDismiss: () -> Unit,
    showDreamDialog: Boolean,
    onDreamConfirm: (String, Int) -> Unit,
    onDreamDismiss: () -> Unit,
    dreamSheetMode: DreamGoalMode? = null,
    dreamSheetError: String? = null,
    onDreamSheetConfirm: (Int) -> Unit = {},
    onDreamSheetDismiss: () -> Unit = {},
    showXpHistory: Boolean,
    onXpHistoryDismiss: () -> Unit,
    showBuyTimeSheet: Boolean,
    dailyLimit: Int,
    isProcessingAction: Boolean,
    onBuyTime: (Int, Int) -> Unit,
    onBuyTimeDismiss: () -> Unit
) {
    if (showHonestCatScreen) {
        HonestCatSheet(
            admissionText = catAdmissionText,
            onTextChange = onCatAdmissionTextChange,
            onSendClick = onHonestSend,
            onDismiss = onHonestDismiss
        )
    }

    if (showDreamDialog) {
        DreamGoalDialog(
            initialTitle = child.dreamTitle,
            initialTarget = child.dreamTarget,
            onConfirm = onDreamConfirm,
            onDismiss = onDreamDismiss
        )
    }

    if (dreamSheetMode != null) {
        DreamGoalSheet(
            mode = dreamSheetMode,
            dreamTitle = child.dreamTitle,
            dreamTarget = child.dreamTarget,
            dreamSaved = child.dreamSaved,
            balance = child.balance,
            isProcessing = isProcessingAction,
            errorText = dreamSheetError,
            onConfirm = onDreamSheetConfirm,
            onDismissRequest = onDreamSheetDismiss
        )
    }

    if (showXpHistory) {
        XpLevelHistoryDialog(
            child = child,
            onDismiss = onXpHistoryDismiss
        )
    }

    if (showBuyTimeSheet) {
        BuyTimeBottomSheet(
            currentBalance = child.balance,
            boughtMinutesToday = child.boughtMinutesToday,
            dailyLimit = dailyLimit,
            isProcessing = isProcessingAction,
            onBuyTime = onBuyTime,
            onDismissRequest = onBuyTimeDismiss
        )
    }
}

/** Нижние диалоги и шторки главного экрана ребёнка. */
@Composable
fun MainChildBottomDialogs(
    child: ChildProfileState,
    showCashOutDialog: Boolean,
    isProcessingAction: Boolean,
    onCashOutSubmit: (Int, String) -> Boolean,
    onCashOutDismiss: () -> Unit,
    showGiftsSheet: Boolean,
    onGiftsDismiss: () -> Unit,
    onSendGift: (ParentGiftType) -> Unit,
    onInsufficientFunds: () -> Unit
) {
    if (showCashOutDialog) {
        CashOutDialog(
            balance = child.balance,
            pendingTotal = child.cashoutRequests
                .filter { it.status == CashoutStatus.PENDING }
                .sumOf { it.amount },
            isProcessing = isProcessingAction,
            onSubmit = onCashOutSubmit,
            onDismiss = onCashOutDismiss
        )
    }

    if (showGiftsSheet) {
        AppBottomSheet(onDismissRequest = onGiftsDismiss) {
            ParentGiftCard(
                balance = child.balance,
                onSendGift = onSendGift,
                onInsufficientFunds = onInsufficientFunds
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
