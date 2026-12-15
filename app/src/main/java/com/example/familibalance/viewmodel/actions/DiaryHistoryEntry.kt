package com.example.familibalance.viewmodel.actions

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.HistoryDetail
import com.example.familibalance.data.model.HistoryType
import com.example.familibalance.feature.child.planDiaryFines
import java.util.Locale

/**
 * Единая запись истории за дневник: одна строка «Дневник» с итоговой
 * суммой и раскрывающейся расшифровкой «что за что» ([HistoryData.details]).
 *
 * Раньше на один дневник создавалось до десятка отдельных записей
 * («Оценка 5» ×N, «Оценка 4», штрафы, множитель), и лента истории
 * разваливалась на строки, по которым не понять общей картины.
 *
 * Инвариант леджера: `amountValue` этой записи равен дельте баланса
 * (`grantedCoins − Σ штрафы`), а сумма `amountValue` всех строк
 * `details` равна тому же числу.
 *
 * @param grantedCoins монеты к начислению с учётом множителя и недельного лимита.
 * @param baseReward награда до множителя (diaryApprovedReward).
 */
internal fun buildDiaryHistoryEntry(
    profile: ChildProfileState,
    grantedCoins: Int,
    baseReward: Int,
    multiplier: Double,
    time: String,
    date: String
): HistoryData {
    val plan = planDiaryFines(profile)
    val total = grantedCoins - plan.total
    val details = mutableListOf<HistoryDetail>()

    // Оценки 5 и 4 — доход.
    if (profile.diaryCount5 > 0) {
        val sum = profile.baseDiaryFiveReward * profile.diaryCount5
        details += HistoryDetail("Оценка 5 ×${profile.diaryCount5}", "+$sum ₽", sum)
    }
    if (profile.diaryCount4 > 0) {
        val sum = GRADE4_REWARD * profile.diaryCount4
        details += HistoryDetail("Оценка 4 ×${profile.diaryCount4}", "+$sum ₽", sum)
    }

    // Штрафы по тройкам и двойкам — с фактическими суммами и расшифровкой.
    for (grade in listOf(3, 2)) {
        val lines = plan.lines.filter { it.grade == grade }
        if (lines.isEmpty()) continue
        // Одинаковые по эффекту штрафы собираем в одну строку с количеством.
        lines.groupBy { Triple(it.actual, it.shielded, it.discounted) }
            .values
            .forEach { group ->
                val sample = group.first()
                val n = group.size
                val sum = sample.actual * n
                val suffix = when {
                    sample.shielded -> " — 🛡 Щит честности"
                    sample.discounted -> " — скидка 50% за честное признание"
                    else -> " — штраф"
                }
                details += HistoryDetail(
                    title = "Оценка $grade ×$n$suffix",
                    amount = if (sum == 0) "0 ₽" else "-$sum ₽",
                    amountValue = -sum
                )
            }
    }

    // Множитель уровня/серии (и/или недельный лимит) — часть этой же награды.
    val bonus = grantedCoins - baseReward
    when {
        bonus > 0 -> details += HistoryDetail(
            title = "Бонус за уровень и серию ×${formatMultiplier(multiplier)}",
            amount = "+$bonus ₽",
            amountValue = bonus
        )
        bonus < 0 -> details += HistoryDetail(
            title = "Недельный лимит заработка",
            amount = "$bonus ₽",
            amountValue = bonus
        )
    }

    return HistoryData(
        title = "Дневник",
        time = time,
        date = date,
        amount = when {
            total > 0 -> "+$total ₽"
            total < 0 -> "$total ₽"
            else -> "0 ₽"
        },
        isIncome = total >= 0,
        category = "Дневник",
        type = HistoryType.DIARY_SUMMARY,
        amountValue = total,
        arg = null,
        details = details
    )
}

/** Награда за оценку «4» в дневнике (не настраивается). */
private const val GRADE4_REWARD = 30

private fun formatMultiplier(value: Double): String =
    String.format(Locale.US, "%.2f", value)
