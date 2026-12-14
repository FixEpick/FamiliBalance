package com.example.familibalance.viewmodel.actions

import com.example.familibalance.MainViewModel
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.HistoryType
import com.example.familibalance.util.getCurrentDateString
import com.example.familibalance.util.getCurrentTimeString

/**
 * Результат операции с копилкой цели-мечты.
 * Нужен UI, чтобы показать ребёнку понятную причину отказа.
 */
enum class DreamMoneyResult {
    SUCCESS,
    /** Сумма не положительная. */
    INVALID_AMOUNT,
    /** Не хватает свободных денег в кошельке. */
    NOT_ENOUGH_BALANCE,
    /** В копилке меньше, чем ребёнок хочет вернуть. */
    NOT_ENOUGH_SAVED,
    /** Цель не задана (или профиль не найден). */
    NO_GOAL,
    /** Цель уже накоплена полностью — откладывать больше некуда. */
    GOAL_FULL,
    /** Денежная операция уже выполняется. */
    BUSY
}

/**
 * Сколько реально можно переложить в копилку: не больше запрошенного,
 * не больше свободного баланса и не больше остатка до цели.
 *
 * Чистая функция — покрывается JVM-тестами (см. DreamGoalTest).
 */
fun dreamDepositAmount(balance: Int, saved: Int, target: Int, wanted: Int): Int =
    minOf(
        wanted.coerceAtLeast(0),
        balance.coerceAtLeast(0),
        (target - saved).coerceAtLeast(0)
    )

/** Запись истории о переводе денег в копилку (денежная: amountValue < 0). */
internal fun dreamDepositEntry(title: String, amount: Int, time: String, date: String): HistoryData =
    HistoryData(
        title = "Отложено на мечту: $title",
        time = time,
        date = date,
        amount = "-$amount ₽",
        isIncome = false,
        category = "Цели/Мечты",
        type = HistoryType.DREAM_DEPOSIT,
        amountValue = -amount,
        arg = title
    )

/** Запись истории о возврате денег из копилки в свободный баланс. */
internal fun dreamWithdrawEntry(
    title: String,
    amount: Int,
    time: String,
    date: String,
    isGoalReset: Boolean = false
): HistoryData =
    HistoryData(
        title = if (isGoalReset) "Возврат из мечты: $title" else "Возвращено из мечты: $title",
        time = time,
        date = date,
        amount = "+$amount ₽",
        isIncome = true,
        category = "Цели/Мечты",
        type = HistoryType.DREAM_WITHDRAW,
        amountValue = amount,
        arg = title
    )

/**
 * Ребёнок откладывает деньги на цель-мечту.
 *
 * Деньги уходят из свободного баланса и приходят в копилку:
 * balance -= actual, dreamSaved += actual. В историю пишется денежная
 * запись с amountValue = -actual, поэтому инвариант
 * balance = balanceBase + Σ amountValue сохраняется.
 */
fun MainViewModel.addToDreamGoal(userId: String, amount: Int): DreamMoneyResult {
    if (amount <= 0) return DreamMoneyResult.INVALID_AMOUNT
    if (!tryStartProcessingAction()) return DreamMoneyResult.BUSY
    try {
        val profile = familyRepository.getChild(userId) ?: return DreamMoneyResult.NO_GOAL
        if (profile.dreamTarget <= 0) return DreamMoneyResult.NO_GOAL
        val remaining = (profile.dreamTarget - profile.dreamSaved).coerceAtLeast(0)
        if (remaining <= 0) return DreamMoneyResult.GOAL_FULL
        if (profile.balance < amount) return DreamMoneyResult.NOT_ENOUGH_BALANCE
        val actual = dreamDepositAmount(
            balance = profile.balance,
            saved = profile.dreamSaved,
            target = profile.dreamTarget,
            wanted = amount
        )
        if (actual <= 0) return DreamMoneyResult.NOT_ENOUGH_BALANCE
        val time = getCurrentTimeString()
        val date = getCurrentDateString()
        updateChildProfile(
            profile.copy(
                balance = profile.balance - actual,
                dreamSaved = profile.dreamSaved + actual,
                historyItems = listOf(
                    dreamDepositEntry(profile.dreamTitle, actual, time, date)
                ) + profile.historyItems
            )
        )
        return DreamMoneyResult.SUCCESS
    } finally {
        endProcessingAction()
    }
}

/**
 * Ребёнок возвращает деньги из копилки в свободный баланс.
 * balance += amount, dreamSaved -= amount, история — DREAM_WITHDRAW.
 */
fun MainViewModel.withdrawFromDreamGoal(userId: String, amount: Int): DreamMoneyResult {
    if (amount <= 0) return DreamMoneyResult.INVALID_AMOUNT
    if (!tryStartProcessingAction()) return DreamMoneyResult.BUSY
    try {
        val profile = familyRepository.getChild(userId) ?: return DreamMoneyResult.NO_GOAL
        if (profile.dreamTarget <= 0 && profile.dreamSaved <= 0) return DreamMoneyResult.NO_GOAL
        if (profile.dreamSaved < amount) return DreamMoneyResult.NOT_ENOUGH_SAVED
        val time = getCurrentTimeString()
        val date = getCurrentDateString()
        updateChildProfile(
            profile.copy(
                balance = profile.balance + amount,
                dreamSaved = profile.dreamSaved - amount,
                historyItems = listOf(
                    dreamWithdrawEntry(profile.dreamTitle, amount, time, date)
                ) + profile.historyItems
            )
        )
        return DreamMoneyResult.SUCCESS
    } finally {
        endProcessingAction()
    }
}

/**
 * Одноразовая миграция старого прогресса цели-мечты на раздельные
 * «свободный баланс / копилка».
 *
 * Раньше прогресс цели считался от общего баланса. Если у профиля есть цель,
 * копилка пуста и в истории ещё нет ни одного перевода в копилку — считаем
 * профиль «старым» и перекладываем min(balance, dreamTarget) в копилку.
 *
 * Идемпотентно: после миграции появляется запись DREAM_DEPOSIT (или
 * перекладывать нечего), поэтому повторный вызов ничего не делает.
 */
fun MainViewModel.migrateDreamSavingsIfNeeded(userId: String) {
    val profile = familyRepository.getChild(userId) ?: return
    if (profile.dreamTarget <= 0 || profile.dreamSaved > 0) return
    if (profile.historyItems.any { it.type == HistoryType.DREAM_DEPOSIT }) return
    val amount = minOf(profile.balance, profile.dreamTarget)
    if (amount <= 0) return
    addToDreamGoal(userId, amount)
}
