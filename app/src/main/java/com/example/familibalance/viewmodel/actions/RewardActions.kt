package com.example.familibalance.viewmodel.actions

import com.example.familibalance.MainViewModel
import com.example.familibalance.*
import com.example.familibalance.data.model.*
import com.example.familibalance.data.push.PushNotifier
import com.example.familibalance.data.storage.*
import com.example.familibalance.util.*

/**
 * Ребёнок (или родитель) задаёт/меняет цель-мечту.
 *
 * Если новая цель меньше уже накопленного, излишек возвращается
 * в свободный баланс с денежной записью истории — деньги не «зависают»
 * в копилке. Инвариант balance = balanceBase + Σ amountValue сохраняется.
 */
fun MainViewModel.setDreamGoal(userId: String, title: String, target: Int) {
    val profile = familyRepository.getChild(userId) ?: return
    if (target <= 0) return

    val newTitle = title.ifBlank { profile.dreamTitle }
    val keptSaved = profile.dreamSaved.coerceAtMost(target)
    val excess = profile.dreamSaved - keptSaved
    val time = getCurrentTimeString()
    val date = getCurrentDateString()
    val entries = if (excess > 0) {
        listOf(dreamWithdrawEntry(newTitle, excess, time, date, isGoalReset = true))
    } else {
        emptyList()
    }

    updateChildProfile(
        profile.copy(
            dreamTitle = newTitle,
            dreamTarget = target,
            dreamSetDate = date,
            dreamSaved = keptSaved,
            balance = profile.balance + excess,
            historyItems = entries + profile.historyItems
        )
    )
}

/**
 * Закрытие цели-мечты: ребёнок «забирает» накопленное.
 *
 * Копилка обнуляется, цель сбрасывается, а balance НЕ меняется:
 * деньги уже выведены из свободного баланса при пополнении копилки
 * (каждое пополнение — денежная запись DREAM_DEPOSIT). Если в копилке
 * оказалось больше цели (например, цель уменьшили), излишек возвращается
 * в свободный баланс. В историю пишется немонетарная запись DREAM_CLAIMED.
 */
fun MainViewModel.claimDreamGoal(userId: String) {
    if (!tryStartProcessingAction()) return
    try {
        val profile = familyRepository.getChild(userId) ?: return

        val target = profile.dreamTarget
        if (target <= 0 || profile.dreamSaved < target) {
            return
        }

        val claimedDreamTitle = profile.dreamTitle
        val leftover = (profile.dreamSaved - target).coerceAtLeast(0)
        val time = getCurrentTimeString()
        val date = getCurrentDateString()
        val entries = buildList {
            if (leftover > 0) {
                add(dreamWithdrawEntry(claimedDreamTitle, leftover, time, date))
            }
            add(
                HistoryData(
                    title = "Мечта получена: $claimedDreamTitle",
                    time = time,
                    date = date,
                    amount = "",
                    isIncome = true,
                    category = "Цели/Мечты",
                    type = HistoryType.DREAM_CLAIMED,
                    amountValue = null,
                    arg = claimedDreamTitle
                )
            )
        }

        val updated = profile.copy(
            balance = profile.balance + leftover,
            dreamSaved = 0,
            dreamTitle = "",
            dreamTarget = 0,
            dreamSetDate = "",
            historyItems = entries + profile.historyItems
        )

        PushNotifier.dreamReached(profile.parentUserId, profile.name, claimedDreamTitle, target, RewardCurrency.symbolOf(profile.rewardCurrency))

        updateChildProfile(updated)
    } finally {
        endProcessingAction()
    }
}
