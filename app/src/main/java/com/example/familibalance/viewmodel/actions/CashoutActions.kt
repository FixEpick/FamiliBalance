package com.example.familibalance.viewmodel.actions

import com.example.familibalance.MainViewModel
import com.example.familibalance.data.model.*
import com.example.familibalance.data.push.PushNotifier
import com.example.familibalance.util.*

/** Админ выдаёт наличные: обнуляет баланс, гасит все заявки на вывод и пишет в историю. */
fun MainViewModel.adminCashoutAll(userId: String) {
    if (!tryStartProcessingAction()) return
    try {
        val profile = familyRepository.getChild(userId) ?: return
        val updated = applyAdminCashoutAll(
            profile = profile,
            time = getCurrentTimeString(),
            date = getCurrentDateString()
        )
        // Не двигаем stateVersion, если выдача не изменила профиль.
        if (updated !== profile) updateChildProfile(updated)
    } finally {
        endProcessingAction()
    }
}

/** Админ выдаёт наличные частично: списывает сумму, пишет в историю. */
fun MainViewModel.adminCashoutAmount(userId: String, amount: Int) {
    if (!tryStartProcessingAction()) return
    try {
        val profile = familyRepository.getChild(userId) ?: return
        val result = applyAdminCashoutAmount(
            profile = profile,
            amount = amount,
            time = getCurrentTimeString(),
            date = getCurrentDateString()
        )
        if (result is CashoutApplyResult.Success) {
            updateChildProfile(result.profile)
        }
    } finally {
        endProcessingAction()
    }
}

/**
 * Создаёт заявку на вывод наличных.
 *
 * @return true — заявка создана; false — уже есть ожидающая заявка,
 * сумма превышает свободный остаток или операция уже выполняется.
 */
fun MainViewModel.createCashoutRequest(amount: Int, comment: String): Boolean {
    if (!tryStartProcessingAction()) return false
    try {
        val profile = familyRepository.getChild(familyRepository.selectedChildId) ?: return false

        // Правило: одна активная заявка. Отклонённые (REJECTED) не блокируют.
        if (hasPendingCashout(profile.cashoutRequests)) return false

        val availableBalance = availableCashoutBalance(
            balance = profile.balance,
            pendingTotal = pendingCashoutTotal(profile.cashoutRequests)
        )
        if (validateCashoutAmountValue(amount, availableBalance) != null) return false

        val request = CashoutRequest(
            amount = amount,
            comment = comment.ifBlank { SystemContent.DEFAULT_CASHOUT_COMMENT },
            timestamp = System.currentTimeMillis()
        )

        updateChildProfile(profile.copy(cashoutRequests = profile.cashoutRequests + request))
        PushNotifier.cashoutRequested(
            profile.parentUserId,
            profile.name,
            amount,
            RewardCurrency.symbolOf(profile.rewardCurrency)
        )
        return true
    } finally {
        endProcessingAction()
    }
}

/**
 * Одобряет заявку на вывод.
 *
 * @return true — заявка одобрена; false — заявка не найдена, уже обработана,
 * сумма превышает текущий баланс или операция уже выполняется.
 */
fun MainViewModel.approveCashoutRequest(childId: String, requestId: String): Boolean {
    if (!tryStartProcessingAction()) return false
    try {
        // childId обязателен: на устройстве админа selectedChildId может
        // указывать на другого ребёнка — заявка просто не находилась.
        val profile = familyRepository.getChild(childId) ?: return false
        val requestAmount = profile.cashoutRequests
            .firstOrNull { it.id == requestId }
            ?.amount
            ?: return false

        return when (
            val result = applyCashoutApproval(
                profile = profile,
                requestId = requestId,
                time = getCurrentTimeString(),
                date = getCurrentDateString()
            )
        ) {
            is CashoutApplyResult.Success -> {
                updateChildProfile(result.profile)
                PushNotifier.cashoutApproved(
                    childId,
                    requestAmount,
                    RewardCurrency.symbolOf(profile.rewardCurrency)
                )
                true
            }
            else -> false
        }
    } finally {
        endProcessingAction()
    }
}

fun MainViewModel.rejectCashoutRequest(childId: String, requestId: String, reason: String) {
    if (!tryStartProcessingAction()) return
    try {
        val profile = familyRepository.getChild(childId) ?: return
        val request = profile.cashoutRequests.firstOrNull { it.id == requestId } ?: return

        // Заявка остаётся в списке со статусом REJECTED: ребёнок видит
        // «❌ Заявка отклонена» + причину, пока не нажмёт «Понятно».
        val result = applyCashoutRejection(profile, requestId, reason)
        if (result is CashoutApplyResult.Success) {
            updateChildProfile(result.profile)
            PushNotifier.cashoutRejected(
                childId,
                request.amount,
                RewardCurrency.symbolOf(profile.rewardCurrency)
            )
        }
    } finally {
        endProcessingAction()
    }
}

/** Ребёнок закрыл окно с причиной отклонения — убираем заявку с главного экрана. */
fun MainViewModel.dismissRejectedCashoutRequest(childId: String, requestId: String) {
    if (!tryStartProcessingAction()) return
    try {
        val profile = familyRepository.getChild(childId) ?: return
        updateChildProfile(
            profile.copy(
                cashoutRequests = profile.cashoutRequests.filterNot {
                    it.id == requestId && it.status == CashoutStatus.REJECTED
                }
            )
        )
    } finally {
        endProcessingAction()
    }
}
