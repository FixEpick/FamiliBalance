package com.example.familibalance.data.supabase

import android.content.Context
import android.util.Log
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppStateStorage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.OffsetDateTime

@Serializable
data class FamilyProfileRow(
    val user_id: String,
    val state_json: String,
    @SerialName("parent_user_id") val parentUserId: String? = null,
    @SerialName("parent_email") val parentEmail: String? = null,
    /** auth.uid анонимной сессии ребёнка — нужен Realtime/RLS на устройстве ребёнка. */
    @SerialName("auth_user_id") val authUserId: String? = null,
    val status: String? = null,
    @SerialName("state_version") val stateVersion: Long = 0
)

/** Строка с серверным updated_at — только для SELECT (в upsert не входит,
 *  чтобы не затирать значение триггера). */
@Serializable
data class FamilyProfileRowTs(
    val user_id: String,
    val state_json: String,
    @SerialName("parent_user_id") val parentUserId: String? = null,
    @SerialName("parent_email") val parentEmail: String? = null,
    @SerialName("auth_user_id") val authUserId: String? = null,
    val status: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("state_version") val stateVersion: Long = 0
)

@Serializable
data class SaveProfileResponse(
    val success: Boolean,
    @SerialName("current_version") val currentVersion: Long = 0,
    @SerialName("actual_state") val actualState: String? = null,
    /**
     * Причина отказа (миграция 20261219000000):
     * 'ok' | 'conflict' | 'auth_mismatch' | 'signup_required'.
     * null — старый сервер без поля (обратная совместимость).
     */
    val reason: String? = null
)

/**
 * Синхронизация профилей: pull из облака, регистрация pending-заявок,
 * фильтрация видимости и разрешение конфликтов.
 *
 * Push-часть (загрузка фото, save_profile_state, fallback-upsert) вынесена
 * в [ProfilePush] — см. [pushChildProfile].
 */
internal object ProfileSync {

    /** Значения поля reason в ответе save_profile_state. */
    const val REASON_OK = "ok"
    const val REASON_CONFLICT = "conflict"
    const val REASON_AUTH_MISMATCH = "auth_mismatch"
    const val REASON_SIGNUP_REQUIRED = "signup_required"

    /**
     * Техническая причина последнего сбоя отправки pending-заявки.
     * Пишется из [registerPendingProfileCore] и читается UI в DEBUG-сборке
     * (экран ожидания), чтобы было видно ответ сервера:
     * «new row violates row-level security policy … (42501)»,
     * «Could not find the function … register_child_profile» и т.п.
     */
    @Volatile
    var lastPendingRegistrationError: String? = null
        private set

    /**
     * Last-writer-wins: удалённая версия state_json новее локальной?
     *
     * Основной критерий — монотонный [stateVersion] (не зависит от расхождения
     * часов устройств). При равных версиях — legacy-профили без счётчика
     * (оба 0) или одновременные правки — fallback на клиентский
     * stateUpdatedAt (epoch ms).
     */
    internal fun isRemoteStateNewer(
        remoteVersion: Long,
        remoteTs: Long,
        localVersion: Long,
        localTs: Long
    ): Boolean = when {
        remoteVersion > localVersion -> true
        remoteVersion < localVersion -> false
        else -> remoteTs > 0 && remoteTs > localTs
    }

    /**
     * Пары версий для save_profile_state.
     *
     * Модель версий: при каждом локальном изменении профиль получает
     * инкремент `stateVersion` (FamilyRepositoryImpl.updateChildProfile).
     * Значит в момент push `stateVersion` — это НОВАЯ ревизия, а версия
     * строки на сервере — предыдущая (`stateVersion - 1`).
     *
     * RPC save_profile_state обновляет строку только если
     * `p_expected_version` равен текущей `state_version`, а триггер
     * enforce_family_profiles_version требует, чтобы
     * `state_json->>'stateVersion'` было СТРОГО больше версии строки.
     *
     * Регресс (исправлено в v2.5.6): клиент отправлял `expected == payload`,
     * сервер отвечал «конфликт версий», локальные изменения ребёнка
     * откатывались из облака и никогда не сохранялись.
     */
    internal data class PushVersions(val expected: Long, val payload: Long)

    internal fun pushVersionsFor(localVersion: Long): PushVersions = PushVersions(
        expected = (localVersion - 1).coerceAtLeast(0),
        payload = localVersion
    )

    /** JSON для state_json: несёт новую (уже инкрементированную) версию как есть. */
    internal fun buildPushStateJson(child: ChildProfileState): String =
        AppStateStorage.serializeSingleChild(child)

    /** JSON для чтения stateUpdatedAt из удалённого state_json (last-writer-wins). */
    internal val stateJsonFormat = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    /**
     * Курсор инкрементального pull: `updated_at > (since − overlapSec)`.
     *
     * Запас [overlapSec] секунд компенсирует расхождение часов и границу
     * секунды — строки, изменённые в тот же момент, что и курсор, не теряются
     * (повторно применённая строка отсеивается LWW в applyRemoteChildJsonAsync).
     * null — курсора нет / не распознан: нужен полный pull.
     */
    internal fun pullSinceIso(since: String?, overlapSec: Long = 60): String? {
        if (since.isNullOrBlank()) return null
        val instant = runCatching { OffsetDateTime.parse(since).toInstant() }.getOrNull() ?: return null
        return instant.minusSeconds(overlapSec).toString()
    }

    /** Самый свежий серверный updated_at выборки — новый курсор pull. */
    internal fun maxUpdatedAt(rows: List<FamilyProfileRowTs>): String? =
        rows.mapNotNull { it.updatedAt?.takeIf { ts -> ts.isNotBlank() } }
            .reduceOrNull { a, b -> if (SyncStatus.isTsNewer(b, a)) b else a }

    /**
     * Загружает строки family_profiles и применяет видимые текущему пользователю.
     *
     * @param full true — забрать все видимые строки (cold start, смена сессии);
     *             false — только изменённые после курсора [SyncStatus.lastPullAt].
     * @param onlyChildId точечный pull одного профиля (сразу после его push).
     */
    suspend fun loadProfilesFromCloud(
        context: Context,
        full: Boolean = false,
        onlyChildId: String? = null
    ) {
        val supabase = SupabaseManager.client ?: return
        SupabaseManager.ensureSession()
        try {
            val since: String? =
                if (full || onlyChildId != null) null else pullSinceIso(SyncStatus.lastPullAt())

            val rows = supabase.from("family_profiles")
                .select(
                    columns = Columns.list(
                        "user_id", "state_json", "parent_user_id", "parent_email",
                        "auth_user_id", "status", "updated_at", "state_version"
                    )
                ) {
                    when {
                        onlyChildId != null -> filter { eq("user_id", onlyChildId) }
                        since != null -> filter { gt("updated_at", since) }
                    }
                }
                .decodeList<FamilyProfileRowTs>()

            val currentUser = runCatching { supabase.auth.currentUserOrNull() }.getOrNull()
            val uid = currentUser?.id
            val email = currentUser?.email

            rows.filter { isRowVisibleToUser(it, uid, email) }
                .forEach { row ->
                    AppStateStorage.applyRemoteChildJsonAsync(
                        context, row.user_id, row.state_json, row.parentUserId,
                        row.status, row.authUserId, row.updatedAt, row.stateVersion
                    )
                }

            // Курсор двигаем только общим pull (не точечным): иначе строки
            // других детей, не попавшие в выборку, были бы пропущены навсегда.
            if (onlyChildId == null) {
                SyncStatus.setLastPullAt(maxUpdatedAt(rows))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("SupabaseManager", "Ошибка загрузки профилей из облака: ${e.message}")
        }
    }

    /**
     * Ручная перезагрузка всех видимых профилей из облака.
     * Вызывается кнопкой «Синхронизировать с сервером» — pull-часть синхронизации.
     */
    fun refreshFromCloud(context: Context, full: Boolean = false, onlyChildId: String? = null) {
        if (SupabaseManager.client == null) return
        SupabaseManager.scope.launch(SupabaseManager.exceptionHandler) {
            loadProfilesFromCloud(context, full = full, onlyChildId = onlyChildId)
            // Общий pull — повод дослать dirty-профили (например, после смены
            // сессии или ручной синхронизации). Точечный pull идёт сразу после
            // push и хук не дёргает, иначе получился бы каскад push→pull→push.
            if (onlyChildId == null) SupabaseManager.onCloudRefresh?.invoke()
        }
    }

    /**
     * Регистрирует pending-профиль ребёнка в family_profiles.
     *
     * Основной путь — RPC `register_child_profile` (security definer):
     * сервер сам находит parent_user_id по email родителя и вставляет
     * строку со status='pending', auth_user_id = auth.uid(). Обходит
     * RLS-ограничения прямого INSERT с анонимной сессии ребёнка.
     *
     * Fallback — прямой upsert (работает там, где RLS разрешает insert,
     * и на старых бэкендах без RPC). Возвращает true, только если
     * запись подтверждена.
     */
    suspend fun registerPendingProfile(child: ChildProfileState): Boolean {
        val supabase = SupabaseManager.client
        if (supabase == null) {
            lastPendingRegistrationError = "SupabaseManager.client = null (не задан SUPABASE_URL/ANON_KEY)"
            return false
        }
        return try {
            SupabaseManager.ensureSession()
            registerPendingProfileRemote(supabase, child)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("SupabaseManager", "registerPendingProfile failed для ${child.id}: ${e.message}", e)
            lastPendingRegistrationError = "${e::class.simpleName}: ${e.message}".take(400)
            false
        }
    }

    /**
     * Сетевой путь регистрации: RPC register_child_profile, при недоступности —
     * прямой upsert. Вынесен отдельно для unit-тестов через
     * [registerPendingProfileCore].
     */
    private suspend fun registerPendingProfileRemote(
        supabase: SupabaseClient,
        child: ChildProfileState
    ): Boolean {
        val jsonString = AppStateStorage.serializeSingleChild(child)
        return registerPendingProfileCore(
            child = child,
            rpcCall = {
                val result = supabase.postgrest.rpc(
                    "register_child_profile",
                    buildJsonObject {
                        put("p_user_id", JsonPrimitive(child.id))
                        put("p_name", JsonPrimitive(child.name))
                        put("p_parent_email", JsonPrimitive(child.parentEmail))
                        put("p_state_json", JsonPrimitive(jsonString))
                    }
                )
                // RPC может вернуть false без исключения (например, родитель
                // с таким email ещё не зарегистрирован). Раньше это молча
                // считалось успехом — заявка терялась, а родитель её не видел.
                // Пустой ответ (функция returns void) — это успех.
                val raw = result.data.trim().removeSurrounding("\"").lowercase()
                if (raw == "false" || raw == "0") {
                    throw IllegalStateException(
                        "register_child_profile вернул false " +
                            "(родитель '${child.parentEmail}' не найден в auth.users?)"
                    )
                }
            },
            upsertCall = {
                supabase.from("family_profiles").upsert(
                    FamilyProfileRow(
                        user_id = child.id,
                        state_json = jsonString,
                        parentUserId = child.parentUserId.ifBlank { null },
                        parentEmail = child.parentEmail.ifBlank { null },
                        authUserId = child.authUserId.ifBlank { null },
                        status = child.status.ifBlank { "pending" },
                        stateVersion = child.stateVersion
                    )
                )
            }
        )
    }

    /**
     * Ядро регистрации pending-профиля без сети: пробует RPC, при любой
     * ошибке (кроме отмены корутины) откатывается на upsert.
     * Возвращает true только при подтверждённой записи.
     */
    internal suspend fun registerPendingProfileCore(
        child: ChildProfileState,
        rpcCall: suspend () -> Unit,
        upsertCall: suspend () -> Unit
    ): Boolean {
        try {
            rpcCall()
            lastPendingRegistrationError = null
            Log.d("SupabaseManager", "register_child_profile RPC ok для ${child.id}")
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Причина сохраняется для DEBUG-диагностики на экране ожидания:
            // чаще всего это отсутствующая RPC-функция или отключённый Anonymous Sign-Ins.
            lastPendingRegistrationError =
                "RPC register_child_profile: ${e::class.simpleName}: ${e.message}".take(400)
            Log.w("SupabaseManager", "register_child_profile RPC недоступен для ${child.id} (${e.message}) — fallback на upsert")
        }
        return try {
            upsertCall()
            lastPendingRegistrationError = null
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Именно этот текст чаще всего и есть ответ сервера:
            // new row violates row-level security policy for table "family_profiles" (42501)
            lastPendingRegistrationError =
                "upsert family_profiles: ${e::class.simpleName}: ${e.message}".take(400)
            Log.e("SupabaseManager", "registerPendingProfile upsert failed для ${child.id}: ${e.message}")
            false
        }
    }

    /**
     * Изоляция данных: авторизованный родитель видит только свои профили.
     */
    fun isRowVisibleToUser(row: FamilyProfileRowTs, uid: String?, email: String?): Boolean {
        if (uid == null) return false
        if (row.user_id == uid) return true
        if (row.parentUserId == uid) return true
        if (!row.authUserId.isNullOrBlank() && row.authUserId == uid) return true
        if (!row.parentUserId.isNullOrBlank()) return false
        val rowParentEmail = row.parentEmail
        if (!rowParentEmail.isNullOrBlank()) {
            return !email.isNullOrBlank() && rowParentEmail.equals(email, ignoreCase = true)
        }
        val parentEmail = runCatching {
            Json.parseToJsonElement(row.state_json)
                .jsonObject["parentEmail"]
                ?.jsonPrimitive?.contentOrNull
        }.getOrNull()
        return !email.isNullOrBlank() && parentEmail.equals(email, ignoreCase = true)
    }

    /**
     * Отправляет обновлённое состояние конкретного ребёнка в Supabase
     * через RPC save_profile_state в последовательной очереди (см. [ProfilePush]).
     */
    fun pushChildProfile(context: Context, child: ChildProfileState, onResult: ((Boolean) -> Unit)? = null) =
        ProfilePush.pushChildProfile(context, child, onResult)

    /**
     * Слияние при конфликте версий save_profile_state: делегируется в [ProfileMerge].
     */
    internal fun mergeConflictState(
        serverChild: ChildProfileState,
        freshLocal: ChildProfileState,
        serverVersion: Long
    ): ChildProfileState = ProfileMerge.mergeConflictState(serverChild, freshLocal, serverVersion)

    fun isRlsOrAuthError(e: Exception): Boolean {
        val msg = e.message.orEmpty()
        val className = e::class.simpleName.orEmpty()
        return msg.contains("row-level security", ignoreCase = true) ||
                msg.contains("new row violates", ignoreCase = true) ||
                msg.contains("401") ||
                msg.contains("403") ||
                msg.contains("Unauthorized", ignoreCase = true) ||
                msg.contains("JWT", ignoreCase = true) ||
                className.contains("Unauthorized", ignoreCase = true)
    }
}
