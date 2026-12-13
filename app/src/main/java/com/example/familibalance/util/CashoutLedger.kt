package com.example.familibalance.util

import com.example.familibalance.data.model.CashoutStatus
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.HistoryType

/**
 * Чистые операции над профилем ребёнка для заявок на вывод наличных.
 *
 * Вынесены из ViewModel, чтобы покрыть юнит-тестами главный инвариант:
 * сумма `historyItems.amountValue` равна изменению `balance`.
 */
sealed interface CashoutApplyResult {
    data class Success(val profile: ChildProfileState) : CashoutApplyResult
    data object RequestNotFound : CashoutApplyResult
    data object RequestNotPending : CashoutApplyResult
    data class InsufficientBalance(val balance: Int) : CashoutApplyResult
}

/** Сумма денежных записей истории (для проверки инварианта леджера). */
fun historyAmountSum(historyItems: List<HistoryData>): Int =
    historyItems.sumOf { it.amountValue ?: 0 }

/**
 * Одобрение заявки: списывает сумму с баланса, пишет расход в историю
 * и удаляет заявку из списка.
 */
fun applyCashoutApproval(
    profile: ChildProfileState,
    requestId: String,
    time: String,
    date: String
): CashoutApplyResult {
    val request = profile.cashoutRequests.firstOrNull { it.id == requestId }
        ?: return CashoutApplyResult.RequestNotFound
    if (request.status != CashoutStatus.PENDING) return CashoutApplyResult.RequestNotPending
    if (request.amount <= 0 || request.amount > profile.balance) {
        return CashoutApplyResult.InsufficientBalance(profile.balance)
    }

    return CashoutApplyResult.Success(
        profile.copy(
            balance = profile.balance - request.amount,
            historyItems = listOf(
                HistoryData(
                    title = "Вывод средств (${request.comment})",
                    time = time,
                    date = date,
                    amount = "-${request.amount} ₽",
                    isIncome = false,
                    category = "Вывод средств",
                    type = HistoryType.CASHOUT_REQUEST,
                    amountValue = -request.amount,
                    arg = request.comment
                )
            ) + profile.historyItems,
            cashoutRequests = profile.cashoutRequests.filterNot { it.id == requestId }
        )
    )
}

/** Отклонение заявки: статус REJECTED и причина. Баланс не меняется. */
fun applyCashoutRejection(
    profile: ChildProfileState,
    requestId: String,
    reason: String
): CashoutApplyResult {
    val request = profile.cashoutRequests.firstOrNull { it.id == requestId }
        ?: return CashoutApplyResult.RequestNotFound
    if (request.status != CashoutStatus.PENDING) return CashoutApplyResult.RequestNotPending

    return CashoutApplyResult.Success(
        profile.copy(
            cashoutRequests = profile.cashoutRequests.map {
                if (it.id == requestId) {
                    it.copy(
                        status = CashoutStatus.REJECTED,
                        rejectReason = reason.ifBlank { DEFAULT_REJECT_REASON }
                    )
                } else {
                    it
                }
            }
        )
    )
}

/**
 * Выдача всех наличных: баланс обнуляется, все заявки гасятся,
 * в историю пишется расход на полную сумму баланса.
 */
fun applyAdminCashoutAll(
    profile: ChildProfileState,
    time: String,
    date: String
): ChildProfileState {
    val amount = profile.balance
    if (amount <= 0) {
        return if (profile.cashoutRequests.isEmpty()) {
            profile
        } else {
            profile.copy(cashoutRequests = emptyList())
        }
    }

    return profile.copy(
        balance = 0,
        cashoutRequests = emptyList(),
        historyItems = listOf(
            adminCashoutHistory(profile.name, amount, time, date)
        ) + profile.historyItems
    )
}

/**
 * Частичная выдача наличных: списывает сумму и пишет расход в историю.
 * Если баланс обнулился — ожидающие заявки больше не могут быть одобрены,
 * поэтому гасим их.
 */
fun applyAdminCashoutAmount(
    profile: ChildProfileState,
    amount: Int,
    time: String,
    date: String
): CashoutApplyResult {
    if (amount <= 0 || amount > profile.balance) {
        return CashoutApplyResult.InsufficientBalance(profile.balance)
    }
    val newBalance = profile.balance - amount
    return CashoutApplyResult.Success(
        profile.copy(
            balance = newBalance,
            cashoutRequests = if (newBalance == 0) emptyList() else profile.cashoutRequests,
            historyItems = listOf(
                adminCashoutHistory(profile.name, amount, time, date)
            ) + profile.historyItems
        )
    )
}

/** Единая запись истории для выдачи наличных родителем. */
private fun adminCashoutHistory(
    childName: String,
    amount: Int,
    time: String,
    date: String
): HistoryData = HistoryData(
    title = "Выдача наличных папой ($childName)",
    time = time,
    date = date,
    amount = "-$amount ₽",
    isIncome = false,
    category = "Вывод средств",
    type = HistoryType.CASHOUT_GIVEN,
    amountValue = -amount,
    arg = childName
)

private const val DEFAULT_REJECT_REASON = "Требуется доработка"
