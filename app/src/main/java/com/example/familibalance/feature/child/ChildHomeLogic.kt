package com.example.familibalance.feature.child

import com.example.familibalance.data.model.AchievementItemData
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.feature.child.components.TodayTaskItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Сколько задач показываем в превью на главной. */
const val TODAY_TASKS_PREVIEW_LIMIT = 4

/** Сколько достижений показываем в превью на главной. */
const val ACHIEVEMENTS_PREVIEW_LIMIT = 2

private val HOME_DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy")

/** Приоритет задачи для сортировки превью: сначала то, что можно забрать. */
fun taskStatusPriority(status: QuestStatus): Int = when (status) {
    QuestStatus.READY_TO_CLAIM -> 0
    QuestStatus.AVAILABLE -> 1
    QuestStatus.PENDING -> 2
    QuestStatus.CLAIMED -> 3
    QuestStatus.APPROVED -> 4
}

/** Сколько задач уже закрыто (готово к награде или получено). */
fun countTodayTasksDone(tasks: List<TodayTaskItem>): Int = tasks.count {
    it.status == QuestStatus.READY_TO_CLAIM ||
        it.status == QuestStatus.CLAIMED ||
        it.status == QuestStatus.APPROVED
}

/**
 * Превью «Задания на сегодня»: не больше [limit] самых важных задач.
 * Порядок: READY_TO_CLAIM → AVAILABLE → PENDING → CLAIMED/APPROVED.
 */
fun selectTodayTasksPreview(
    tasks: List<TodayTaskItem>,
    limit: Int = TODAY_TASKS_PREVIEW_LIMIT
): List<TodayTaskItem> = tasks
    .sortedBy { taskStatusPriority(it.status) }
    .take(limit.coerceAtLeast(0))

/**
 * Превью достижений: только доступные и незавершённые.
 * Сначала — готовые к получению награды, затем — ближайшие к цели.
 */
fun selectAchievementsPreview(
    achievements: List<AchievementItemData>,
    limit: Int = ACHIEVEMENTS_PREVIEW_LIMIT
): List<AchievementItemData> = achievements
    .filter { !it.isCompleted && !it.isLocked }
    .sortedWith(
        compareByDescending<AchievementItemData> { it.isReadyToClaim }
            .thenByDescending { achievementProgressFraction(it) }
            .thenBy { it.conditionCount }
    )
    .take(limit.coerceAtLeast(0))

/** Доля выполнения достижения 0..1. */
fun achievementProgressFraction(item: AchievementItemData): Float =
    if (item.conditionCount <= 0) {
        0f
    } else {
        (item.progressCurrent.toFloat() / item.conditionCount).coerceIn(0f, 1f)
    }

/**
 * Сколько дней осталось до нового честного признания.
 * Пустая дата — кулдауна нет.
 */
fun honestCooldownDaysLeft(
    lastDate: String,
    today: LocalDate = LocalDate.now()
): Int {
    val last = runCatching { LocalDate.parse(lastDate) }.getOrNull() ?: return 0
    // coerceIn(0,7): при откате времени дата может быть «в будущем» —
    // не показываем больше недели кулдауна.
    return (7 - ChronoUnit.DAYS.between(last, today).toInt()).coerceIn(0, 7)
}

/**
 * Сколько дней осталось до смены цели-мечты.
 * Цель не задана — кулдауна нет.
 */
fun dreamCooldownDaysLeft(
    dreamSetDate: String,
    dreamTarget: Int,
    today: LocalDate = LocalDate.now()
): Int {
    if (dreamTarget <= 0 || dreamSetDate.isBlank()) return 0
    val last = runCatching { LocalDate.parse(dreamSetDate, HOME_DATE_FORMAT) }.getOrNull()
        ?: return 0
    return (7 - ChronoUnit.DAYS.between(last, today).toInt()).coerceIn(0, 7)
}
