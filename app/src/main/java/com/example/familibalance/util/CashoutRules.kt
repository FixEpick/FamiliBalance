package com.example.familibalance.util

import com.example.familibalance.data.model.CashoutRequest
import com.example.familibalance.data.model.CashoutStatus

/**
 * Правила заявок на вывод наличных (чистая логика без Android-зависимостей).
 *
 * Правило продукта: одновременно допускается только одна заявка
 * в статусе [CashoutStatus.PENDING]. Отклонённые заявки не блокируют
 * создание новой — ребёнок может отправить её, не закрывая баннер.
 */
sealed interface CashoutValidationError {
    /** Сумма не введена. */
    data object AmountRequired : CashoutValidationError

    /** Сумма равна нулю или отрицательная. */
    data object NotPositive : CashoutValidationError

    /** Сумма превышает свободный остаток с учётом ожидающих заявок. */
    data class ExceedsAvailable(val available: Int) : CashoutValidationError
}

/** Сумма всех заявок, ожидающих подтверждения родителя. */
fun pendingCashoutTotal(requests: List<CashoutRequest>): Int =
    requests.filter { it.status == CashoutStatus.PENDING }.sumOf { it.amount }

/** Есть ли заявка, которая уже ждёт подтверждения родителя. */
fun hasPendingCashout(requests: List<CashoutRequest>): Boolean =
    requests.any { it.status == CashoutStatus.PENDING }

/**
 * Свободный остаток для новой заявки:
 * баланс минус суммы уже ожидающих подтверждения заявок.
 * Никогда не бывает отрицательным.
 */
fun availableCashoutBalance(balance: Int, pendingTotal: Int): Int =
    (balance - pendingTotal).coerceAtLeast(0)

/** Валидация суммы, введённой в текстовом поле. */
fun validateCashoutAmount(amountText: String, available: Int): CashoutValidationError? =
    if (amountText.isBlank()) {
        CashoutValidationError.AmountRequired
    } else {
        validateCashoutAmountValue(amountText.toIntOrNull(), available)
    }

/** Валидация уже разобранной суммы (используется ViewModel). */
fun validateCashoutAmountValue(amount: Int?, available: Int): CashoutValidationError? = when {
    amount == null -> CashoutValidationError.AmountRequired
    amount <= 0 -> CashoutValidationError.NotPositive
    amount > available -> CashoutValidationError.ExceedsAvailable(available)
    else -> null
}
