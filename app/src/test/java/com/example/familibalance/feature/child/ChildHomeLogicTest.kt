package com.example.familibalance.feature.child

import com.example.familibalance.data.model.AchievementItemData
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.feature.child.components.TodayTaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Логика главного экрана: превью задач/достижений и кулдауны.
 * Даты передаются параметром — тесты не зависят от текущего дня.
 */
class ChildHomeLogicTest {

    private fun task(key: String, status: QuestStatus) = TodayTaskItem(
        key = key,
        title = key,
        reward = "+10",
        emoji = "⭐",
        status = status
    )

    private fun achievement(
        id: String,
        target: Int,
        current: Int,
        isReadyToClaim: Boolean = false,
        isLocked: Boolean = false,
        isCompleted: Boolean = false
    ) = AchievementItemData(
        title = id,
        condition = "",
        description = "",
        reward = "+10",
        progress = "$current/$target",
        isLocked = isLocked,
        isCompleted = isCompleted,
        id = id,
        isReadyToClaim = isReadyToClaim,
        conditionCount = target,
        progressCurrent = current
    )

    @Test
    fun `tasks preview keeps four highest priority items`() {
        val tasks = listOf(
            task("available-1", QuestStatus.AVAILABLE),
            task("ready-2", QuestStatus.READY_TO_CLAIM),
            task("claimed-3", QuestStatus.CLAIMED),
            task("pending-4", QuestStatus.PENDING),
            task("available-5", QuestStatus.AVAILABLE),
            task("ready-6", QuestStatus.READY_TO_CLAIM)
        )

        val preview = selectTodayTasksPreview(tasks)

        assertEquals(4, preview.size)
        assertEquals(
            listOf("ready-2", "ready-6", "available-1", "available-5"),
            preview.map { it.key }
        )
    }

    @Test
    fun `tasks preview hides claimed and approved tasks`() {
        val tasks = listOf(
            task("claimed", QuestStatus.CLAIMED),
            task("approved", QuestStatus.APPROVED),
            task("available", QuestStatus.AVAILABLE)
        )

        val preview = selectTodayTasksPreview(tasks)

        assertEquals(listOf("available"), preview.map { it.key })
    }

    @Test
    fun `tasks preview is empty when everything is closed`() {
        val tasks = listOf(
            task("claimed", QuestStatus.CLAIMED),
            task("approved", QuestStatus.APPROVED)
        )

        assertTrue(selectTodayTasksPreview(tasks).isEmpty())
    }

    @Test
    fun `tasks preview respects explicit limit`() {
        val tasks = (1..5).map { task("task-$it", QuestStatus.AVAILABLE) }
        assertEquals(2, selectTodayTasksPreview(tasks, limit = 2).size)
        assertTrue(selectTodayTasksPreview(tasks, limit = 0).isEmpty())
    }

    @Test
    fun `done tasks count only closed statuses`() {
        val tasks = listOf(
            task("ready", QuestStatus.READY_TO_CLAIM),
            task("claimed", QuestStatus.CLAIMED),
            task("approved", QuestStatus.APPROVED),
            task("available", QuestStatus.AVAILABLE),
            task("pending", QuestStatus.PENDING)
        )
        assertEquals(3, countTodayTasksDone(tasks))
    }

    @Test
    fun `achievements preview shows only claimable items`() {
        val achievements = listOf(
            achievement("far", target = 5, current = 1),
            achievement("near", target = 5, current = 3),
            achievement("ready", target = 5, current = 5, isReadyToClaim = true),
            achievement("completed", target = 5, current = 5, isCompleted = true),
            achievement("locked", target = 5, current = 4, isLocked = true)
        )

        val preview = selectAchievementsPreview(achievements)

        assertEquals(listOf("ready"), preview.map { it.id })
    }

    @Test
    fun `achievements preview is empty when nothing can be claimed`() {
        val achievements = listOf(
            achievement("near", target = 5, current = 3),
            achievement("completed", target = 5, current = 5, isCompleted = true)
        )

        assertTrue(selectAchievementsPreview(achievements).isEmpty())
        assertTrue(claimableAchievements(achievements).isEmpty())
    }

    @Test
    fun `claimable achievements are capped by preview limit`() {
        val achievements = (1..5).map {
            achievement("ready-$it", target = 5, current = 5, isReadyToClaim = true)
        }

        assertEquals(2, selectAchievementsPreview(achievements).size)
        assertEquals(5, claimableAchievements(achievements).size)
    }

    @Test
    fun `achievement progress fraction is clamped`() {
        assertEquals(0.6f, achievementProgressFraction(achievement("a", 5, 3)), 0.001f)
        assertEquals(1f, achievementProgressFraction(achievement("b", 5, 9)), 0.001f)
        assertEquals(0f, achievementProgressFraction(achievement("c", 0, 0)), 0.001f)
    }

    @Test
    fun `honest admission cooldown counts seven days`() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals(0, honestCooldownDaysLeft("", today))
        assertEquals(7, honestCooldownDaysLeft("2026-12-13", today))
        assertEquals(5, honestCooldownDaysLeft("2026-12-11", today))
        assertEquals(0, honestCooldownDaysLeft("2026-12-06", today))
        // Дата «из будущего» не должна давать больше недели.
        assertEquals(7, honestCooldownDaysLeft("2026-12-20", today))
    }

    @Test
    fun `dream goal cooldown counts seven days`() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals(0, dreamCooldownDaysLeft("", dreamTarget = 500, today = today))
        assertEquals(0, dreamCooldownDaysLeft("01.12.2026", dreamTarget = 0, today = today))
        assertEquals(7, dreamCooldownDaysLeft("13.12.2026", dreamTarget = 500, today = today))
        assertEquals(5, dreamCooldownDaysLeft("11.12.2026", dreamTarget = 500, today = today))
        assertEquals(0, dreamCooldownDaysLeft("06.12.2026", dreamTarget = 500, today = today))
    }
}
