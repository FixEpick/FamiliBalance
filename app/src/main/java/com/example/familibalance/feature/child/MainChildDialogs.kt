package com.example.familibalance.feature.child

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.familibalance.data.model.CashoutStatus
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.ParentGiftType
import com.example.familibalance.feature.child.components.BuyTimeBottomSheet
import com.example.familibalance.feature.child.components.CashOutDialog
import com.example.familibalance.feature.child.components.DreamGoalDialog
import com.example.familibalance.feature.child.components.ParentGiftCard
import com.example.familibalance.feature.child.components.XpLevelHistoryDialog
import com.example.familibalance.ui.theme.GlassBackground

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
@OptIn(ExperimentalMaterial3Api::class)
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
        ModalBottomSheet(
            onDismissRequest = onGiftsDismiss,
            containerColor = GlassBackground
        ) {
            ParentGiftCard(
                balance = child.balance,
                onSendGift = onSendGift,
                onInsufficientFunds = onInsufficientFunds,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
