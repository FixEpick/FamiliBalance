package com.example.familibalance.viewmodel.actions

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.HistoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Сводная запись истории за дневник: одна строка с итогом и
 * расшифровкой «что за что» внутри (details).
 */
class DiaryHistoryEntryTest {

    private fun child(
        count5: Int = 0,
        count4: Int = 0,
        count3: Int = 0,
        count2: Int = 0,
        baseFiveReward: Int = 50
    ) = ChildProfileState(
        id = "masha",
        name = "Маша",
        avatar = "🧒",
        diaryCount5 = count5,
        diaryCount4 = count4,
        diaryCount3 = count3,
        diaryCount2 = count2,
        baseDiaryFiveReward = baseFiveReward
    )

    @Test
    fun `diary entry keeps total equal to sum of its details`() {
        // 2×5 (+100) + 1×4 (+30) = 130, множителя нет.
        val entry = buildDiaryHistoryEntry(
            profile = child(count5 = 2, count4 = 1),
            grantedCoins = 130,
            baseReward = 130,
            multiplier = 1.0,
            time = "14:35",
            date = "15.12.2026"
        )

        assertEquals(HistoryType.DIARY_SUMMARY, entry.type)
        assertEquals(130, entry.amountValue)
        assertEquals("+130 ₽", entry.amount)
        assertTrue(entry.isIncome)
        assertEquals(130, entry.details!!.sumOf { it.amountValue ?: 0 })
    }

    @Test
    fun `diary entry folds fines and multiplier into one record`() {
        // 1×5 (+50) + 1×4 (+30) = 80; множитель ×1.10 → 88; штрафы −20 и −50.
        val entry = buildDiaryHistoryEntry(
            profile = child(count5 = 1, count4 = 1, count3 = 1, count2 = 1),
            grantedCoins = 88,
            baseReward = 80,
            multiplier = 1.1,
            time = "14:35",
            date = "15.12.2026"
        )

        assertEquals(88 - 20 - 50, entry.amountValue)
        val details = entry.details!!
        assertEquals(entry.amountValue, details.sumOf { it.amountValue ?: 0 })
        assertTrue(details.any { it.title.startsWith("Оценка 3") && it.title.contains("штраф") })
        assertTrue(details.any { it.title.startsWith("Оценка 2") && it.title.contains("штраф") })
        assertTrue(details.any { it.title.startsWith("Бонус за уровень и серию") && it.amountValue == 8 })
    }

    @Test
    fun `shielded fine is shown as zero with shield hint`() {
        val profile = child(count5 = 2, count4 = 1, count2 = 1).copy(honestyShields = 1)
        val entry = buildDiaryHistoryEntry(
            profile = profile,
            grantedCoins = 130,
            baseReward = 130,
            multiplier = 1.0,
            time = "14:35",
            date = "15.12.2026"
        )

        val fine = entry.details!!.single { it.title.startsWith("Оценка 2") }
        assertEquals(0, fine.amountValue)
        assertTrue(fine.title.contains("Щит честности"))
        assertEquals("0 ₽", fine.amount)
        // Щит погасил штраф → итог равен полной награде.
        assertEquals(130, entry.amountValue)
    }

    @Test
    fun `weekly limit cap shows up as negative detail line`() {
        val entry = buildDiaryHistoryEntry(
            profile = child(count5 = 2),
            grantedCoins = 40, // лимит обрезал 100 → 40
            baseReward = 100,
            multiplier = 1.0,
            time = "14:35",
            date = "15.12.2026"
        )

        assertEquals(40, entry.amountValue)
        val limit = entry.details!!.single { it.title == "Недельный лимит заработка" }
        assertEquals(-60, limit.amountValue)
        assertEquals(entry.amountValue, entry.details!!.sumOf { it.amountValue ?: 0 })
    }
}
