package com.example.familibalance.feature.child

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.ui.components.TaskCard
import com.example.familibalance.util.currencyString
import com.example.familibalance.util.systemDesc
import com.example.familibalance.util.systemTitle

/** Штраф за оценки 3 и 2 в дневнике. */
internal fun diaryFines(count3: Int, count2: Int): Int = 20 * count3 + 50 * count2

/** Итог к начислению за дневник с учётом штрафных оценок. */
internal fun diaryNetReward(approvedReward: Int, count3: Int, count2: Int): Int =
    approvedReward - diaryFines(count3, count2)

/** Показывать ли родительский отчёт по оценкам. */
internal fun shouldShowDiaryReport(
    status: QuestStatus,
    count5: Int,
    count4: Int,
    count3: Int,
    count2: Int
): Boolean = status == QuestStatus.READY_TO_CLAIM &&
    (count5 + count4 + count3 + count2) > 0

/** Карточка дневника с отчётом по оценкам и кнопкой получения награды. */
@Composable
internal fun DiaryTaskCard(
    child: ChildProfileState,
    isProcessingAction: Boolean,
    onExecute: () -> Unit,
    onClaim: (Offset) -> Unit
) {
    // Фактические штрафы с учётом щитов честности и скидки 50% —
    // ровно то, что спишет claimQuestReward.
    val finePlan = planDiaryFines(child)
    val netReward = child.diaryApprovedReward - finePlan.total
    val claimText = if (netReward >= 0) {
        currencyString(R.string.tasks_claim_reward, netReward)
    } else {
        currencyString(R.string.tasks_claim_reward_neg, netReward)
    }
    val reportText = if (
        shouldShowDiaryReport(
            status = child.diaryStatus,
            count5 = child.diaryCount5,
            count4 = child.diaryCount4,
            count3 = child.diaryCount3,
            count2 = child.diaryCount2
        )
    ) {
        buildDiaryReport(child, netReward, finePlan)
    } else {
        null
    }

    TaskCard(
        icon = com.example.familibalance.ui.theme.CloudIconType.DIARY,
        title = systemTitle(child.diaryTitle),
        description = systemDesc(child.diaryDesc),
        reward = currencyString(R.string.tasks_diary_reward),
        frequencyBadge = builtInFreqBadge(child.diaryFrequency),
        status = child.diaryStatus,
        rejectReason = child.diaryRejectReason,
        claimButtonText = claimText,
        reportText = reportText,
        actionEnabled = !isProcessingAction,
        onExecute = onExecute,
        onClaim = onClaim
    )
}

@Composable
internal fun buildDiaryReport(child: ChildProfileState, netReward: Int, finePlan: DiaryFinePlan): String {
    return buildString {
        appendLine(stringResource(R.string.tasks_diary_report_header))
        appendLine(
            if (child.diaryCount5 == 0) {
                currencyString(R.string.tasks_diary_grade_zero, 5)
            } else {
                currencyString(
                    R.string.tasks_diary_grade5,
                    child.diaryCount5,
                    child.baseDiaryFiveReward * child.diaryCount5
                )
            }
        )
        appendLine(
            if (child.diaryCount4 == 0) {
                currencyString(R.string.tasks_diary_grade_zero, 4)
            } else {
                currencyString(R.string.tasks_diary_grade4, child.diaryCount4, 30 * child.diaryCount4)
            }
        )
        appendLine(fineLines(finePlan, 3, child.diaryCount3))
        appendLine(fineLines(finePlan, 2, child.diaryCount2))
        appendLine(
            if (netReward > 0) {
                currencyString(R.string.tasks_diary_total, netReward)
            } else {
                currencyString(R.string.tasks_diary_total_plain, netReward)
            }
        )
    }.trimEnd()
}

/**
 * Фактические штрафы по одной оценке (3 или 2): показывает реально
 * списываемую сумму и расшифровку — полный штраф, скидка 50% за честное
 * признание или погашение Щитом честности (0 ₽).
 */
@Composable
private fun fineLines(plan: DiaryFinePlan, grade: Int, count: Int): String {
    if (count <= 0) return currencyString(R.string.tasks_diary_grade_zero, grade)
    val lines = plan.lines.filter { it.grade == grade }
    if (lines.isEmpty()) return currencyString(R.string.tasks_diary_grade_zero, grade)
    // Одинаковые по эффекту штрафы схлопываем в одну строку с количеством.
    val out = mutableListOf<String>()
    for (group in lines.groupBy { Triple(it.actual, it.shielded, it.discounted) }.values) {
        val sample = group.first()
        val n = group.size
        out += when {
            sample.shielded -> currencyString(R.string.tasks_diary_grade_fine_shield, grade, n)
            sample.discounted -> currencyString(R.string.tasks_diary_grade_fine_discount, grade, n, sample.actual * n)
            else -> currencyString(R.string.tasks_diary_grade_fine, grade, n, sample.actual * n)
        }
    }
    return out.joinToString("\n")
}
