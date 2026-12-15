package com.example.familibalance.data.supabase

import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.HistoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Слияние профилей при конфликте версий (два устройства: родитель + ребёнок).
 *
 * Главный регресс: `distinctBy { date to time }` схлопывал в одну все записи
 * одной операции (оценки дневника пишутся одним timestamp'ом), из-за чего
 * из истории пропадали «+»/«−» за оценки, а леджер
 * `balance = balanceBase + Σ amountValue` разваливался и уводил баланс в минус.
 */
class ProfileMergeTest {

    private fun child(
        balance: Int = 0,
        balanceBase: Int? = 0,
        history: List<HistoryData> = emptyList()
    ) = ChildProfileState(
        id = "masha",
        name = "Маша",
        avatar = "🧒",
        balance = balance,
        balanceBase = balanceBase,
        historyItems = history
    )

    private fun entry(
        title: String,
        amountValue: Int?,
        type: String? = null,
        time: String = "14:35",
        date: String = "15.12.2026"
    ) = HistoryData(
        title = title,
        time = time,
        date = date,
        amount = when {
            amountValue == null -> ""
            amountValue >= 0 -> "+$amountValue ₽"
            else -> "$amountValue ₽"
        },
        isIncome = (amountValue ?: 0) >= 0,
        category = "Дневник",
        type = type,
        amountValue = amountValue
    )

    /** Ровно тот набор записей, который создаёт claimQuestReward для 5×2, 4×1, 2×1. */
    private fun diaryEntries() = listOf(
        entry("Итоги дневника", null, HistoryType.DIARY_SUMMARY),
        entry("Оценка 5", 50, HistoryType.DIARY_GRADE_5),
        entry("Оценка 5", 50, HistoryType.DIARY_GRADE_5),
        entry("Оценка 4", 30, HistoryType.DIARY_GRADE_4),
        entry("Штраф: Оценка 2 (дневник)", -50, HistoryType.FINE)
    )

    @Test
    fun `merge keeps every diary entry with identical date and time`() {
        val server = child(balance = 0, balanceBase = 0, history = emptyList())
        val local = child(balance = 80, balanceBase = 0, history = diaryEntries())

        val merged = ProfileMerge.mergeConflictState(server, local, serverVersion = 7)

        assertEquals(diaryEntries().size, merged.historyItems.size)
        assertEquals(2, merged.historyItems.count { it.title == "Оценка 5" })
        assertEquals(1, merged.historyItems.count { it.title == "Оценка 4" })
        assertTrue(merged.historyItems.any { it.title == "Штраф: Оценка 2 (дневник)" })
    }

    @Test
    fun `merge keeps ledger invariant balance equals base plus history sum`() {
        val server = child(balance = 40, balanceBase = 40, history = emptyList())
        // 40 (база) + 80 (оценки 5+5+4 и штраф за 2) = 120
        val local = child(balance = 120, balanceBase = 40, history = diaryEntries())

        val merged = ProfileMerge.mergeConflictState(server, local, serverVersion = 7)

        val moneySum = merged.historyItems.sumOf { it.amountValue ?: 0 }
        assertEquals(80, moneySum)
        // Баланс не теряется (max) и точно равен base + Σ истории.
        assertEquals(120, merged.balance)
        assertEquals(merged.balance, (merged.balanceBase ?: 0) + moneySum)
        assertTrue("баланс не может быть отрицательным", merged.balance >= 0)
    }

    @Test
    fun `merge clamps corrupted negative balance to zero`() {
        val server = child(balance = -50, balanceBase = -50, history = emptyList())
        val local = child(balance = -30, balanceBase = -30, history = emptyList())

        val merged = ProfileMerge.mergeConflictState(server, local, serverVersion = 3)

        assertEquals(0, merged.balance)
        assertTrue(ProfileMerge.verifyLedgerInvariant(merged))
        // Инвариант держится и после «пересчёта» в updateChildProfile.
        val recomputed = (merged.balanceBase ?: 0) + merged.historyItems.sumOf { it.amountValue ?: 0 }
        assertEquals(0, recomputed)
    }

    @Test
    fun `unionHistory behaves like a multiset`() {
        val five = entry("Оценка 5", 50, HistoryType.DIARY_GRADE_5)

        // Две одинаковые пятёрки локально и одна на сервере → итого две.
        val merged = ProfileMerge.unionHistory(listOf(five), listOf(five, five))
        assertEquals(2, merged.size)

        // Полностью совпадающие истории не удваиваются.
        val same = ProfileMerge.unionHistory(listOf(five, five), listOf(five, five))
        assertEquals(2, same.size)
    }

    @Test
    fun `merge does not lose local entries missing on the server`() {
        val serverEntry = entry("Покупка экранного времени (15 мин)", -30, null, time = "10:00")
        val localEntry = entry("Награда получена: Фото шкафа", 50, null, time = "11:00")
        val server = child(balance = 40, balanceBase = 40, history = listOf(serverEntry))
        val local = child(balance = 60, balanceBase = 40, history = listOf(serverEntry, localEntry))

        val merged = ProfileMerge.mergeConflictState(server, local, serverVersion = 2)

        assertEquals(2, merged.historyItems.size)
        assertEquals(20, merged.historyItems.sumOf { it.amountValue ?: 0 })
        assertEquals(60, merged.balance)
    }
}
