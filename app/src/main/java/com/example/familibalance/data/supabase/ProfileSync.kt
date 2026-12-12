package com.example.familibalance.data.supabase

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import android.util.Log
import com.example.familibalance.data.model.ChildProfileDto
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.storage.AppStateStorage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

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
    @SerialName("actual_state") val actualState: String? = null
)

/** Синхронизация профилей: pull из облака, push в облако, фильтрация видимости. */
internal object ProfileSync {

    private val pushMutex = Mutex()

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

    /** JSON для чтения stateUpdatedAt из удалённого state_json (last-writer-wins). */
    private val stateJsonFormat = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    /** Загружает строки family_profiles и применяет видимые текущему пользователю. */
    suspend fun loadProfilesFromCloud(context: Context) {
        val supabase = SupabaseManager.client ?: return
        SupabaseManager.ensureSession()
        try {
            val rows = supabase.from("family_profiles")
                .select(columns = Columns.list("user_id", "state_json", "parent_user_id", "parent_email", "auth_user_id", "status", "updated_at", "state_version"))
                .decodeList<FamilyProfileRowTs>()

            val currentUser = runCatching { supabase.auth.currentUserOrNull() }.getOrNull()
            val uid = currentUser?.id
            val email = currentUser?.email

            rows.filter { isRowVisibleToUser(it, uid, email) }
                .forEach { row ->
                    AppStateStorage.applyRemoteChildJsonAsync(context, row.user_id, row.state_json, row.parentUserId, row.status, row.authUserId, row.updatedAt, row.stateVersion)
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
    fun refreshFromCloud(context: Context) {
        if (SupabaseManager.client == null) return
        SupabaseManager.scope.launch(SupabaseManager.exceptionHandler) {
            loadProfilesFromCloud(context)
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
        val supabase = SupabaseManager.client ?: return false
        return try {
            SupabaseManager.ensureSession()
            registerPendingProfileRemote(supabase, child)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("SupabaseManager", "registerPendingProfile failed для ${child.id}: ${e.message}", e)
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
                supabase.postgrest.rpc(
                    "register_child_profile",
                    buildJsonObject {
                        put("p_user_id", JsonPrimitive(child.id))
                        put("p_name", JsonPrimitive(child.name))
                        put("p_parent_email", JsonPrimitive(child.parentEmail))
                        put("p_state_json", JsonPrimitive(jsonString))
                    }
                )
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
            Log.d("SupabaseManager", "register_child_profile RPC ok для ${child.id}")
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("SupabaseManager", "register_child_profile RPC недоступен для ${child.id} (${e.message}) — fallback на upsert")
        }
        return try {
            upsertCall()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
     * через RPC save_profile_state в последовательной очереди (pushMutex).
     */
    fun pushChildProfile(context: Context, child: ChildProfileState, onResult: ((Boolean) -> Unit)? = null) {
        if (child.status == "pending") {
            onResult?.invoke(false)
            return
        }
        val supabase = SupabaseManager.client ?: run {
            onResult?.invoke(false)
            return
        }

        SupabaseManager.scope.launch(SupabaseManager.exceptionHandler) {
            // onResult должен вызваться РОВНО один раз на любом пути выхода
            // (успех, конфликт версий, uploadFailed, нет сессии, сеть, отмена):
            // FamilyRepositoryImpl считает pendingPushes по этому колбэку,
            // пропущенный вызов вешал индикатор синхронизации до watchdog'а.
            var reported = false
            fun report(ok: Boolean) {
                if (!reported) {
                    reported = true
                    onResult?.invoke(ok)
                }
            }
            try {
            SupabaseManager.ensureSession()
            pushMutex.withLock {
                try {
                    var hasUploadedNewPhoto = false
                    var uploadFailed = false

                    val closetUrl = child.closetPhotoUrl
                    val roomUrl = child.roomPhotoUrl
                    val diaryUrl = child.diaryPhotoUrl
                    val bonusPhotos = child.bonusQuests.map { it.id to it.photoUrl }
                    val customPhotos = child.customQuests.map { it.id to it.photoUrl }
                    val pendingPhotos = child.pendingQuests.mapIndexed { i, q -> i to q.photoUri }

                    suspend fun uploadIfLocal(current: String?): String? {
                        if (current.isNullOrBlank()) return current
                        val uri = runCatching { current.toUri() }.getOrNull() ?: return current
                        val scheme = uri.scheme?.lowercase()
                        if (scheme == "http" || scheme == "https") return current
                        val publicUrl = withTimeoutOrNull(30_000) {
                            PhotoStorage.uploadPhotoToStorage(context, child.id, uri)
                        }
                        if (publicUrl == null) {
                            uploadFailed = true
                            return current
                        }
                        com.example.familibalance.util.PhotoStorage
                            .deleteLocalFileIfPresent(context, current)
                        hasUploadedNewPhoto = true
                        return publicUrl
                    }

                    val newCloset = uploadIfLocal(closetUrl)
                    val newRoom = uploadIfLocal(roomUrl)
                    val newDiary = uploadIfLocal(diaryUrl)
                    val newBonus = bonusPhotos.map { (id, url) -> id to uploadIfLocal(url) }
                    val newCustom = customPhotos.map { (id, url) -> id to uploadIfLocal(url) }

                    val newPending = pendingPhotos.map { (index, uri) ->
                        if (uri != null) {
                            val scheme = uri.scheme?.lowercase()
                            if (scheme != "http" && scheme != "https") {
                                val publicUrl = withTimeoutOrNull(30_000) {
                                    PhotoStorage.uploadPhotoToStorage(context, child.id, uri)
                                }
                                if (publicUrl != null) {
                                    com.example.familibalance.util.PhotoStorage
                                        .deleteLocalFileIfPresent(context, uri.toString())
                                    hasUploadedNewPhoto = true
                                    index to publicUrl.toUri()
                                } else {
                                    uploadFailed = true
                                    index to uri
                                }
                            } else index to uri
                        } else index to uri
                    }

                    if (uploadFailed) {
                        AppStateStorage.saveLocalOnly(context)
                        SyncStatus.markDirty(child.id)
                        report(false)
                        Log.w("SupabaseManager", "Профиль ${child.id}: фото не загружено — state сохранен локально (PENDING), push отложен")
                        return@withLock
                    }

                    val currentUser = runCatching { supabase.auth.currentUserOrNull() }.getOrNull()
                    if (currentUser == null) {
                        report(false)
                        return@withLock
                    }

                    val updatedChild = withContext(Dispatchers.Main) {
                        AppSharedState.write {
                            val fresh = AppSharedState.children[child.id] ?: child
                            var updated = fresh.copy(
                                closetPhotoUrl = if (fresh.closetPhotoUrl == child.closetPhotoUrl) newCloset else fresh.closetPhotoUrl,
                                roomPhotoUrl = if (fresh.roomPhotoUrl == child.roomPhotoUrl) newRoom else fresh.roomPhotoUrl,
                                diaryPhotoUrl = if (fresh.diaryPhotoUrl == child.diaryPhotoUrl) newDiary else fresh.diaryPhotoUrl
                            )

                            newBonus.forEach { (id, url) ->
                                val origUrl = child.bonusQuests.firstOrNull { it.id == id }?.photoUrl
                                updated = updated.copy(
                                    bonusQuests = updated.bonusQuests.map {
                                        if (it.id == id && it.photoUrl == origUrl) it.copy(photoUrl = url) else it
                                    }
                                )
                            }

                            newCustom.forEach { (id, url) ->
                                val origUrl = child.customQuests.firstOrNull { it.id == id }?.photoUrl
                                updated = updated.copy(
                                    customQuests = updated.customQuests.map {
                                        if (it.id == id && it.photoUrl == origUrl) it.copy(photoUrl = url) else it
                                    }
                                )
                            }

                            newPending.forEach { (index, uri) ->
                                val origUri = child.pendingQuests.getOrNull(index)?.photoUri
                                if (index < updated.pendingQuests.size &&
                                    updated.pendingQuests[index].photoUri == origUri &&
                                    updated.pendingQuests[index].photoUri != uri
                                ) {
                                    updated = updated.copy(
                                        pendingQuests = updated.pendingQuests.mapIndexed { i, q ->
                                            if (i == index) q.copy(photoUri = uri) else q
                                        }
                                    )
                                }
                            }

                            AppSharedState.putChild(updated)
                            updated
                        }
                    }

                    if (hasUploadedNewPhoto) {
                        AppStateStorage.saveLocalOnly(context)
                    }

                    SyncStatus.markDirty(child.id)
                    val sessionParentUid = currentUser.id.takeIf { !currentUser.email.isNullOrBlank() }
                    val sessionAuthUid = currentUser.id.takeIf { currentUser.email.isNullOrBlank() }
                    val authId = updatedChild.authUserId.ifBlank { sessionAuthUid.orEmpty() }
                    val parentId = updatedChild.parentUserId.ifBlank { sessionParentUid.orEmpty() }

                    var currentChildToPush = updatedChild
                    var success = false
                    var attempts = 0

                    while (attempts < 2 && !success) {
                        attempts++
                        val jsonString = AppStateStorage.serializeSingleChild(currentChildToPush)

                        val resp = runCatching {
                            val result = supabase.postgrest.rpc(
                                "save_profile_state",
                                buildJsonObject {
                                    put("p_user_id", JsonPrimitive(child.id))
                                    put("p_new_state", JsonPrimitive(jsonString))
                                    put("p_expected_version", JsonPrimitive(currentChildToPush.stateVersion))
                                }
                            )
                            val element = Json.parseToJsonElement(result.data)
                            val obj = when (element) {
                                is JsonArray -> element.firstOrNull() as? JsonObject
                                is JsonObject -> element
                                else -> null
                            }
                            if (obj != null) {
                                SaveProfileResponse(
                                    success = obj["success"]?.jsonPrimitive?.contentOrNull?.toBoolean() ?: false,
                                    currentVersion = obj["current_version"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L,
                                    actualState = obj["actual_state"]?.jsonPrimitive?.contentOrNull
                                )
                            } else null
                        }.getOrNull()

                        if (resp?.success == true) {
                            success = true
                            val newVersion = resp.currentVersion
                            val now = System.currentTimeMillis()
                            AppSharedState.write {
                                AppSharedState.children[child.id]?.let { c ->
                                    AppSharedState.putChild(
                                        c.copy(
                                            stateVersion = newVersion,
                                            stateUpdatedAt = maxOf(c.stateUpdatedAt, now)
                                        )
                                    )
                                }
                            }
                            AppStateStorage.saveLocalOnly(context)
                            SyncStatus.markClean(child.id)
                            report(true)
                            Log.d("SupabaseManager", "Профиль ${child.id}: save_profile_state success, version=$newVersion")
                        } else if (resp != null && !resp.success) {
                            if (resp.currentVersion == 0L || resp.actualState.isNullOrBlank()) {
                                Log.d("SupabaseManager", "Профиль ${child.id}: save_profile_state вернул success=false (version=0 или пустой state), выполняем прямой fallback upsert")
                                val nextVersion = currentChildToPush.stateVersion + 1
                                supabase.from("family_profiles").upsert(
                                    FamilyProfileRow(
                                        user_id = child.id,
                                        state_json = jsonString,
                                        parentUserId = parentId.ifBlank { null },
                                        parentEmail = updatedChild.parentEmail.ifBlank { null },
                                        authUserId = authId.ifBlank { null },
                                        status = updatedChild.status.ifBlank { "active" },
                                        stateVersion = nextVersion
                                    )
                                )
                                AppSharedState.write {
                                    AppSharedState.children[child.id]?.let { c ->
                                        AppSharedState.putChild(
                                            c.copy(
                                                stateVersion = nextVersion,
                                                stateUpdatedAt = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                                AppStateStorage.saveLocalOnly(context)
                                SyncStatus.markClean(child.id)
                                success = true
                                report(true)
                                Log.d("SupabaseManager", "Профиль ${child.id} успешно сохранен через fallback upsert (version=$nextVersion)")
                                break
                            } else {
                                // Реальный конфликт версий (resp.currentVersion > 0)
                                Log.d("SupabaseManager", "Профиль ${child.id}: конфликт версий, server version=${resp.currentVersion}")
                                if (!resp.actualState.isNullOrBlank()) {
                                    val serverDto = stateJsonFormat.decodeFromString<ChildProfileDto>(resp.actualState)
                                    val serverChild = ChildProfileState.fromDto(serverDto).copy(
                                        parentUserId = parentId.ifBlank { serverDto.parentUserId },
                                        authUserId = authId.ifBlank { serverDto.authUserId },
                                        status = updatedChild.status.ifBlank { serverDto.status }
                                    )
                                    AppStateStorage.applyRemoteChildJsonAsync(
                                        context, child.id, resp.actualState,
                                        serverChild.parentUserId, serverChild.status, serverChild.authUserId, null, resp.currentVersion
                                    )

                                    if (attempts == 1) {
                                        val mergedChild = AppSharedState.write {
                                            val freshLocal = AppSharedState.children[child.id] ?: currentChildToPush
                                            mergeConflictState(serverChild, freshLocal, resp.currentVersion)
                                                .also { AppSharedState.putChild(it) }
                                        }
                                        currentChildToPush = mergedChild
                                    } else {
                                        report(false)
                                    }
                                } else {
                                    report(false)
                                }
                            }
                        } else {
                            report(false)
                            break
                        }
                    }

                    if (!success && attempts >= 2) {
                        report(false)
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e("SupabaseManager", "Ошибка отправки профиля ${child.id}: ${e.message}", e)
                    report(false)
                }
            }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e("SupabaseManager", "Ошибка push для профиля ${child.id}: ${e.message}", e)
                report(false)
            } finally {
                // Страховка: если ни один путь не отчитался (исключение до
                // внутреннего try, ensureSession и т.п.) — сообщаем false,
                // чтобы pendingPushes в репозитории не завис.
                report(false)
            }
        }
    }

    /**
     * Слияние при конфликте версий save_profile_state: серверная версия
     * побеждает по статусам квестов, но локальные изменения, которых нет
     * на сервере, сохраняются (pendingQuests/customQuests/bonusQuests —
     * объединение, balance/boughtMinutes — max). Версия = max+1, чтобы
     * следующий push гарантированно прошёл оптимистичную блокировку.
     */
    internal fun mergeConflictState(
        serverChild: ChildProfileState,
        freshLocal: ChildProfileState,
        serverVersion: Long
    ): ChildProfileState = serverChild.copy(
        balance = maxOf(serverChild.balance, freshLocal.balance),
        boughtMinutesToday = maxOf(serverChild.boughtMinutesToday, freshLocal.boughtMinutesToday),
        pendingQuests = (serverChild.pendingQuests + freshLocal.pendingQuests).distinctBy { it.title to it.description },
        bonusQuests = serverChild.bonusQuests.map { serverBq ->
            val localBq = freshLocal.bonusQuests.firstOrNull { it.id == serverBq.id }
            if (localBq != null && localBq.status != serverBq.status) localBq else serverBq
        } + freshLocal.bonusQuests.filter { serverChild.bonusQuests.none { b -> b.id == it.id } },
        customQuests = serverChild.customQuests.map { serverCq ->
            val localCq = freshLocal.customQuests.firstOrNull { it.id == serverCq.id }
            if (localCq != null && localCq.status != serverCq.status) localCq else serverCq
        } + freshLocal.customQuests.filter { serverChild.customQuests.none { c -> c.id == it.id } },
        historyItems = (serverChild.historyItems + freshLocal.historyItems).distinctBy { it.date to it.time },
        stateVersion = maxOf(serverVersion, freshLocal.stateVersion) + 1,
        stateUpdatedAt = System.currentTimeMillis()
    )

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
