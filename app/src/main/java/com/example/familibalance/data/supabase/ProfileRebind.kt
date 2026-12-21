package com.example.familibalance.data.supabase

import android.content.Context
import android.util.Log
import com.example.familibalance.data.SecurePrefs
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.security.SecureRandom
import java.util.Base64

/**
 * Самовосстановление привязки сессии ребёнка к строке `family_profiles`.
 *
 * ПРОБЛЕМА (инцидент 2026-12-21 07:44 UTC): после сброса сессии
 * `signInAnonymously()` выдаёт НОВЫЙ `auth.uid()`, а в строке остаётся
 * прежний `auth_user_id`. RPC `save_profile_state` отвечает
 * `reason='auth_mismatch'` и запись ребёнка не уходит в облако, dirty-метка
 * не снимается (`isSynced = false`). Перепривязать сессию умеет только
 * `claim_child_profile`, но он требует ОТКРЫТЫЙ PIN, которого у клиента нет
 * (в `state_json` pinCode пуст, хэш PIN лежит в `child_pins` на сервере).
 *
 * РЕШЕНИЕ: «секрет устройства» — 32 случайных байта (base64url). Генерируется
 * один раз после успешного входа по PIN, хранится локально в SecurePrefs и на
 * сервере в виде sha256 (таблица `child_devices`, клиентам недоступна).
 * По нему `rebind_child_session` переставляет `auth_user_id` на текущую сессию.
 *
 * Секрет НИКОГДА не логируется.
 */
internal object ProfileRebind {

    private const val PREFS_NAME = "child_session_prefs"
    private const val KEY_PREFIX = "device_secret_"
    private const val SECRET_BYTES = 32

    /**
     * Нужно ли восстановление привязки перед push.
     *
     * Пустой `localAuthUserId` — тоже повод: локальная копия могла не сохранить
     * uid (либо строка ещё не привязана). Владение всё равно проверяется на
     * сервере (bind_child_device / rebind_child_session), а с существующей
     * сессией без привязки push гарантированно упрётся в auth_mismatch.
     * Нет сессии — чинить нечего (false).
     */
    fun needsRebind(sessionUid: String?, localAuthUserId: String?): Boolean {
        if (sessionUid.isNullOrBlank()) return false
        return localAuthUserId.isNullOrBlank() || localAuthUserId != sessionUid
    }

    /**
     * Нужна ли перепривязка ИМЕННО этому устройству.
     *
     * Родительская сессия (есть email) авторизуется для строк детей по
     * parent_user_id — её auth.uid никогда не совпадает с auth_user_id
     * ребёнка, и перепривязка ей не нужна (а попытка repair без секрета
     * заблокировала бы push родителя). Перепривязываемся только с анонимной
     * сессии устройства ребёнка.
     */
    fun needsRebindForSession(
        sessionUid: String?,
        sessionEmail: String?,
        localAuthUserId: String?
    ): Boolean = sessionEmail.isNullOrBlank() && needsRebind(sessionUid, localAuthUserId)

    /** Секрет устройства профиля (null — устройство ещё не привязывалось по PIN). */
    fun secret(context: Context, childId: String): String? {
        val prefs = SecurePrefs.get(context.applicationContext, PREFS_NAME)
        return prefs.getString(KEY_PREFIX + childId, null)?.takeIf { it.length >= 32 }
    }

    /** Возвращает секрет устройства, генерируя его при первом обращении. */
    fun ensureSecret(context: Context, childId: String): String {
        secret(context, childId)?.let { return it }
        val bytes = ByteArray(SECRET_BYTES).also { SecureRandom().nextBytes(it) }
        val value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        SecurePrefs.get(context.applicationContext, PREFS_NAME)
            .edit()
            .putString(KEY_PREFIX + childId, value)
            .apply()
        return value
    }

    /**
     * Привязывает секрет устройства к строке (best-effort).
     * Вызывать ТОЛЬКО после успешного входа по PIN (`claim_child_profile`
     * уже сделал сессию владельцем строки) — иначе сервер ответит false.
     */
    suspend fun bind(context: Context, childId: String): Boolean {
        val supabase = SupabaseManager.client ?: return false
        val value = ensureSecret(context, childId)
        return try {
            SupabaseManager.ensureSession()
            val result = supabase.postgrest.rpc(
                "bind_child_device",
                buildJsonObject {
                    put("p_child_id", JsonPrimitive(childId))
                    put("p_secret", JsonPrimitive(value))
                }
            )
            val ok = result.data.trim().removeSurrounding("\"").equals("true", ignoreCase = true)
            Log.d("ProfileRebind", "bind_child_device $childId: $ok")
            ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfileRebind", "bind_child_device $childId failed: ${e.message}")
            false
        }
    }

    /**
     * Перепривязывает `auth_user_id` строки к текущей сессии по секрету устройства.
     * Секрета нет — восстановление невозможно, нужен вход по PIN.
     */
    suspend fun repair(context: Context, childId: String): Boolean {
        val supabase = SupabaseManager.client ?: return false
        val value = secret(context, childId)
        if (value == null) {
            Log.e("ProfileRebind", "repair $childId: device_secret отсутствует — нужен вход по PIN")
            return false
        }
        return try {
            val result = supabase.postgrest.rpc(
                "rebind_child_session",
                buildJsonObject {
                    put("p_child_id", JsonPrimitive(childId))
                    put("p_secret", JsonPrimitive(value))
                }
            )
            val ok = result.data.trim().removeSurrounding("\"").equals("true", ignoreCase = true)
            Log.d("ProfileRebind", "rebind_child_session $childId: $ok")
            ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfileRebind", "rebind_child_session $childId failed: ${e.message}")
            false
        }
    }
}
