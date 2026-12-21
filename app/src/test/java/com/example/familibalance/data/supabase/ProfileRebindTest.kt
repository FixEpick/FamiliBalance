package com.example.familibalance.data.supabase

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тесты самовосстановления привязки сессии ребёнка:
 *  - когда нужна перепривязка (auth_user_id != uid сессии);
 *  - разбор поля reason в ответе save_profile_state
 *    (миграция 20261219000000).
 */
class ProfileRebindTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // ---------- needsRebind ----------

    @Test
    fun needsRebind_trueWhenSessionChangedAfterReset() {
        // Инцидент 2026-12-21: в строке старый uid, сессия — новая анонимная.
        assertTrue(
            ProfileRebind.needsRebind(
                sessionUid = "b44c04dd-1329-48b6-99ff-7e552ec69350",
                localAuthUserId = "3c15893d-a862-4bef-afbe-6546e801e174"
            )
        )
    }

    @Test
    fun needsRebind_falseWhenUidsMatch() {
        assertFalse(ProfileRebind.needsRebind("uid-1", "uid-1"))
    }

    @Test
    fun needsRebind_trueWhenLocalAuthUserIdBlank() {
        // Пустой локальный uid — тоже повод: локальная копия могла не сохранить
        // привязку; владение проверяется на сервере (bind/rebind).
        assertTrue(ProfileRebind.needsRebind("uid-1", ""))
        assertTrue(ProfileRebind.needsRebind("uid-1", "   "))
        assertTrue(ProfileRebind.needsRebind("uid-1", null))
    }

    @Test
    fun needsRebind_falseWhenNoSession() {
        assertFalse(ProfileRebind.needsRebind(null, "uid-1"))
        assertFalse(ProfileRebind.needsRebind("", "uid-1"))
    }

    // ---------- needsRebindForSession ----------

    @Test
    fun needsRebindForSession_falseForParentSession() {
        // Родительская сессия (есть email) авторизуется по parent_user_id:
        // её uid никогда не совпадает с auth_user_id ребёнка, но перепривязка
        // не нужна — иначе push родителя блокировался бы (регрессия).
        assertFalse(
            ProfileRebind.needsRebindForSession(
                sessionUid = "71952524-511e-474f-8c88-1c1c9a00b12c",
                sessionEmail = "parent@example.com",
                localAuthUserId = "3c15893d-a862-4bef-afbe-6546e801e174"
            )
        )
    }

    @Test
    fun needsRebindForSession_trueForAnonymousChildSession() {
        assertTrue(
            ProfileRebind.needsRebindForSession(
                sessionUid = "b44c04dd-1329-48b6-99ff-7e552ec69350",
                sessionEmail = null,
                localAuthUserId = "3c15893d-a862-4bef-afbe-6546e801e174"
            )
        )
    }

    @Test
    fun needsRebindForSession_trueWhenAuthUserIdBlank() {
        // Строка без локального authUserId: анонимная сессия → идём в bind.
        assertTrue(
            ProfileRebind.needsRebindForSession(
                sessionUid = "b44c04dd-1329-48b6-99ff-7e552ec69350",
                sessionEmail = null,
                localAuthUserId = ""
            )
        )
        // У родителя и пустой, и любой другой uid — всё равно false.
        assertFalse(
            ProfileRebind.needsRebindForSession(
                sessionUid = "71952524-511e-474f-8c88-1c1c9a00b12c",
                sessionEmail = "parent@example.com",
                localAuthUserId = ""
            )
        )
    }

    // ---------- SaveProfileResponse.reason ----------

    @Test
    fun response_parsesAuthMismatchWithoutActualState() {
        val raw = """{"success":false,"reason":"auth_mismatch","current_version":120,"actual_state":null}"""
        val resp = json.decodeFromString<SaveProfileResponse>(raw)
        assertFalse(resp.success)
        assertEquals(ProfileSync.REASON_AUTH_MISMATCH, resp.reason)
        assertEquals(120L, resp.currentVersion)
        assertNull(resp.actualState)
    }

    @Test
    fun response_parsesConflictWithActualState() {
        val raw = """{"success":false,"reason":"conflict","current_version":135,"actual_state":"{}"}"""
        val resp = json.decodeFromString<SaveProfileResponse>(raw)
        assertEquals(ProfileSync.REASON_CONFLICT, resp.reason)
        assertEquals("{}", resp.actualState)
    }

    @Test
    fun response_parsesOk() {
        val raw = """{"success":true,"reason":"ok","current_version":121,"actual_state":"{}"}"""
        val resp = json.decodeFromString<SaveProfileResponse>(raw)
        assertTrue(resp.success)
        assertEquals(ProfileSync.REASON_OK, resp.reason)
        assertEquals(121L, resp.currentVersion)
    }

    @Test
    fun response_parsesSignupRequired() {
        val raw = """{"success":false,"reason":"signup_required","current_version":0,"actual_state":null}"""
        val resp = json.decodeFromString<SaveProfileResponse>(raw)
        assertEquals(ProfileSync.REASON_SIGNUP_REQUIRED, resp.reason)
        assertEquals(0L, resp.currentVersion)
    }

    @Test
    fun response_legacyServerWithoutReason_stillParsed() {
        // Старый сервер (до миграции): поля reason нет — поведение как раньше.
        val raw = """{"success":false,"current_version":120,"actual_state":"{}"}"""
        val resp = json.decodeFromString<SaveProfileResponse>(raw)
        assertNull(resp.reason)
        assertEquals(120L, resp.currentVersion)
        assertEquals("{}", resp.actualState)
    }
}
