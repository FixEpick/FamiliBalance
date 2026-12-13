package com.example.familibalance.feature.child

import com.example.familibalance.data.model.QuestStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Чистая логика дневника: штрафы, итог и показ отчёта. */
class TasksDiaryLogicTest {

    @Test
    fun `diary fines count grades three and two`() {
        assertEquals(0, diaryFines(count3 = 0, count2 = 0))
        assertEquals(110, diaryFines(count3 = 3, count2 = 1))
    }

    @Test
    fun `net reward subtracts fines and may be negative`() {
        assertEquals(90, diaryNetReward(approvedReward = 200, count3 = 3, count2 = 1))
        assertEquals(-70, diaryNetReward(approvedReward = 20, count3 = 2, count2 = 1))
    }

    @Test
    fun `report is shown only for ready diary with grades`() {
        assertTrue(
            shouldShowDiaryReport(
                status = QuestStatus.READY_TO_CLAIM,
                count5 = 1,
                count4 = 0,
                count3 = 0,
                count2 = 0
            )
        )
        assertFalse(
            shouldShowDiaryReport(
                status = QuestStatus.READY_TO_CLAIM,
                count5 = 0,
                count4 = 0,
                count3 = 0,
                count2 = 0
            )
        )
        assertFalse(
            shouldShowDiaryReport(
                status = QuestStatus.AVAILABLE,
                count5 = 1,
                count4 = 0,
                count3 = 0,
                count2 = 0
            )
        )
    }
}
