package com.example.familibalance.feature.child.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestFrequency
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.feature.child.buildDiaryReport
import com.example.familibalance.feature.child.planDiaryFines
import com.example.familibalance.feature.child.shouldShowDiaryReport
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.util.currencyString
import com.example.familibalance.util.rewardCurrencySymbol
import com.example.familibalance.util.systemTitle

/** Собирает активные задачи ребёнка для компактного блока на главной. */
@Composable
fun buildTodayTasks(child: ChildProfileState): List<TodayTaskItem> {
    val currency = rewardCurrencySymbol()
    val tasks = mutableListOf<TodayTaskItem>()

    if (child.isWardrobeVisible && !child.isWardrobeDeleted) {
        tasks += TodayTaskItem(
            key = "closet",
            title = systemTitle(child.wardrobeTitle),
            reward = "+${child.wardrobeReward} $currency",
            icon = CloudIconType.CLOSET,
            status = child.closetStatus,
            frequencyBadge = questFrequencyLabel(child.wardrobeFrequency),
            isRejected = !child.closetRejectReason.isNullOrBlank(),
            rejectReason = child.closetRejectReason
        )
    }
    if (child.isRoomVisible && !child.isRoomDeleted) {
        tasks += TodayTaskItem(
            key = "room",
            title = systemTitle(child.roomTitle),
            reward = "+${child.roomReward} $currency",
            icon = CloudIconType.ROOM,
            status = child.roomStatus,
            frequencyBadge = questFrequencyLabel(child.roomFrequency),
            isRejected = !child.roomRejectReason.isNullOrBlank(),
            rejectReason = child.roomRejectReason
        )
    }
    if (child.isDiaryVisible && !child.isDiaryDeleted) {
        // Отчёт «сколько за что» показываем по кнопке-глазку прямо с главной,
        // без захода во вкладку «Задания».
        val diaryPlan = planDiaryFines(child)
        tasks += TodayTaskItem(
            key = "diary",
            title = systemTitle(child.diaryTitle),
            reward = currencyString(R.string.tasks_diary_reward),
            icon = CloudIconType.DIARY,
            status = child.diaryStatus,
            frequencyBadge = questFrequencyLabel(child.diaryFrequency),
            isRejected = !child.diaryRejectReason.isNullOrBlank(),
            rejectReason = child.diaryRejectReason,
            reportText = if (
                shouldShowDiaryReport(
                    status = child.diaryStatus,
                    count5 = child.diaryCount5,
                    count4 = child.diaryCount4,
                    count3 = child.diaryCount3,
                    count2 = child.diaryCount2
                )
            ) {
                buildDiaryReport(child, child.diaryApprovedReward - diaryPlan.total, diaryPlan)
            } else null
        )
    }
    child.bonusQuests
        .filter { it.status != QuestStatus.CLAIMED }
        .forEach { quest ->
            tasks += TodayTaskItem(
                key = "bonus:${quest.id}",
                title = quest.title,
                reward = "+${quest.reward} $currency",
                icon = CloudIconType.GIFT,
                status = quest.status,
                isRejected = !quest.rejectReason.isNullOrBlank(),
                rejectReason = quest.rejectReason
            )
        }
    child.customQuests
        .filter { it.isVisible }
        .forEach { quest ->
            tasks += TodayTaskItem(
                key = "custom:${quest.id}",
                title = quest.title,
                reward = "+${quest.reward} $currency",
                icon = CloudIconType.TASKS,
                status = quest.status,
                frequencyBadge = questFrequencyLabel(quest.frequency),
                isRejected = !quest.rejectReason.isNullOrBlank(),
                rejectReason = quest.rejectReason
            )
        }

    return tasks
}

@Composable
private fun questFrequencyLabel(frequency: QuestFrequency): String = when (frequency) {
    QuestFrequency.DAILY -> stringResource(R.string.freq_daily)
    QuestFrequency.WEEKLY -> stringResource(R.string.freq_weekly)
    QuestFrequency.ONCE -> stringResource(R.string.freq_once)
}
