package com.example.familibalance.data.storage

import android.content.Context
import android.util.Log
import com.example.familibalance.data.model.ChildProfileDto
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.supabase.ProfileMerge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Применение удалённого состояния к локальному стору: Realtime-события,
 * первичный/инкрементальный pull и удаление профиля.
 *
 * Вынесено из [AppStateStorage], чтобы файл оставался в пределах 400 строк.
 * Публичные точки входа — делегаты в [AppStateStorage] (их используют
 * ProfileSync, RealtimeSync и тесты).
 */
internal object RemoteStateApplier {

    /** Last-writer-wins: удалённая версия новее локальной? */
    private fun isRemoteStateNewer(dto: ChildProfileDto, local: ChildProfileState): Boolean =
        if (dto.stateVersion > 0 || local.stateVersion > 0) {
            dto.stateVersion > local.stateVersion
        } else {
            dto.stateUpdatedAt > local.stateUpdatedAt
        }

    /**
     * Профиль из удалённого DTO + метаданные строки family_profiles.
     *
     * pinCode: сервер вырезает хеш PIN в таблицу child_pins (save_profile_state,
     * register_child_profile), поэтому в state_json он всегда пустой. Пустое
     * значение из облака не должно затирать локальный хеш.
     */
    private fun remoteProfile(
        dto: ChildProfileDto,
        effectiveRemoteVersion: Long,
        parentUserId: String?,
        authUserId: String?,
        status: String?,
        local: ChildProfileState?
    ): ChildProfileState = ChildProfileState.fromDto(dto).copy(
        stateVersion = effectiveRemoteVersion,
        parentUserId = parentUserId?.takeIf { it.isNotBlank() } ?: dto.parentUserId,
        authUserId = authUserId?.takeIf { it.isNotBlank() } ?: dto.authUserId,
        status = status?.takeIf { it.isNotBlank() } ?: dto.status,
        pinCode = dto.pinCode.ifBlank { local?.pinCode.orEmpty() }
    )

    /**
     * Применяет удалённый state_json (Realtime / pull).
     *
     * Возвращает true, если локальное состояние было изменено.
     *
     * Dirty-профиль: локальные правки ещё не ушли в облако, поэтому вместо
     * полной перезаписи состояние СЛИВАЕТСЯ (ProfileMerge) и dirty остаётся —
     * merged-версия (serverVersion + 1) уйдёт следующим push.
     */
    suspend fun applyRemoteChildJsonAsync(
        context: Context,
        userId: String,
        jsonStr: String,
        parentUserId: String? = null,
        status: String? = null,
        authUserId: String? = null,
        remoteUpdatedAt: String? = null,
        remoteStateVersion: Long = 0
    ): Boolean {
        try {
            // Декод JSON + запись в children + saveLocalOnly
            // (JSON-сериализация + EncryptedSharedPreferences) — целиком на IO:
            // saveLocalOnly внутри withContext(Main) фризил UI на Realtime-обновлениях.
            return withContext(Dispatchers.IO) {
                val dto = AppStateStorage.jsonFormat.decodeFromString<ChildProfileDto>(jsonStr)
                val effectiveRemoteVersion = maxOf(dto.stateVersion, remoteStateVersion)

                val local = AppSharedState.children[userId]
                val localVersion = local?.stateVersion ?: 0L

                // Если серверная версия строго больше локальной, это гарантированно новое обновление с сервера —
                // не пропускаем по старой метке времени (lastCloudVer).
                if (effectiveRemoteVersion <= localVersion) {
                    val lastCloudVer = SyncStatus.cloudVersion(userId)
                    if (remoteUpdatedAt != null && lastCloudVer.isNotEmpty() &&
                        !SyncStatus.isTsNewer(remoteUpdatedAt, lastCloudVer)
                    ) return@withContext false
                }

                // Итог применения: применено ли состояние и остался ли профиль dirty
                // (dirty = локальные правки не ушли в облако, их нельзя терять).
                var mergedKeepDirty = false
                val applied = AppSharedState.write {
                    val wasDirty = SyncStatus.isChildDirty(userId)
                    val freshLocal = AppSharedState.children[userId]

                    if (wasDirty && freshLocal != null) {
                        // Dirty-профиль: применяем удалённое только если оно новее.
                        if (effectiveRemoteVersion < freshLocal.stateVersion) return@write false
                        if (effectiveRemoteVersion == freshLocal.stateVersion && !isRemoteStateNewer(dto, freshLocal)) {
                            Log.w(
                                "AppStateStorage",
                                "remote update SKIPPED (dirty+LWW): user=$userId " +
                                    "local.ts=${freshLocal.stateUpdatedAt} remote.ts=${dto.stateUpdatedAt}"
                            )
                            return@write false
                        }
                        // Локальные правки ещё не в облаке — не выбрасываем их:
                        // сливаем серверную версию с локальной и оставляем dirty,
                        // чтобы merged-состояние уехало следующим push.
                        val remote = remoteProfile(
                            dto, effectiveRemoteVersion, parentUserId, authUserId, status, freshLocal
                        )
                        val merged = ProfileMerge
                            .mergeConflictState(remote, freshLocal, effectiveRemoteVersion)
                            .copy(pinCode = freshLocal.pinCode.ifBlank { remote.pinCode })
                        mergedKeepDirty = true
                        AppSharedState.putChild(merged)
                        true
                    } else {
                        remoteProfile(dto, effectiveRemoteVersion, parentUserId, authUserId, status, freshLocal)
                            .also { AppSharedState.putChild(it) }
                        true
                    }
                }
                if (!applied) return@withContext false
                AppStateStorage.saveLocalOnly(context)
                Log.d(
                    "AppStateStorage",
                    "remote update APPLIED: user=$userId ver=$effectiveRemoteVersion ts=${dto.stateUpdatedAt} mergedDirty=$mergedKeepDirty"
                )
                SyncStatus.setCloudVersion(userId, remoteUpdatedAt)
                // Снимаем dirty только если состояние НЕ сливалось с локальным:
                // иначе merged-версия (serverVersion + 1) ещё должна уйти в облако.
                if (!mergedKeepDirty) SyncStatus.markClean(userId)
                AppSharedState.remoteStateChanged.tryEmit(Unit)
                true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AppStateStorage", "applyRemoteChildJsonAsync failed", e)
            return false
        }
    }

    /**
     * Применяет удаление профиля, пришедшее из облака (Realtime DELETE).
     *
     * Без этого удалённый на другом устройстве профиль оставался локально
     * навсегда и при следующем push «воскрешался» upsert'ом.
     * Удаление с сервера — окончательное: локальная копия и dirty-метка
     * убираются безусловно.
     */
    suspend fun applyRemoteChildDeleteAsync(context: Context, userId: String) {
        try {
            withContext(Dispatchers.IO) {
                val removed = AppSharedState.write {
                    if (AppSharedState.children[userId] == null) return@write false
                    AppSharedState.removeChild(userId)
                    if (AppSharedState.selectedChildId == userId) {
                        AppSharedState.selectedChildId =
                            AppSharedState.children.keys.firstOrNull() ?: "user_1"
                    }
                    true
                }
                SyncStatus.markClean(userId)
                SyncStatus.forgetCloudVersion(userId)
                if (!removed) return@withContext
                AppStateStorage.saveLocalOnly(context)
                Log.d("AppStateStorage", "remote delete APPLIED: user=$userId")
                AppSharedState.remoteStateChanged.tryEmit(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AppStateStorage", "applyRemoteChildDeleteAsync failed", e)
        }
    }
}
