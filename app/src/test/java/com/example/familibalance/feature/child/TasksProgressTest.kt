package com.example.familibalance.feature.child

import com.example.familibalance.data.model.BonusQuest
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.CustomQuest
import com.example.familibalance.data.model.QuestStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Прогресс заданий для заголовка вкладки «Задания».
 *
 * Инварианты: «выполнено» — только подтверждённые родителем задания,
 * «на проверке» — отдельная пометка, скрытые задания не считаются,
 * а доля прогресса всегда в 0..1.
 */
class TasksProgressTest {

    private fun child(
        closet: QuestStatus = QuestStatus.AVAILABLE,
        room: QuestStatus = QuestStatus.AVAILABLE,
        diary: QuestStatus = QuestStatus.AVAILABLE,
        wardrobeVisible: Boolean = true,
        wardrobeDeleted: Boolean = false,
        roomVisible: Boolean = true,
        diaryVisible: Boolean = true,
        bonus: List<BonusQuest> = emptyList(),
        custom: List<CustomQuest> = emptyList()
    ) = ChildProfileState(
        id = "child-1",
        name = "Masha",
        avatar = "🧒",
        closetStatus = closet,
        roomStatus = room,
        diaryStatus = diary,
        isWardrobeVisible = wardrobeVisible,
        isWardrobeDeleted = wardrobeDeleted,
        isRoomVisible = roomVisible,
        isDiaryVisible = diaryVisible,
        bonusQuests = bonus,
        customQuests = custom
    )

    @Test
    fun `all built-in quests available means zero progress`() {
        val progress = tasksProgress(child())
        assertEquals(0, progress.done)
        assertEquals(3, progress.total)
        assertEquals(0, progress.pending)
        assertEquals(0f, progress.fraction, 0.0001f)
    }

    @Test
    fun `submitted but unconfirmed quests are pending not done`() {
        val progress = tasksProgress(
            child(
                closet = QuestStatus.PENDING,
                room = QuestStatus.READY_TO_CLAIM,
                diary = QuestStatus.AVAILABLE
            )
        )
        // Ни одно из заданий ещё не подтверждено родителем.
        assertEquals(0, progress.done)
        assertEquals(3, progress.total)
        assertEquals(1, progress.pending)
    }

    @Test
    fun `confirmed quests count as done`() {
        val progress = tasksProgress(
            child(closet = QuestStatus.CLAIMED, room = QuestStatus.APPROVED, diary = QuestStatus.PENDING)
        )
        assertEquals(2, progress.done)
        assertEquals(1, progress.pending)
        assertEquals(3, progress.total)
        assertEquals(2f / 3f, progress.fraction, 0.0001f)
    }

    @Test
    fun `only pending quests are reported as waiting for review`() {
        val progress = tasksProgress(
            child(closet = QuestStatus.READY_TO_CLAIM, room = QuestStatus.PENDING)
        )
        assertEquals(0, progress.done)
        assertEquals(1, progress.pending)
    }

    @Test
    fun `hidden or deleted built-in quest is skipped`() {
        val progress = tasksProgress(
            child(closet = QuestStatus.PENDING, wardrobeVisible = false, wardrobeDeleted = true)
        )
        assertEquals(0, progress.done)
        assertEquals(2, progress.total)
    }

    @Test
    fun `claimed bonus quest is hidden and pending one is not done`() {
        val progress = tasksProgress(
            child(
                bonus = listOf(
                    BonusQuest(id = "b1", title = "Bonus 1", reward = 10, status = QuestStatus.PENDING),
                    BonusQuest(id = "b2", title = "Bonus 2", reward = 20, status = QuestStatus.CLAIMED)
                )
            )
        )
        // Забранный бонус-квест скрыт из списка (его место — в истории),
        // а сданный на проверку ещё не подтверждён → не «выполнен».
        assertEquals(0, progress.done)
        assertEquals(4, progress.total)
        assertEquals(1, progress.pending)
    }

    @Test
    fun `approved bonus quest counts as done`() {
        val progress = tasksProgress(
            child(
                bonus = listOf(
                    BonusQuest(id = "b1", title = "Bonus 1", reward = 10, status = QuestStatus.APPROVED)
                )
            )
        )
        assertEquals(1, progress.done)
        assertEquals(4, progress.total)
        assertEquals(0, progress.pending)
    }

    @Test
    fun `invisible custom quest is skipped`() {
        val progress = tasksProgress(
            child(
                custom = listOf(
                    CustomQuest(id = "c1", title = "Visible", reward = 5, isVisible = true),
                    CustomQuest(
                        id = "c2",
                        title = "Hidden",
                        reward = 5,
                        isVisible = false,
                        status = QuestStatus.READY_TO_CLAIM
                    )
                )
            )
        )
        assertEquals(0, progress.done)
        assertEquals(4, progress.total)
    }

    @Test
    fun `empty quest list gives zero fraction`() {
        val progress = tasksProgress(
            child(
                wardrobeVisible = false,
                wardrobeDeleted = true,
                roomVisible = false,
                diaryVisible = false
            )
        )
        assertEquals(0, progress.total)
        assertEquals(0f, progress.fraction, 0.0001f)
    }
}
