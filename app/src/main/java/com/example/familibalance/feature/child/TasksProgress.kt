package com.example.familibalance.feature.child

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestStatus

/**
 * Прогресс по заданиям для компактного заголовка вкладки «Задания».
 *
 * @param done  задания, которые уже сданы или закрыты
 *              (на проверке / можно забрать награду);
 * @param total всего видимых заданий в списке;
 * @param pending сколько из них ждут проверки родителем.
 */
data class TasksProgress(
    val done: Int,
    val total: Int,
    val pending: Int
) {
    /** Доля выполненных заданий 0..1 — для полосы прогресса. */
    val fraction: Float = if (total <= 0) 0f else done.toFloat() / total.toFloat()
}

/** Задание считается выполненным, если оно сдано и ещё не отменено. */
private fun QuestStatus.isDone(): Boolean = when (this) {
    QuestStatus.PENDING, QuestStatus.READY_TO_CLAIM, QuestStatus.CLAIMED -> true
    else -> false
}

/**
 * Считает прогресс по тем же заданиям, что видит ребёнок в списке:
 * скрытые/удалённые родителем квесты в счёт не идут, а забранные
 * бонус-квесты не показываются (их место — в истории).
 *
 * Чистая функция без Android-зависимостей — покрывается JVM-тестами.
 */
fun tasksProgress(child: ChildProfileState): TasksProgress {
    val statuses = buildList {
        if (child.isWardrobeVisible && !child.isWardrobeDeleted) add(child.closetStatus)
        if (child.isRoomVisible && !child.isRoomDeleted) add(child.roomStatus)
        if (child.isDiaryVisible && !child.isDiaryDeleted) add(child.diaryStatus)
        child.bonusQuests.filter { it.status != QuestStatus.CLAIMED }.forEach { add(it.status) }
        child.customQuests.filter { it.isVisible }.forEach { add(it.status) }
    }
    return TasksProgress(
        done = statuses.count { it.isDone() },
        total = statuses.size,
        pending = statuses.count { it == QuestStatus.PENDING }
    )
}
