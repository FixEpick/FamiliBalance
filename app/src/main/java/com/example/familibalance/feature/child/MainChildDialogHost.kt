package com.example.familibalance.feature.child

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.familibalance.MainViewModel
import com.example.familibalance.ScreenTimePurchaseResult
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.feature.child.components.DreamGoalMode
import com.example.familibalance.viewmodel.actions.DreamMoneyResult
import com.example.familibalance.viewmodel.actions.addToDreamGoal
import com.example.familibalance.viewmodel.actions.createCashoutRequest
import com.example.familibalance.viewmodel.actions.sendParentGift
import com.example.familibalance.viewmodel.actions.setDreamGoal
import com.example.familibalance.viewmodel.actions.withdrawFromDreamGoal

/**
 * Состояние диалогов и шторок главного экрана ребёнка.
 * Вынесено из [MainChildScreen], чтобы экран оставался в лимите строк
 * (AGENTS.md §3) и не смешивал разметку с логикой открытия/закрытия.
 */
@Stable
internal class MainChildDialogState {
    var showHonestCat by mutableStateOf(false)
    var catAdmissionText by mutableStateOf("")
    var showDreamDialog by mutableStateOf(false)
    var dreamSheetMode by mutableStateOf<DreamGoalMode?>(null)
        private set
    var dreamSheetErrorRes by mutableStateOf<Int?>(null)
        private set
    var showXpHistory by mutableStateOf(false)
    var showCashOutDialog by mutableStateOf(false)
    var showGiftsSheet by mutableStateOf(false)
    var showBuyTimeSheet by mutableStateOf(false)

    /** Открывает шторку копилки в нужную сторону, сбрасывая старую ошибку. */
    fun openDreamSheet(mode: DreamGoalMode) {
        dreamSheetErrorRes = null
        dreamSheetMode = mode
    }

    fun closeDreamSheet() {
        dreamSheetMode = null
        dreamSheetErrorRes = null
    }

    /** Результат операции с копилкой: успех закрывает шторку, отказ показывает причину. */
    fun onDreamResult(result: DreamMoneyResult) {
        if (result == DreamMoneyResult.SUCCESS) closeDreamSheet()
        else dreamSheetErrorRes = dreamResultErrorRes(result)
    }
}

/** Верхние диалоги/шторки главного экрана ребёнка и обработка их действий. */
@Composable
internal fun MainChildTopDialogHost(
    child: ChildProfileState,
    viewModel: MainViewModel,
    dialogs: MainChildDialogState,
    isProcessingAction: Boolean,
    dailyLimit: Int
) {
    MainChildTopDialogs(
        child = child,
        showHonestCatScreen = dialogs.showHonestCat,
        catAdmissionText = dialogs.catAdmissionText,
        onCatAdmissionTextChange = { dialogs.catAdmissionText = it },
        onHonestSend = {
            viewModel.submitHonestAdmission(child.id, dialogs.catAdmissionText)
            dialogs.catAdmissionText = ""
            dialogs.showHonestCat = false
        },
        onHonestDismiss = { dialogs.showHonestCat = false },
        showDreamDialog = dialogs.showDreamDialog,
        onDreamConfirm = { title, target ->
            viewModel.setDreamGoal(child.id, title, target)
            dialogs.showDreamDialog = false
        },
        onDreamDismiss = { dialogs.showDreamDialog = false },
        dreamSheetMode = dialogs.dreamSheetMode,
        dreamSheetError = dialogs.dreamSheetErrorRes?.let { stringResource(it) },
        onDreamSheetConfirm = { amount ->
            val result = when (dialogs.dreamSheetMode) {
                DreamGoalMode.WITHDRAW -> viewModel.withdrawFromDreamGoal(child.id, amount)
                else -> viewModel.addToDreamGoal(child.id, amount)
            }
            dialogs.onDreamResult(result)
        },
        onDreamSheetDismiss = { dialogs.closeDreamSheet() },
        showXpHistory = dialogs.showXpHistory,
        onXpHistoryDismiss = { dialogs.showXpHistory = false },
        showBuyTimeSheet = dialogs.showBuyTimeSheet,
        dailyLimit = dailyLimit,
        isProcessingAction = isProcessingAction,
        onBuyTime = { cost, minutes ->
            // Шторку закрываем только при успешной покупке: при отказе она
            // остаётся открытой и показывает причину (баланс/лимит) свежими данными.
            val result = viewModel.buyScreenTime(child.id, cost, minutes)
            if (result == ScreenTimePurchaseResult.SUCCESS) {
                dialogs.showBuyTimeSheet = false
            }
        },
        onBuyTimeDismiss = { dialogs.showBuyTimeSheet = false }
    )
}

/** Нижние диалоги/шторки главного экрана: вывод наличных и подарки родителям. */
@Composable
internal fun MainChildBottomDialogHost(
    child: ChildProfileState,
    viewModel: MainViewModel,
    dialogs: MainChildDialogState,
    isProcessingAction: Boolean,
    giftNoFundsText: String,
    onToast: (String) -> Unit
) {
    MainChildBottomDialogs(
        child = child,
        showCashOutDialog = dialogs.showCashOutDialog,
        isProcessingAction = isProcessingAction,
        onCashOutSubmit = { amount, comment ->
            val success = viewModel.createCashoutRequest(amount, comment)
            if (success) dialogs.showCashOutDialog = false
            success
        },
        onCashOutDismiss = { dialogs.showCashOutDialog = false },
        showGiftsSheet = dialogs.showGiftsSheet,
        onGiftsDismiss = { dialogs.showGiftsSheet = false },
        onSendGift = { gift ->
            if (!viewModel.sendParentGift(child.id, gift.name)) {
                onToast(giftNoFundsText)
            }
        },
        onInsufficientFunds = { onToast(giftNoFundsText) }
    )
}
