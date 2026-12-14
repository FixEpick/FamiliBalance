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
 * Задача ещё актуальна для главной: её не забрали и не подтвердили.
 * Выполненные (`CLAIMED`/`APPROVED`) на главной не показываем —
 * засчитываем их только в статистике «выполнено N из M».
 */
fun isTodayTaskActive(task: TodayTaskItem): Boolean =
    task.status != QuestStatus.CLAIMED && task.status != QuestStatus.APPROVED

/**
 * Превью «Задания на сегодня»: не больше [limit] самых важных ещё не закрытых задач.
 * Порядок: READY_TO_CLAIM → AVAILABLE → PENDING.
 */
fun selectTodayTasksPreview(
    tasks: List<TodayTaskItem>,
    limit: Int = TODAY_TASKS_PREVIEW_LIMIT
): List<TodayTaskItem> = tasks
    .filter(::isTodayTaskActive)
    .sortedBy { taskStatusPriority(it.status) }
    .take(limit.coerceAtLeast(0))

/**
 * Достижения, за которые уже можно забрать награду.
 * На главной показываем только их: незавершённые цели — шум.
 */
fun claimableAchievements(achievements: List<AchievementItemData>): List<AchievementItemData> =
    achievements
        .filter { it.isReadyToClaim && !it.isCompleted && !it.isLocked }
        .sortedByDescending { achievementProgressFraction(it) }

/**
 * Превью достижений: только те, где награда уже доступна.
 * Пустой список — блок на главной не показывается вообще.
 */
fun selectAchievementsPreview(
    achievements: List<AchievementItemData>,
    limit: Int = ACHIEVEMENTS_PREVIEW_LIMIT
): List<AchievementItemData> = claimableAchievements(achievements)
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

/**
 * Визуальное состояние карточки серии «без штрафов».
 *
 * Единственный источник правды для счётчика, заполнения ячеек, свечения
 * и плашки статуса: все элементы рисуются из одного и того же снимка,
 * поэтому «число на счётчике ≠ подсветка ячеек» невозможно.
 */
data class StreakUiState(
    /** Залитых дней в текущей 7-дневной шкале (0..7). */
    val activeDays: Int,
    /** Сегодняшний чек-ин уже засчитан. */
    val checkedToday: Boolean,
    /** Номер ячейки «сегодня» (1..8). 8 — шкала заполнена, новой ячейки нет. */
    val todayIndex: Int,
    /** 7/7 и чек-ин сегодня — можно показать праздник. */
    val weekDone: Boolean,
    /** Серия жива: отметка была сегодня или вчера. */
    val isAlive: Boolean,
    /** Серия жива, но отметки сегодня ещё нет — сгорит, если не отметиться. */
    val willBreakToday: Boolean
)

/**
 * Считает состояние серии по данным профиля и текущей дате.
 *
 * Чистая функция без Android-зависимостей — покрывается JVM-тестами.
 * Откат часов (дата чек-ина «из будущего») считается живой серией:
 * наказание за сбитое время не показываем.
 */
fun streakUiState(
    streakDays: Int,
    lastStreakDate: String,
    today: LocalDate = LocalDate.now()
): StreakUiState {
    val cycleDays = if (streakDays <= 0) 0 else ((streakDays - 1) % 7) + 1
    val lastDate = runCatching { LocalDate.parse(lastStreakDate) }.getOrNull()
    val checkedToday = lastDate != null && lastDate == today
    // Цикл 7/7 закрыт, а сегодняшней отметки ещё нет — начинается новая
    // неделя: шкала обнуляется, чтобы у ребёнка был видимый тап-таргет
    // (иначе ячейка «сегодня» выходила за пределы 1..7 и чек-ин был невозможен).
    val activeDays = if (cycleDays == 7 && !checkedToday) 0 else cycleDays
    val yesterday = today.minusDays(1)
    val isAlive = streakDays > 0 && lastDate != null &&
        (lastDate == today || lastDate == yesterday || lastDate.isAfter(today))
    val willBreakToday = isAlive && lastDate == yesterday
    val todayIndex = if (checkedToday) activeDays else (activeDays + 1).coerceAtMost(7)
    val weekDone = checkedToday && activeDays == 7
    return StreakUiState(
        activeDays = activeDays,
        checkedToday = checkedToday,
        todayIndex = todayIndex,
        weekDone = weekDone,
        isAlive = isAlive,
        willBreakToday = willBreakToday
    )
}
