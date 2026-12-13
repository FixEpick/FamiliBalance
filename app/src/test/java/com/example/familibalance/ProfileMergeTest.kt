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
}
