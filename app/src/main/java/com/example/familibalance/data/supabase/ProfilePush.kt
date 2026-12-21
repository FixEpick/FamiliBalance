package com.example.familibalance.data.supabase

import android.content.Context
import android.util.Log
import androidx.core.net.toUri
import com.example.familibalance.data.model.ChildProfileDto
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.storage.AppStateStorage
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Push-часть синхронизации профиля: загрузка фото в Storage, вызов
 * RPC save_profile_state, fallback-upsert и разрешение конфликта версий.
 *
 * Вынесено из [ProfileSync] (файл разросся за 600 строк): pull, регистрация
 * pending-заявок и фильтрация видимости остались там.
 */
internal object ProfilePush {

    /** Очередь отправки: все push-запросы сериализованы. */
    private val pushMutex = Mutex()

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
                val sessionUid = runCatching { supabase.auth.currentUserOrNull()?.id }.getOrNull()
                Log.d("SupabaseManager", "push ${child.id}: session=$sessionUid, вход в pushMutex")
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
                            // Уже в облаке: legacy http-ссылка или ПУТЬ в бакете
                            // (с переходом на приватный бакет схема у пути пустая —
                            // старая проверка по scheme «перезаливала» его как файл).
                            if (PhotoStorage.isRemote(current)) return current
                            val uri = runCatching { current.toUri() }.getOrNull() ?: return current
                            val storagePath = withTimeoutOrNull(30_000) {
                                PhotoStorage.uploadPhotoToStorage(context, child.id, uri)
                            }
                            if (storagePath == null) {
                                uploadFailed = true
                                return current
                            }
                            com.example.familibalance.util.PhotoStorage
                                .deleteLocalFileIfPresent(context, current)
                            hasUploadedNewPhoto = true
                            return storagePath
                        }

                        val newCloset = uploadIfLocal(closetUrl)
                        val newRoom = uploadIfLocal(roomUrl)
                        val newDiary = uploadIfLocal(diaryUrl)
                        val newBonus = bonusPhotos.map { (id, url) -> id to uploadIfLocal(url) }
                        val newCustom = customPhotos.map { (id, url) -> id to uploadIfLocal(url) }

                        val newPending = pendingPhotos.map { (index, uri) ->
                            if (uri != null) {
                                if (!PhotoStorage.isRemote(uri.toString())) {
                                    val storagePath = withTimeoutOrNull(30_000) {
                                        PhotoStorage.uploadPhotoToStorage(context, child.id, uri)
                                    }
                                    if (storagePath != null) {
                                        com.example.familibalance.util.PhotoStorage
                                            .deleteLocalFileIfPresent(context, uri.toString())
                                        hasUploadedNewPhoto = true
                                        index to storagePath.toUri()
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

                        // Привязка сессии: если локальный authUserId не совпадает с
                        // текущей сессией (сессия сброшена/пересоздана), сервер отклонит
                        // запись (reason='auth_mismatch'). Пробуем восстановить привязку
                        // по секрету устройства — один раз, без PIN и без циклов.
                        if (ProfileRebind.needsRebindForSession(
                                sessionUid = currentUser.id,
                                sessionEmail = currentUser.email,
                                localAuthUserId = child.authUserId
                            )
                        ) {
                            // Пустой локальный authUserId — привязка могла просто не
                            // сохраниться локально: bind проверяет владение строкой на
                            // сервере и сразу сохраняет секрет. Иначе — repair по секрету.
                            val repaired = if (child.authUserId.isBlank()) {
                                ProfileRebind.bind(context, child.id) ||
                                    ProfileRebind.repair(context, child.id)
                            } else {
                                ProfileRebind.repair(context, child.id)
                            }
                            if (repaired) {
                                AppSharedState.write {
                                    AppSharedState.children[child.id]?.let { c ->
                                        AppSharedState.putChild(c.copy(authUserId = currentUser.id))
                                    }
                                }
                                AppStateStorage.saveLocalOnly(context)
                                Log.d(
                                    "SupabaseManager",
                                    "Профиль ${child.id}: auth_user_id перепривязан к текущей сессии ...${currentUser.id.takeLast(8)}"
                                )
                            } else {
                                SyncStatus.markDirty(child.id)
                                Log.e(
                                    "SupabaseManager",
                                    "Профиль ${child.id}: auth_mismatch — device_secret не сработал/отсутствует. Нужен вход по PIN."
                                )
                                report(false)
                                return@withLock
                            }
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
                        var secretBound = false
                        var attempts = 0

                        while (attempts < 2 && !success) {
                            attempts++
                            // VER: ожидаемая версия строки = payload - 1 (см. pushVersionsFor).
                            val versions = ProfileSync.pushVersionsFor(currentChildToPush.stateVersion)
                            val jsonString = ProfileSync.buildPushStateJson(currentChildToPush)

                            val respResult = runCatching {
                                val result = supabase.postgrest.rpc(
                                    "save_profile_state",
                                    buildJsonObject {
                                        put("p_user_id", JsonPrimitive(child.id))
                                        put("p_new_state", JsonPrimitive(jsonString))
                                        put("p_expected_version", JsonPrimitive(versions.expected))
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
                                        actualState = obj["actual_state"]?.jsonPrimitive?.contentOrNull,
                                        reason = obj["reason"]?.jsonPrimitive?.contentOrNull
                                    )
                                } else null
                            }
                            respResult.exceptionOrNull()?.let { e ->
                                if (e is CancellationException) throw e
                                Log.e("SupabaseManager", "Профиль ${child.id}: save_profile_state упал: ${e.message}", e)
                            }
                            val resp = respResult.getOrNull()
                            Log.d(
                                "SupabaseManager",
                                "push ${child.id}: resp success=${resp?.success} reason=${resp?.reason} " +
                                    "current_version=${resp?.currentVersion} null=${resp == null} expected=${versions.expected}"
                            )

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
                                // Best-effort: секрет устройства для самовосстановления
                                // привязки (rebind_child_session). Привязываем только
                                // анонимной сессией — родительская чужой профиль не биндит.
                                if (!secretBound && currentUser.email.isNullOrBlank()) {
                                    secretBound = true
                                    ProfileRebind.bind(context, child.id)
                                }
                            } else if (resp != null && !resp.success) {
                                // Отказ по правам (auth.uid != user_id/parent_user_id/auth_user_id)
                                // и «нужна регистрация» — НЕ конфликт версий: merge и
                                // fallback-upsert здесь бессмысленны (упрётся в update_own).
                                if (resp.reason == ProfileSync.REASON_AUTH_MISMATCH ||
                                    resp.reason == ProfileSync.REASON_SIGNUP_REQUIRED
                                ) {
                                    Log.e(
                                        "SupabaseManager",
                                        "Профиль ${child.id}: save_profile_state отклонён (${resp.reason}) — запись не выполнена"
                                    )
                                    report(false)
                                    break
                                }
                                if (resp.currentVersion == 0L || resp.actualState.isNullOrBlank()) {
                                    Log.d("SupabaseManager", "Профиль ${child.id}: save_profile_state вернул success=false (version=0 или пустой state), выполняем прямой fallback upsert")
                                    // Версия уже инкрементирована локально — пишем её как есть,
                                    // иначе триггер увидит расхождение с state_json.
                                    val nextVersion = versions.payload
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
                                    // Реальный конфликт версий (resp.currentVersion > 0):
                                    // серверная версия новее локальной. Сливаем её с локальной
                                    // правкой и отправляем merged-состояние повторной попыткой.
                                    // applyRemoteChildJsonAsync здесь не используется: он сам
                                    // делает merge для dirty-профиля, и слияние прошло бы дважды.
                                    Log.d("SupabaseManager", "Профиль ${child.id}: конфликт версий, server version=${resp.currentVersion}")
                                    if (attempts == 1) {
                                        val serverDto = ProfileSync.stateJsonFormat
                                            .decodeFromString<ChildProfileDto>(resp.actualState)
                                        val serverChild = ChildProfileState.fromDto(serverDto).copy(
                                            parentUserId = parentId.ifBlank { serverDto.parentUserId },
                                            authUserId = authId.ifBlank { serverDto.authUserId },
                                            status = updatedChild.status.ifBlank { serverDto.status }
                                        )
                                        val mergedChild = AppSharedState.write {
                                            val freshLocal = AppSharedState.children[child.id] ?: currentChildToPush
                                            ProfileSync.mergeConflictState(serverChild, freshLocal, resp.currentVersion)
                                                .also { AppSharedState.putChild(it) }
                                        }
                                        AppStateStorage.saveLocalOnly(context)
                                        currentChildToPush = mergedChild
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
}
