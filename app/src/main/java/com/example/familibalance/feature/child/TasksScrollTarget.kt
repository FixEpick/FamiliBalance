package com.example.familibalance.feature.child

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestStatus

/**
 * Переход из превью «Задания на сегодня» на главной к конкретному заданию.
 *
 * Ключи совпадают с теми, что используют [TasksList] и `TasksScreen`:
 * `closet` | `room` | `diary` | `bonus:<id>` | `custom:<id>`.
 */

/** Текущий статус квеста по его стабильному ключу. null — квест не найден. */
internal fun questStatusForKey(child: ChildProfileState, key: String): QuestStatus? = when {
    key == "closet" -> child.closetStatus
    key == "room" -> child.roomStatus
    key == "diary" -> child.diaryStatus
    key.startsWith("bonus:") ->
        child.bonusQuests.firstOrNull { "bonus:${it.id}" == key }?.status
    key.startsWith("custom:") ->
        child.customQuests.firstOrNull { "custom:${it.id}" == key }?.status
    else -> null
}

/**
 * Индекс элемента в LazyColumn из [TasksList] для ключа квеста.
 * `null` — квест в списке не отрисован (скрыт, удалён или уже забран).
 *
 * Порядок элементов должен повторять [TasksList] пиксель в пиксель,
 * иначе прокрутка уедет не туда. Изменение порядка в [TasksList]
 * требует правки и здесь — на это есть тест `TasksScrollTargetTest`.
 */
internal fun tasksListIndexOf(child: ChildProfileState, key: String): Int? {
    // 0 — заголовок «Задания», поэтому стартуем с единицы.
    var index = 1

    val visibleBonus = child.bonusQuests.filter { it.status != QuestStatus.CLAIMED }
    if (visibleBonus.isNotEmpty()) {
        index += 1 // заголовок «Бонусные задания»
        val offset = visibleBonus.indexOfFirst { "bonus:${it.id}" == key }
        if (offset >= 0) return index + offset
        index += visibleBonus.size
    }

    if (child.isWardrobeVisible && !child.isWardrobeDeleted) {
        if (key == "closet") return index
        index += 1
    }
    if (child.isRoomVisible && !child.isRoomDeleted) {
        if (key == "room") return index
        index += 1
    }
    if (child.isDiaryVisible && !child.isDiaryDeleted) {
        if (key == "diary") return index
        index += 1
    }

    val visibleCustom = child.customQuests.filter { it.isVisible }
    if (visibleCustom.isNotEmpty()) {
        index += 1 // заголовок «Свои задания»
        val offset = visibleCustom.indexOfFirst { "custom:${it.id}" == key }
        if (offset >= 0) return index + offset
    }

    return null
}
