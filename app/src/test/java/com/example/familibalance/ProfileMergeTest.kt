package com.example.familibalance

import com.example.familibalance.data.model.BonusQuest
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.data.supabase.ProfileMerge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileMergeTest {

    @Test
    fun `server confirmed status wins in mergeConflictState`() {
        val serverBq = BonusQuest(id = "bq1", title = "Bonus", reward = 50, status = QuestStatus.READY_TO_CLAIM)
        val serverChild = ChildProfileState(id = "c1", name = "Test", avatar = "🧒", initialBalance = 200).copy(bonusQuests = listOf(serverBq))

        val localBq = BonusQuest(id = "bq1", title = "Bonus", reward = 50, status = QuestStatus.PENDING)
        val freshLocal = ChildProfileState(id = "c1", name = "Test", avatar = "🧒", initialBalance = 150).copy(bonusQuests = listOf(localBq))

        val merged = ProfileMerge.mergeConflictState(serverChild, freshLocal, serverVersion = 2)

        assertEquals(200, merged.balance)
        assertEquals(QuestStatus.READY_TO_CLAIM, merged.bonusQuests.first().status)
    }

    @Test
    fun `verifyLedgerInvariant returns true for valid balance`() {
        val child = ChildProfileState(id = "c1", name = "Test", avatar = "🧒", initialBalance = 100)
        assertTrue(ProfileMerge.verifyLedgerInvariant(child))
    }

    /**
     * Регресс v2.5.5: локальный счётчик версий ушёл вперёд (15), пока push'и
     * падали, а сервер остался на 4. При maxOf(local, server) + 1 retry снова
     * не совпадал с ожидаемой версией — конфликт зацикливался, и изменения
     * ребёнка никогда не доходили до облака.
     */
    @Test
    fun `merge anchors version to server, not to drifted local counter`() {
        val serverChild = ChildProfileState(id = "c1", name = "Test", avatar = "🧒", initialBalance = 100)
            .copy(stateVersion = 4)
        val freshLocal = ChildProfileState(id = "c1", name = "Test", avatar = "🧒", initialBalance = 100)
            .copy(stateVersion = 15)

        val merged = ProfileMerge.mergeConflictState(serverChild, freshLocal, serverVersion = 4)

        // Следующая ревизия = серверная + 1, иначе повторный push не сойдётся.
        assertEquals(5L, merged.stateVersion)
    }
}
