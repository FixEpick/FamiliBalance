package com.example.familibalance.data.supabase

import android.content.Context
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.storage.AppStateStorage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Тесты логики синхронизации: видимость строк family_profiles,
 * классификация RLS-ошибок и last-writer-wins при применении
 * удалённого состояния (merge/конфликты/echo-дубликаты).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileSyncTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        AppSharedState.clearChildren()
        SyncStatus.attach(context)
    }

    @After
    fun tearDown() {
        AppSharedState.clearChildren()
        listOf(
            "vis_u1", "lww_clean", "lww_dirty_old", "lww_dirty_new", "lww_echo",
            "ver_test", "lww_keep_edits", "remote_deleted", "pin_keep"
        ).forEach {
            SyncStatus.markClean(it)
        }
    }

    // ---------- isRowVisibleToUser ----------

    private fun row(
        userId: String,
        parentUserId: String? = null,
        parentEmail: String? = null,
        authUserId: String? = null,
        stateJson: String = "{}"
    ) = FamilyProfileRowTs(
        user_id = userId,
        state_json = stateJson,
        parentUserId = parentUserId,
        parentEmail = parentEmail,
        authUserId = authUserId
    )

    @Test
    fun `guest without session sees nothing`() {
        val r = row("child1", parentUserId = "parent1")
        assertFalse(ProfileSync.isRowVisibleToUser(r, uid = null, email = null))
    }

    @Test
    fun `own profile is always visible`() {
        val r = row("anon_child", parentUserId = "parent1")
        assertTrue(ProfileSync.isRowVisibleToUser(r, uid = "anon_child", email = null))
    }

    @Test
    fun `child profile visible to its parent by parentUserId`() {
        val r = row("child1", parentUserId = "parent1")
        assertTrue(ProfileSync.isRowVisibleToUser(r, uid = "parent1", email = "p@x.com"))
    }

    @Test
    fun `child device sees own profile by authUserId`() {
        val r = row("child1", parentUserId = "parent1", authUserId = "anon_session")
        assertTrue(ProfileSync.isRowVisibleToUser(r, uid = "anon_session", email = null))
    }

    @Test
    fun `profile bound to another parent is hidden`() {
        val r = row("child1", parentUserId = "parent1")
        assertFalse(ProfileSync.isRowVisibleToUser(r, uid = "parent2", email = "p2@x.com"))
    }

    @Test
    fun `pending request visible by parentEmail column`() {
        val r = row("pending1", parentEmail = "Mom@X.com")
        assertTrue(ProfileSync.isRowVisibleToUser(r, uid = "parent1", email = "mom@x.com"))
        assertFalse(ProfileSync.isRowVisibleToUser(r, uid = "parent1", email = "other@x.com"))
    }

    @Test
    fun `pending request visible by parentEmail inside state_json`() {
        val r = row("pending1", stateJson = """{"parentEmail":"dad@x.com"}""")
        assertTrue(ProfileSync.isRowVisibleToUser(r, uid = "parent1", email = "DAD@x.com"))
        assertFalse(ProfileSync.isRowVisibleToUser(r, uid = "parent1", email = null))
    }

    @Test
    fun `unbound profile without any email match is hidden`() {
        val r = row("orphan1", stateJson = """{"name":"Kid"}""")
        assertFalse(ProfileSync.isRowVisibleToUser(r, uid = "parent1", email = "p@x.com"))
    }

    // ---------- isRlsOrAuthError ----------

    @Test
    fun `rls and auth errors are classified`() {
        assertTrue(ProfileSync.isRlsOrAuthError(Exception("new row violates row-level security policy")))
        assertTrue(ProfileSync.isRlsOrAuthError(Exception("HTTP 401 Unauthorized")))
        assertTrue(ProfileSync.isRlsOrAuthError(Exception("JWT expired")))
        assertFalse(ProfileSync.isRlsOrAuthError(Exception("connection timeout")))
        assertFalse(ProfileSync.isRlsOrAuthError(Exception("duplicate key value")))
    }

    // ---------- applyRemoteChildJsonAsync: merge / LWW / echo ----------

    private fun child(id: String, ts: Long, balance: Int = 0) = ChildProfileState(
        id = id, name = "Kid $id", avatar = "🧒",
        balance = balance, stateUpdatedAt = ts
    )

    @Test
    fun `remote update applied to clean profile`() = runBlocking {
        val local = child("lww_clean", ts = 1_000, balance = 50)
        AppSharedState.putChild(local)

        val remote = child("lww_clean", ts = 2_000, balance = 99)
        val json = AppStateStorage.serializeSingleChild(remote)
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "lww_clean", json,
            remoteUpdatedAt = "2026-01-02T00:00:00+00:00"
        )

        assertEquals(99, AppSharedState.children["lww_clean"]!!.balance)
        assertFalse(SyncStatus.isChildDirty("lww_clean"))
    }

    @Test
    fun `remote update skipped when dirty local is newer`() = runBlocking {
        val local = child("lww_dirty_old", ts = 5_000, balance = 50)
        AppSharedState.putChild(local)
        SyncStatus.markDirty("lww_dirty_old")

        // Удалённая версия старше локальной — локальные правки в приоритете
        val remote = child("lww_dirty_old", ts = 1_000, balance = 99)
        val json = AppStateStorage.serializeSingleChild(remote)
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "lww_dirty_old", json,
            remoteUpdatedAt = "2026-01-03T00:00:00+00:00"
        )

        assertEquals(50, AppSharedState.children["lww_dirty_old"]!!.balance)
        assertTrue(SyncStatus.isChildDirty("lww_dirty_old"))
    }

    @Test
    fun `remote update over older dirty local merges and keeps dirty`() = runBlocking {
        val local = child("lww_dirty_new", ts = 1_000, balance = 50)
        AppSharedState.putChild(local)
        SyncStatus.markDirty("lww_dirty_new")

        // Удалённая версия новее, но локальные правки ещё не ушли в облако:
        // состояние сливается (server + local), а dirty остаётся — иначе
        // локальная правка потерялась бы вместе со снятой меткой.
        val remote = child("lww_dirty_new", ts = 9_000, balance = 77)
        val json = AppStateStorage.serializeSingleChild(remote)
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "lww_dirty_new", json,
            remoteUpdatedAt = "2026-01-04T00:00:00+00:00"
        )

        val merged = AppSharedState.children["lww_dirty_new"]!!
        assertEquals(77, merged.balance)
        // merge якорится к серверной версии: serverVersion(0) + 1
        assertEquals(1L, merged.stateVersion)
        assertTrue(SyncStatus.isChildDirty("lww_dirty_new"))
    }

    @Test
    fun `echo of already synced version is skipped`() = runBlocking {
        val local = child("lww_echo", ts = 3_000, balance = 10)
        AppSharedState.putChild(local)

        // Серверный updated_at уже применён — повторное событие (echo push'а)
        // не должно менять состояние и дёргать UI.
        SyncStatus.setCloudVersion("lww_echo", "2026-01-05T00:00:00+00:00")
        val remote = child("lww_echo", ts = 4_000, balance = 88)
        val json = AppStateStorage.serializeSingleChild(remote)
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "lww_echo", json,
            remoteUpdatedAt = "2026-01-05T00:00:00+00:00"
        )

        assertEquals(10, AppSharedState.children["lww_echo"]!!.balance)
    }

    @Test
    fun `server version 6 merges over dirty local version 5 and keeps dirty`() = runBlocking {
        val local = child("ver_test", ts = 10_000, balance = 10).copy(stateVersion = 5)
        AppSharedState.putChild(local)
        SyncStatus.markDirty("ver_test")

        val remote = child("ver_test", ts = 1_000, balance = 500).copy(stateVersion = 6)
        val json = AppStateStorage.serializeSingleChild(remote)
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "ver_test", json,
            remoteUpdatedAt = "2026-01-06T00:00:00+00:00",
            remoteStateVersion = 6
        )

        val merged = AppSharedState.children["ver_test"]!!
        assertEquals(500, merged.balance)
        // merge якорится к серверной версии: 6 + 1
        assertEquals(7L, merged.stateVersion)
        assertTrue(SyncStatus.isChildDirty("ver_test"))
    }

    @Test
    fun `dirty merge keeps local edits that are absent on the server`() = runBlocking {
        val local = child("lww_keep_edits", ts = 1_000, balance = 50).copy(
            stateVersion = 1,
            boughtMinutesToday = 30,
            dreamTarget = 100,
            dreamSaved = 40
        )
        AppSharedState.putChild(local)
        SyncStatus.markDirty("lww_keep_edits")

        // В облаке — старая версия без локальных правок.
        val remote = child("lww_keep_edits", ts = 1_000, balance = 50).copy(
            stateVersion = 2,
            boughtMinutesToday = 0,
            dreamTarget = 100,
            dreamSaved = 0
        )
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "lww_keep_edits",
            AppStateStorage.serializeSingleChild(remote),
            remoteStateVersion = 2
        )

        val merged = AppSharedState.children["lww_keep_edits"]!!
        assertEquals(30, merged.boughtMinutesToday)
        assertEquals(40, merged.dreamSaved)
        assertEquals(3L, merged.stateVersion)
        assertTrue(SyncStatus.isChildDirty("lww_keep_edits"))
    }

    @Test
    fun `remote apply keeps local pinCode when cloud value is empty`() = runBlocking {
        // Сервер вырезает хеш PIN в таблицу child_pins, поэтому в state_json
        // из облака pinCode всегда пустой — локальный хеш затираться не должен.
        val local = child("pin_keep", ts = 1_000, balance = 10).copy(
            stateVersion = 1,
            pinCode = "salt:hash"
        )
        AppSharedState.putChild(local)
        SyncStatus.markClean("pin_keep")

        val remote = child("pin_keep", ts = 2_000, balance = 20).copy(
            stateVersion = 2,
            pinCode = ""
        )
        AppStateStorage.applyRemoteChildJsonAsync(
            context, "pin_keep",
            AppStateStorage.serializeSingleChild(remote),
            remoteStateVersion = 2
        )

        val applied = AppSharedState.children["pin_keep"]!!
        assertEquals("salt:hash", applied.pinCode)
        assertEquals(20, applied.balance)
        assertFalse(SyncStatus.isChildDirty("pin_keep"))
    }

    @Test
    fun `remote delete removes local profile and clears dirty`() = runBlocking {
        AppSharedState.putChild(child("remote_deleted", ts = 1_000, balance = 40).copy(stateVersion = 4))
        SyncStatus.markDirty("remote_deleted")

        AppStateStorage.applyRemoteChildDeleteAsync(context, "remote_deleted")

        assertNull(AppSharedState.children["remote_deleted"])
        assertFalse(SyncStatus.isChildDirty("remote_deleted"))
    }

    // ---------- инкрементальный pull: курсор ----------

    @Test
    fun `pull cursor subtracts overlap and rejects garbage`() {
        // Курсор сдвигается назад на overlap — строки, изменённые в ту же
        // секунду, не теряются.
        assertEquals(
            "2026-01-01T00:00:00Z",
            ProfileSync.pullSinceIso("2026-01-01T00:01:00+00:00", overlapSec = 60)
        )
        assertEquals(
            "2026-01-01T00:00:00Z",
            ProfileSync.pullSinceIso("2026-01-01T00:00:30+00:00", overlapSec = 30)
        )
        // Нет курсора / нераспознанный формат — нужен полный pull.
        assertNull(ProfileSync.pullSinceIso(null))
        assertNull(ProfileSync.pullSinceIso(""))
        assertNull(ProfileSync.pullSinceIso("not-a-timestamp"))
    }

    @Test
    fun `maxUpdatedAt returns newest server timestamp`() {
        val rows = listOf(
            FamilyProfileRowTs(user_id = "a", state_json = "{}", updatedAt = "2026-01-01T10:00:00+00:00"),
            FamilyProfileRowTs(user_id = "b", state_json = "{}", updatedAt = "2026-01-02T10:00:00+00:00"),
            FamilyProfileRowTs(user_id = "c", state_json = "{}", updatedAt = null)
        )
        assertEquals("2026-01-02T10:00:00+00:00", ProfileSync.maxUpdatedAt(rows))
        assertNull(ProfileSync.maxUpdatedAt(emptyList()))
    }
}
