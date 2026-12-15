package com.example.familibalance.feature.child

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestStatus

/**
 * Один штраф за оценку дневника с учётом щитов честности и скидки
 * за честное признание — то, что РЕАЛЬНО спишется при «Забрать».
 */
data class DiaryFineLine(
    /** Оценка, за которую штраф: 3 или 2. */
    val grade: Int,
    /** Номинал штрафа (20 за тройку, 50 за двойку). */
    val base: Int,
    /** Сколько реально спишется (0 — сработал Щит честности). */
    val actual: Int,
    /** Штраф погашен Щитом честности. */
    val shielded: Boolean,
    /** К штрафу применена скидка 50% за честное признание. */
    val discounted: Boolean
)

/** Прогноз всех штрафов дневника: строки, итог и остаток щитов. */
data class DiaryFinePlan(
    val lines: List<DiaryFineLine>,
    /** Сколько всего реально спишется. */
    val total: Int,
    /** Сколько щитов останется после применения штрафов. */
    val shieldsLeft: Int
) {
    /** Сколько щитов сгорит на этих штрафах. */
    val usedShields: Int get() = lines.count { it.shielded }

    /** Сработала ли скидка 50% за честное признание (одноразовая). */
    val discountUsed: Boolean get() = lines.any { it.discounted }

    /** Был ли реальный штраф (значит, серия без штрафов обнуляется). */
    val resetsStreak: Boolean get() = lines.any { !it.shielded }
}

/**
 * Считает ФАКТИЧЕСКИЕ штрафы за оценки дневника ровно в том же порядке,
 * в котором их применяет claimQuestReward (сначала тройки, потом двойки):
 *  - активный Щит честности гасит штраф целиком (0 ₽) и тратится;
 *  - скидка 50% за одобренное честное признание срабатывает ОДИН раз;
 *  - иначе списывается полный номинал.
 *
 * Чистая функция — используется и в отчёте ребёнку, и в тестах
 * (сверка «прогноз == факт» с applyFineInternal).
 */
fun planDiaryFines(
    count3: Int,
    count2: Int,
    shields: Int,
    honestDiscountActive: Boolean
): DiaryFinePlan {
    var leftShields = shields.coerceAtLeast(0)
    var hasDiscount = honestDiscountActive
    val lines = mutableListOf<DiaryFineLine>()

    fun add(count: Int, grade: Int, base: Int) {
        repeat(count.coerceAtLeast(0)) {
            when {
                leftShields > 0 -> {
                    leftShields--
                    lines += DiaryFineLine(grade, base, 0, shielded = true, discounted = false)
                }
                hasDiscount -> {
                    // Скидка за честное признание одноразовая.
                    hasDiscount = false
                    val actual = base / 2
                    lines += DiaryFineLine(grade, base, actual, shielded = false, discounted = true)
                }
                else -> lines += DiaryFineLine(grade, base, base, shielded = false, discounted = false)
            }
        }
    }

    add(count3, 3, 20)
    add(count2, 2, 50)
    return DiaryFinePlan(lines, lines.sumOf { it.actual }, leftShields)
}

/** Прогноз штрафов по текущему профилю ребёнка. */
fun planDiaryFines(child: ChildProfileState): DiaryFinePlan = planDiaryFines(
    count3 = child.diaryCount3,
    count2 = child.diaryCount2,
    shields = child.honestyShields,
    honestDiscountActive = child.honestAdmissionStatus == QuestStatus.APPROVED
)
