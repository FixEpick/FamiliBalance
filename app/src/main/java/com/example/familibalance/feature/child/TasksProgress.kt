package com.example.familibalance.feature.child

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestStatus

/**
 * Прогресс по заданиям для компактного заголовка вкладки «Задания».
 *
 * «Выполнено» — только задания, подтверждённые родителем (награда получена
 * или квест одобрен). Сданные, но ещё не проверенные задания идут отдельной
 * пометкой «На проверке», чтобы статусы не смешивались.
 *
 * @param done     задания, подтверждённые родителем (CLAIMED / APPROVED)
 * @param total    всего видимых заданий в списке
 * @param pending  сколько из них ждут проверки родителем (PENDING)
 */
data class TasksProgress(
    val done: Int,
    val total: Int,
    val pending: Int
) {
    /** Доля выполненных заданий 0..1 — для полосы прогресса. */
    val fraction: Float = if (total <= 0) 0f else done.toFloat() / total.toFloat()
}

/**
 * Задание считается выполненным, только когда родитель его подтвердил.
 * READY_TO_CLAIM — ещё не подтверждено (награда не забрана).
 */
private fun QuestStatus.isConfirmed(): Boolean = when (this) {
    QuestStatus.CLAIMED, QuestStatus.APPROVED -> true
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
        done = statuses.count { it.isConfirmed() },
        total = statuses.size,
        pending = statuses.count { it == QuestStatus.PENDING }
    )
}
