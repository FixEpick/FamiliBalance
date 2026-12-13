package com.example.familibalance.data.supabase

import android.content.Context
import com.example.familibalance.data.model.BonusQuest
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.CustomQuest
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.PendingQuestData
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.data.repository.FamilyRepositoryImpl
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.storage.AppStateStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Тесты отказоустойчивости синхронизации:
 *  - registerPendingProfileCore: RPC → fallback upsert → false без краша;
 *  - CancellationException всегда пробрасывается, а не глотается;
 *  - mergeConflictState: объединение локальных и серверных изменений;
 *  - applyRemoteChildJsonAsync: битый/пустой JSON не роняет приложение;
 *  - isSandbox-профиль никогда не уходит в облако.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileSyncResilienceTest {

    private lateinit var context: Context

    private fun child(id: String = "user_reg") = ChildProfileState(
        id = id,
        name = "Kid",
        avatar = "🧒",
        balance = 100,
        status = "pending",
        parentEmail = "mom@x.com"
    )

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        AppSharedState.clearChildren()
        SyncStatus.attach(context)
    }

    @After
    fun tearDown() {
        AppSharedState.clearChildren()
        SyncStatus.markClean("user_reg")
        SyncStatus.markClean("user_sandbox")
        SyncStatus.markClean("user_corrupt")
    }

    // ---------- registerPendingProfileCore ----------

    @Test
    fun `registerPendingProfileCore returns true on RPC success without upsert`() = runBlocking {
        var rpcCalled = false
        var upsertCalled = false

        val ok = ProfileSync.registerPendingProfileCore(
            child = child(),
            rpcCall = { rpcCalled = true },
            upsertCall = { upsertCalled = true }
        )

        assertTrue(ok)
        assertTrue(rpcCalled)
        assertFalse(upsertCalled)
    }

    @Test
    fun `registerPendingProfileCore falls back to upsert when RPC fails`() = runBlocking {
        var upsertCalled = false

        val ok = ProfileSync.registerPendingProfileCore(
            child = child(),
            rpcCall = { throw RuntimeException("PGRST202: function not found") },
            upsertCall = { upsertCalled = true }
        )

        assertTrue(ok)
        assertTrue(upsertCalled)
    }

    @Test
    fun `registerPendingProfileCore returns false when both RPC and upsert fail`() = runBlocking {
        val ok = ProfileSync.registerPendingProfileCore(
            child = child(),
            rpcCall = { throw RuntimeException("network timeout") },
            upsertCall = { throw RuntimeException("row-level security violation") }
        )

        assertFalse(ok)
    }

    @Test
    fun `registerPendingProfileCore propagates cancellation from RPC`() = runBlocking {
        try {
            ProfileSync.registerPendingProfileCore(
                child = child(),
                rpcCall = { throw CancellationException("cancelled") },
                upsertCall = { fail("upsert must not run after cancellation") }
            )
            fail("CancellationException must propagate")
        } catch (e: CancellationException) {
            // ожидаемо
        }
    }

    @Test
    fun `registerPendingProfileCore propagates cancellation from upsert`() = runBlocking {
        try {
            ProfileSync.registerPendingProfileCore(
                child = child(),
                rpcCall = { throw RuntimeException("rpc missing") },
                upsertCall = { throw CancellationException("cancelled") }
            )
            fail("CancellationException must propagate")
        } catch (e: CancellationException) {
            // ожидаемо
        }
    }

    // ---------- mergeConflictState (оптимистичная блокировка) ----------

    @Test
    fun `mergeConflictState unions quests and takes max balance`() {
        val server = child().copy(
            balance = 200,
            boughtMinutesToday = 10,
            closetStatus = QuestStatus.READY_TO_CLAIM,
            stateVersion = 5,
            pendingQuests = listOf(PendingQuestData(title = "Server task", reward = "10", description = "d1")),
            bonusQuests = listOf(BonusQuest(id = "bq1", title = "Server bonus", reward = 5, status = QuestStatus.APPROVED)),
            customQuests = listOf(CustomQuest(id = "cq1", title = "Server custom", reward = 7, status = QuestStatus.READY_TO_CLAIM)),
            historyItems = listOf(HistoryData(title = "s", time = "10:00", date = "01.01", amount = "+5", isIncome = true, category = "c"))
        )
        val local = child().copy(
            balance = 150,
            boughtMinutesToday = 30,
            stateVersion = 3,
            pendingQuests = listOf(PendingQuestData(title = "Local task", reward = "20", description = "d2")),
            bonusQuests = listOf(BonusQuest(id = "bq1", title = "Server bonus", reward = 5, status = QuestStatus.PENDING)),
            customQuests = listOf(CustomQuest(id = "cq2", title = "Local custom", reward = 9, status = QuestStatus.PENDING)),
            historyItems = listOf(HistoryData(title = "l", time = "11:00", date = "01.01", amount = "-3", isIncome = false, category = "c"))
        )

        val merged = ProfileSync.mergeConflictState(server, local, serverVersion = 5)

        // Баланс и минуты — max (ничего не теряем).
        assertEquals(200, merged.balance)
        assertEquals(30, merged.boughtMinutesToday)
        // Pending-квесты объединены.
        assertEquals(2, merged.pendingQuests.size)
        // Bonus: серверный APPROVED побеждает локальный PENDING (родитель подтвердил в облаке).
        assertEquals(QuestStatus.APPROVED, merged.bonusQuests.first { it.id == "bq1" }.status)
        // Custom: серверный READY_TO_CLAIM побеждает (статусы равны? нет — локальный cq1 отсутствует,
        // cq2 только локальный → добавляется).
        assertTrue(merged.customQuests.any { it.id == "cq1" && it.status == QuestStatus.READY_TO_CLAIM })
        assertTrue(merged.customQuests.any { it.id == "cq2" && it.status == QuestStatus.PENDING })
        // История объединена.
        assertEquals(2, merged.historyItems.size)
        // Версия строго больше серверной — следующий push пройдёт LWW.
        assertEquals(6L, merged.stateVersion)
    }

    // ---------- applyRemoteChildJsonAsync: битые данные ----------

    @Test
    fun `corrupted state_json does not crash and keeps local profile`() = runBlocking {
        val local = child("user_corrupt").copy(balance = 42)
        AppSharedState.putChild(local)

        AppStateStorage.applyRemoteChildJsonAsync(
            context, "user_corrupt", """{"name":"Kid","balance":"not_a_number"}""",
            remoteUpdatedAt = null
        )
        // Повтор с совсем битым JSON и пустой строкой — тоже без краша.
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "user_corrupt", "<html>502 Bad Gateway</html>",
            remoteUpdatedAt = null
        )
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "user_corrupt", "",
            remoteUpdatedAt = null
        )

        assertEquals(42, AppSharedState.children["user_corrupt"]!!.balance)
    }

    // ---------- isSandbox: изоляция тестового профиля ----------

    @Test
    fun `sandbox profile is never pushed to cloud`() {
        val repository = FamilyRepositoryImpl(context)
        val sandbox = child("user_sandbox").copy(isSandbox = true)
        AppSharedState.putChild(sandbox)

        repository.pushChildProfile(sandbox)
        repository.updateChildProfile(sandbox.copy(name = "Fix 2"))
        repository.saveAndSync(onlyChildId = "user_sandbox")

        // Ни одна попытка push не инициирована — песочница полностью локальна.
        assertEquals(0, repository.pushAttemptCount.get())
        assertFalse(SyncStatus.isChildDirty("user_sandbox"))
    }
}
