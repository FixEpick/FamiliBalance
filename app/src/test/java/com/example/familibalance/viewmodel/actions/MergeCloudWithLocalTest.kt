package com.example.familibalance.viewmodel.actions

import android.content.Context
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.PendingQuestData
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.data.repository.FamilyRepositoryImpl
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.supabase.ProfileSync
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Вход по PIN (loginChild) больше не затирает локальные данные:
 * для dirty-профиля облачный снапшот из verify_child_login сливается
 * с локальной копией ([mergeCloudWithLocal]).
 *
 * Версия якорится к СЕРВЕРНОЙ: merged.stateVersion == cloud.stateVersion + 1,
 * а применяется результат через `updateChildProfileWithReadyVersion`
 * (без повторного инкремента), поэтому push уходит с
 * expected == cloud.stateVersion.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MergeCloudWithLocalTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        AppSharedState.clearChildren()
        SyncStatus.attach(context)
    }

    @After
    fun tearDown() {
        // Фоновые push'и из init репозитория могут успеть пометить dirty.
        Thread.sleep(100)
        AppSharedState.clearChildren()
        SyncStatus.markClean(ID)
    }

    private fun cloud() = ChildProfileState(
        id = ID,
        name = "Kid",
        avatar = "🧒",
        stateVersion = 120,
        authUserId = "new-uid",
        closetStatus = QuestStatus.READY_TO_CLAIM
    )

    private fun localPending(version: Long) = ChildProfileState(
        id = ID,
        name = "Kid",
        avatar = "🧒",
        stateVersion = version,
        authUserId = "old-uid",
        closetStatus = QuestStatus.PENDING,
        pendingQuests = listOf(PendingQuestData(title = "Отчёт ребёнка", reward = "20", description = "d"))
    )

    @Test
    fun `dirty profile keeps local pending quests and anchors version to cloud`() {
        AppSharedState.putChild(localPending(version = 125))
        SyncStatus.markDirty(ID)

        val applied = mergeCloudWithLocal(cloud())

        assertTrue(applied.pendingQuests.any { it.title == "Отчёт ребёнка" })
        assertEquals(QuestStatus.READY_TO_CLAIM, applied.closetStatus)
        // Служебные поля — из актуальной сессии/облака.
        assertEquals("new-uid", applied.authUserId)
        // Версия якорится к СЕРВЕРНОЙ (120 + 1), а не к локальной (125).
        assertEquals(121L, applied.stateVersion)
    }

    @Test
    fun `clean profile is replaced by cloud and gets ready version`() {
        AppSharedState.putChild(localPending(version = 100))
        SyncStatus.markClean(ID)

        val applied = mergeCloudWithLocal(cloud())

        assertFalse(applied.pendingQuests.any { it.title == "Отчёт ребёнка" })
        assertEquals(QuestStatus.READY_TO_CLAIM, applied.closetStatus)
        assertEquals(121L, applied.stateVersion)
    }

    @Test
    fun `unknown profile gets ready version from cloud`() {
        val snapshot = cloud()
        val applied = mergeCloudWithLocal(snapshot)
        assertEquals(121L, applied.stateVersion)
        assertEquals(snapshot.id, applied.id)
        assertEquals(snapshot.closetStatus, applied.closetStatus)
    }

    @Test
    fun `PIN login merge then ready-version update gives expected == server version`() {
        val repository = FamilyRepositoryImpl(context)
        AppSharedState.putChild(localPending(version = 125))
        SyncStatus.markDirty(ID)

        val toApply = mergeCloudWithLocal(cloud())
        repository.updateChildProfileWithReadyVersion(toApply)

        val stored = AppSharedState.children.getValue(ID)
        // Никакого повторного инкремента: 125 → 121, а не 122/123.
        assertEquals(121L, stored.stateVersion)
        // pushVersionsFor(121).expected == 120 == версия строки на сервере.
        assertEquals(120L, ProfileSync.pushVersionsFor(stored.stateVersion).expected)
        assertEquals(121L, ProfileSync.pushVersionsFor(stored.stateVersion).payload)
        // Локальный отчёт выжил.
        assertTrue(stored.pendingQuests.any { it.title == "Отчёт ребёнка" })
    }

    private companion object {
        const val ID = "merge_login_test"
    }
}
