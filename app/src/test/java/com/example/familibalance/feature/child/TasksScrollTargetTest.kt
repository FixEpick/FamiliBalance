package com.example.familibalance.feature.child

import com.example.familibalance.data.model.BonusQuest
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.CustomQuest
import com.example.familibalance.data.model.QuestStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Переход с главной в конкретное задание: индекс элемента в списке
 * и статус квеста по ключу. Индексы должны совпадать с порядком
 * элементов в [TasksList].
 */
class TasksScrollTargetTest {

    private fun child(
        bonus: List<BonusQuest> = emptyList(),
        custom: List<CustomQuest> = emptyList(),
        wardrobe: Boolean = true,
        room: Boolean = true,
        diary: Boolean = true
    ) = ChildProfileState(
        id = "child",
        name = "Hero",
        avatar = "CAT",
        isWardrobeVisible = wardrobe,
        isRoomVisible = room,
        isDiaryVisible = diary,
        bonusQuests = bonus,
        customQuests = custom
    )

    private fun bonus(id: String, status: QuestStatus = QuestStatus.AVAILABLE) =
        BonusQuest(id = id, title = id, reward = 10, status = status)

    private fun custom(id: String, visible: Boolean = true) =
        CustomQuest(id = id, title = id, reward = 10, isVisible = visible)

    @Test
    fun `built-in quests keep the list order`() {
        val state = child()

        // 0 — заголовок «Задания», дальше шкаф → комната → дневник.
        assertEquals(1, tasksListIndexOf(state, "closet"))
        assertEquals(2, tasksListIndexOf(state, "room"))
        assertEquals(3, tasksListIndexOf(state, "diary"))
    }

    @Test
    fun `hidden built-in quest is skipped`() {
        val state = child(wardrobe = false)

        assertNull(tasksListIndexOf(state, "closet"))
        assertEquals(1, tasksListIndexOf(state, "room"))
        assertEquals(2, tasksListIndexOf(state, "diary"))
    }

    @Test
    fun `bonus quests shift built-in indexes`() {
        val state = child(bonus = listOf(bonus("b1"), bonus("b2")))

        // 0 — заголовок, 1 — заголовок «Бонусные», 2..3 — бонусы.
        assertEquals(2, tasksListIndexOf(state, "bonus:b1"))
        assertEquals(3, tasksListIndexOf(state, "bonus:b2"))
        assertEquals(4, tasksListIndexOf(state, "closet"))
        assertEquals(5, tasksListIndexOf(state, "room"))
        assertEquals(6, tasksListIndexOf(state, "diary"))
    }

    @Test
    fun `claimed bonus quest is not in the list`() {
        val state = child(bonus = listOf(bonus("done", QuestStatus.CLAIMED), bonus("b2")))

        assertNull(tasksListIndexOf(state, "bonus:done"))
        assertEquals(2, tasksListIndexOf(state, "bonus:b2"))
    }

    @Test
    fun `custom quests are after built-in ones`() {
        val state = child(custom = listOf(custom("c1"), custom("c2")))

        // 0 — заголовок, 1..3 — встроенные, 4 — заголовок «Свои», 5..6 — квесты.
        assertEquals(5, tasksListIndexOf(state, "custom:c1"))
        assertEquals(6, tasksListIndexOf(state, "custom:c2"))
    }

    @Test
    fun `invisible custom quest is not in the list`() {
        val state = child(custom = listOf(custom("hidden", visible = false)))

        assertNull(tasksListIndexOf(state, "custom:hidden"))
    }

    @Test
    fun `unknown key resolves to null`() {
        val state = child()

        assertNull(tasksListIndexOf(state, "unknown"))
        assertNull(questStatusForKey(state, "unknown"))
    }

    @Test
    fun `status is resolved by key`() {
        val state = child(
            bonus = listOf(bonus("b1", QuestStatus.PENDING)),
            custom = listOf(custom("c1"))
        ).copy(
            closetStatus = QuestStatus.READY_TO_CLAIM,
            roomStatus = QuestStatus.AVAILABLE,
            diaryStatus = QuestStatus.CLAIMED
        )

        assertEquals(QuestStatus.READY_TO_CLAIM, questStatusForKey(state, "closet"))
        assertEquals(QuestStatus.AVAILABLE, questStatusForKey(state, "room"))
        assertEquals(QuestStatus.CLAIMED, questStatusForKey(state, "diary"))
        assertEquals(QuestStatus.PENDING, questStatusForKey(state, "bonus:b1"))
        assertEquals(QuestStatus.AVAILABLE, questStatusForKey(state, "custom:c1"))
    }
}
