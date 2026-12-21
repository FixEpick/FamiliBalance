package com.example.familibalance.viewmodel.actions

import android.app.Application
import androidx.core.content.edit
import androidx.lifecycle.viewModelScope
import com.example.familibalance.DiaryScanState
import com.example.familibalance.LoginResult
import com.example.familibalance.MainViewModel
import com.example.familibalance.data.PinHasher
import com.example.familibalance.data.SecurePrefs
import com.example.familibalance.data.auth.AuthRepository
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppStateStorage
import com.example.familibalance.data.supabase.FamilyProfileRow
import com.example.familibalance.data.model.ChildProfileDto
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.supabase.ProfileMerge
import com.example.familibalance.data.supabase.ProfileRebind
import com.example.familibalance.data.supabase.ProfileSync
import com.example.familibalance.data.supabase.SupabaseManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

// Rate-limit входа ребёнка хранится в SecurePrefs (EncryptedSharedPreferences),
// чтобы счётчики и блокировки переживали перезапуск приложения.
// Ключи: "attempts_<rateKey>" -> Int, "lock_<rateKey>" -> epoch ms блокировки.
private fun MainViewModel.rateLimitPrefs() =
    SecurePrefs.get(getApplication(), "login_rate_limit_prefs")

private const val LOGIN_MAX_ATTEMPTS = 5
private const val LOGIN_LOCK_BASE_MS = 60_000L

/**
 * Слияние облачного снапшота профиля (verify_child_login / одобренная строка)
 * с локальной копией.
 *
 * Локальный профиль НЕ dirty — берём облако; dirty (есть несинхронизированные
 * отчёты/начисления/история) — сливаем через [ProfileMerge.mergeConflictState],
 * чтобы перелогин по PIN не стирал локальные данные.
 *
 * ВАЖНО: возвращается профиль с ГОТОВОЙ версией — `cloud.stateVersion + 1`.
 * Версия якорится к СЕРВЕРНОЙ (см. комментарий в mergeConflictState):
 * локальный счётчик мог уйти вперёд, пока push'и падали. Применять результат
 * нужно через [FamilyRepository.updateChildProfileWithReadyVersion] — обычный
 * updateChildProfile инкрементит версию ещё раз, push получит
 * expected = server + 1 и ложный «конфликт версий».
 */
internal fun mergeCloudWithLocal(cloud: ChildProfileState): ChildProfileState {
    val local = AppSharedState.children[cloud.id]
    if (local == null || !SyncStatus.isChildDirty(cloud.id)) {
        return cloud.copy(
            stateVersion = cloud.stateVersion + 1,
            stateUpdatedAt = System.currentTimeMillis()
        )
    }
    return ProfileMerge.mergeConflictState(
        serverChild = cloud,
        freshLocal = local,
        serverVersion = cloud.stateVersion
    ).copy(
        // Служебные поля — из актуальной сессии/облака, а не из слияния.
        authUserId = cloud.authUserId.ifBlank { local.authUserId },
        parentUserId = cloud.parentUserId.ifBlank { local.parentUserId },
        status = cloud.status.ifBlank { local.status },
        pinCode = cloud.pinCode.ifBlank { local.pinCode },
        deviceId = cloud.deviceId.ifBlank { local.deviceId }
    )
}

/** Переключает активного ребёнка и эмитит новое состояние. pushRemote — полная синхронизация с Supabase. */
fun MainViewModel.selectChild(childId: String, pushRemote: Boolean = false) {
    familyRepository.selectChild(childId, pushRemote)
    // Сбрасываем стейт OCR-дневника: результат скана привязан к конкретному ребёнку
    _diaryScanState.value = DiaryScanState.Idle
    emitFamilyState()
}

/** Смена аватара ребёнка из детского раздела: copy() + updateChildProfile (push в Supabase). */
fun MainViewModel.updateAvatar(userId: String, avatar: String) {
    val profile = familyRepository.getChild(userId) ?: return
    updateChildProfile(profile.copy(avatar = avatar))
}

/** Смена ПИН-кода ребёнка из админки: copy() + updateChildProfile (push в Supabase). */
fun MainViewModel.updateChildPin(childId: String, newPin: String) {
    val child = familyRepository.getChild(childId) ?: return
    updateChildProfile(child.copy(pinCode = PinHasher.hash(newPin, PinHasher.generateSalt())))
}

/**
 * Создаёт новый профиль ребёнка из формы регистрации:
 * генерирует childId, сохраняет профиль (локально + push в Supabase),
 * пытается связать с родителем по email и выбирает профиль активным.
 */
fun MainViewModel.createChildProfile(
    nickname: String,
    pin: String,
    avatar: String,
    parentEmail: String,
    onResult: ((ChildProfileState, Boolean) -> Unit)? = null
) {
    viewModelScope.launch {
        // Если сессии нет (устройство ребёнка) — входим анонимно,
        // чтобы у ребёнка был собственный auth.uid для своей строки в family_profiles.
        // ensureSession() под мьютексом: параллельные вызовы больше не создают
        // ДВЕ анонимные сессии (инцидент 2026-12-21 07:44 UTC).
        runCatching { SupabaseManager.ensureSession() }
        val sessionUser = runCatching {
            SupabaseManager.client?.auth?.currentUserOrNull()
        }.getOrNull()

        val sessionEmail = sessionUser?.email
        val sessionUid = sessionUser?.id.orEmpty()
        val email = sessionEmail?.trim().orEmpty().ifBlank { parentEmail.trim() }
        // Родительская сессия (есть email) -> профиль сразу active.
        // Анонимная сессия ребёнка -> pending, ждёт подтверждения родителя.
        val isParentSession = !sessionEmail.isNullOrBlank()
        val status = if (isParentSession) "active" else "pending"
        if (email.isBlank()) {
            android.util.Log.w("MainViewModel", "createChildProfile: нет email родителя — запрос не сможет быть подтверждён")
        }

        val childId = "user_${System.currentTimeMillis()}"
        val profile = ChildProfileState(
            id = childId,
            name = nickname.ifBlank { "Игрок" },
            avatar = avatar.ifBlank { "🧒" },
            // Пустой PIN -> pinCode="" (PIN не установлен): matches() вернёт
            // false, вход возможен только после установки PIN родителем.
            pinCode = if (pin.isBlank()) "" else PinHasher.hash(pin, PinHasher.generateSalt()),
            parentUserId = if (isParentSession) sessionUid else "",
            // auth_user_id — uid анонимной сессии ребёнка (нужен для Realtime/RLS).
            // При родительской сессии оставляем пустым: ребёнок привяжет свой uid при первом входе.
            authUserId = if (isParentSession) "" else sessionUid,
            parentEmail = email,
            status = status
        )
        if (status == "pending") {
            AppSharedState.putChild(profile)
            AppStateStorage.saveLocalOnly(getApplication())
            selectChild(childId)
        } else {
            updateChildProfile(profile)
            selectChild(childId)
        }

        // Для pending-заявки (анонимная сессия ребёнка) регистрируем строку
        // в family_profiles через RPC register_child_profile: прямой upsert
        // может молча не пройти из-за RLS, и родитель не увидит заявку.
        // cloudOk=false -> UI покажет ошибку и кнопку «Повторить отправку».
        val cloudOk = if (status == "pending") {
            val fresh = AppSharedState.children[childId] ?: profile
            val registered = ProfileSync.registerPendingProfile(fresh)
            if (registered) {
                SyncStatus.markClean(childId)
                AppSharedState.write {
                    AppSharedState.children[childId]?.let { c ->
                        AppSharedState.putChild(c.copy(stateVersion = maxOf(1L, c.stateVersion)))
                    }
                }
                AppStateStorage.saveLocalOnly(getApplication())
                // Секрет устройства: позволит автоматически восстановить
                // привязку сессии (rebind_child_session), если её сбросят.
                // Best-effort: без него работает только вход по PIN.
                runCatching { ProfileRebind.bind(getApplication(), childId) }
            }
            registered
        } else {
            true
        }

        // Best-effort привязка к родителю по email (только для родительской сессии)
        if (isParentSession && email.isNotBlank()) {
            runCatching { AuthRepository().linkChildToParent(childId, email) }
        }
        // Новый ребёнок сразу считается вошедшим (status = active)
        if (status == "active") {
            getApplication<Application>()
                .let { SecurePrefs.get(it, "app_prefs") }
                .edit {
                    putBoolean("is_logged_in", true)
                    putString("logged_in_child_id", childId)
                    putBoolean("is_admin_logged_in", false)
                }
        }
        onResult?.invoke(profile, cloudOk)
    }
}

/**
 * Повторная отправка pending-заявки в облако (кнопка «Повторить отправку»
 * на экране ожидания). true — строка в family_profiles подтверждена.
 */
fun MainViewModel.retryPendingRegistration(
    child: ChildProfileState,
    onResult: (Boolean) -> Unit
) {
    viewModelScope.launch {
        val fresh = AppSharedState.children[child.id] ?: child
        val registered = ProfileSync.registerPendingProfile(fresh)
        if (registered) {
            SyncStatus.markClean(child.id)
            AppSharedState.write {
                AppSharedState.children[child.id]?.let { c ->
                    AppSharedState.putChild(c.copy(stateVersion = maxOf(1L, c.stateVersion)))
                }
            }
            AppStateStorage.saveLocalOnly(getApplication())
        }
        onResult(registered)
    }
}

/**
 * Применяет одобренную строку family_profiles как активный профиль ребёнка:
 * локальный стейт + clean-метка + сохранение на диск. Без переключения
 * ролей (prefs) — используется и родителем (одобрение заявки в админке),
 * и входом ребёнка ([forceActivateChildProfile]).
 *
 * parentUserIdHint — uid родителя, если в строке parent_user_id ещё пустой
 * (pending-инвайт по email только что одобрен).
 */
fun MainViewModel.applyActivatedChildProfile(
    childId: String,
    row: FamilyProfileRow,
    parentUserIdHint: String? = null
) {
    AppSharedState.write {
        val fresh = AppSharedState.children[childId] ?: ChildProfileState(id = childId, name = "Игрок", avatar = "🧒")
        val parentId = row.parentUserId?.takeIf { it.isNotBlank() }
            ?: parentUserIdHint?.takeIf { it.isNotBlank() }
            ?: fresh.parentUserId
        val authId = row.authUserId?.takeIf { it.isNotBlank() } ?: fresh.authUserId
        val parsed = runCatching {
            val dto = AppStateStorage.jsonFormat.decodeFromString<ChildProfileDto>(row.state_json)
            ChildProfileState.fromDto(dto).copy(
                status = "active",
                parentUserId = parentId,
                authUserId = authId,
                stateVersion = maxOf(row.stateVersion, dto.stateVersion)
            )
        }.getOrElse {
            fresh.copy(
                status = "active",
                parentUserId = parentId,
                authUserId = authId,
                stateVersion = maxOf(row.stateVersion, fresh.stateVersion)
            )
        }
        AppSharedState.putChild(parsed)
    }
    SyncStatus.markClean(childId)
    AppStateStorage.saveLocalOnly(getApplication())
}

/**
 * Вход ребёнка после одобрения заявки: применяет профиль и переключает
 * устройство в детскую роль (prefs).
 */
fun MainViewModel.forceActivateChildProfile(childId: String, row: FamilyProfileRow) {
    applyActivatedChildProfile(childId, row)
    getApplication<Application>()
        .let { SecurePrefs.get(it, "app_prefs") }
        .edit {
            putBoolean("is_logged_in", true)
            putString("logged_in_child_id", childId)
            putBoolean("is_admin_logged_in", false)
        }
}

/**
 * Вход ребёнка по email родителя + имени + PIN.
 * При успехе: профиль импортируется в локальный стейт, сохраняется
 * UUID устройства (для будущих пушей) и выбирается активным.
 */
fun MainViewModel.loginChild(
    parentEmail: String,
    childName: String,
    pin: String,
    onResult: (LoginResult) -> Unit
) {
    // Локальный rate-limit: после LOGIN_MAX_ATTEMPTS неудач — блокировка.
    // Данные персистентны (SecurePrefs) — brute-force не сбрасывается
    // перезапуском приложения.
    val rateKey = "${parentEmail.trim().lowercase()}|${childName.trim().lowercase()}"
    val attemptsKey = "attempts_$rateKey"
    val lockKey = "lock_$rateKey"
    val ratePrefs = rateLimitPrefs()
    val now = System.currentTimeMillis()
    val lockedUntil = ratePrefs.getLong(lockKey, 0L)
    if (now < lockedUntil) {
        onResult(LoginResult.RateLimited)
        return
    }
    // Блокировка истекла — подчищаем устаревший ключ.
    if (lockedUntil > 0L) {
        ratePrefs.edit { remove(lockKey) }
    }

    fun registerFailure() {
        val attempts = ratePrefs.getInt(attemptsKey, 0) + 1
        ratePrefs.edit {
            if (attempts >= LOGIN_MAX_ATTEMPTS) {
                // Блокировка растёт с каждой новой серией неудач: 60с, 120с, ...
                val lockMs = LOGIN_LOCK_BASE_MS * attempts.coerceAtMost(10)
                putLong(lockKey, System.currentTimeMillis() + lockMs)
                remove(attemptsKey)
            } else {
                putInt(attemptsKey, attempts)
            }
        }
    }

    viewModelScope.launch {
        val repo = runCatching { AuthRepository() }.getOrNull()
        if (repo == null) {
            onResult(LoginResult.NetworkError)
            return@launch
        }
        val profile = try {
            repo.findChildProfile(parentEmail, childName, pin)
        } catch (e: Exception) {
            android.util.Log.e("MainViewModel", "loginChild: ошибка сети/RPC", e)
            onResult(LoginResult.NetworkError)
            return@launch
        }
        if (profile == null) {
            registerFailure()
            onResult(LoginResult.InvalidCredentials)
            return@launch
        }
        // Успешный вход — сбрасываем счётчик и блокировку.
        ratePrefs.edit {
            remove(attemptsKey)
            remove(lockKey)
        }

        // Устройство ребёнка должно иметь собственную анонимную сессию Supabase:
        // её auth.uid сохраняем в authUserId, чтобы Realtime/RLS могли
        // отличать «свою» строку family_profiles от чужих.
        // ensureSession() под мьютексом: параллельные вызовы больше не создают
        // ДВЕ анонимные сессии (инцидент 2026-12-21 07:44 UTC).
        runCatching { SupabaseManager.ensureSession() }
        val supabase = SupabaseManager.client
        // uid, с которым findChildProfile уже выполнил claim_child_profile
        val uidAfterClaim = runCatching { supabase?.auth?.currentUserOrNull()?.id }.getOrNull().orEmpty()
        var authUid = uidAfterClaim
        val sessionEmail = runCatching { supabase?.auth?.currentUserOrNull()?.email }.getOrNull()
        if (supabase != null && (authUid.isEmpty() || !sessionEmail.isNullOrBlank())) {
            // На устройстве висела родительская (email) сессия — заводим
            // анонимную и перепривязываем строку к ней (claim ниже).
            runCatching { supabase.auth.signInAnonymously() }
            authUid = runCatching { supabase.auth.currentUserOrNull()?.id }.getOrNull().orEmpty()
        }

        // Клейм устройства: RPC проверяет PIN и проставляет auth_user_id
        // анонимной сессии в family_profiles. Нужен только если сессия
        // сменилась ПОСЛЕ findChildProfile (обычно claim уже выполнен там).
        if (supabase != null && authUid.isNotBlank() && authUid != uidAfterClaim) {
            runCatching {
                supabase.postgrest.rpc(
                    "claim_child_profile",
                    buildJsonObject {
                        put("p_child_id", JsonPrimitive(profile.id))
                        put("p_parent_email", JsonPrimitive(parentEmail.trim()))
                        put("p_pin", JsonPrimitive(pin))
                    }
                )
            }.onFailure {
                android.util.Log.w("MainViewModel", "claim_child_profile failed: ${it.message}")
            }
        }

        // Миграция legacy PIN: если pinCode в старом формате (без ':'),
        // перехэшируем введённый PIN с солью — при следующем входе
        // уже используется безопасный формат.
        val migratedPinCode = if (!profile.pinCode.contains(':')) {
            PinHasher.hash(pin, PinHasher.generateSalt())
        } else {
            profile.pinCode
        }
        // ANDROID_ID не используем: Google Play считает его device identifier
        // и может отклонить приложение. Вместо него — случайный UUID,
        // один раз сгенерированный и сохранённый в SecurePrefs.
        val appPrefs = SecurePrefs.get(getApplication<Application>(), "app_prefs")
        val deviceId = appPrefs.getString("device_uuid", null) ?: run {
            java.util.UUID.randomUUID().toString().also {
                appPrefs.edit { putString("device_uuid", it) }
            }
        }
        val updated = profile.copy(
            deviceId = deviceId,
            authUserId = authUid.ifBlank { profile.authUserId },
            pinCode = migratedPinCode
        )
        // Секрет устройства: после успешного клейма сессия владеет строкой —
        // привязываем секрет, чтобы будущий сброс сессии лечился сам
        // (rebind_child_session), без повторного ввода PIN. Best-effort.
        if (supabase != null && authUid.isNotBlank()) {
            runCatching { ProfileRebind.bind(getApplication(), profile.id) }
                .onFailure { android.util.Log.w("MainViewModel", "bind_child_device failed: ${it.message}") }
        }
        // ВАЖНО: облачный снапшот из verify_child_login НЕ должен затирать
        // локальные несинхронизированные правки (pending-квесты, отчёты,
        // начисления). Для dirty-профиля — слияние, иначе берём облако.
        // Версия в toApply уже окончательная (cloud.stateVersion + 1), поэтому
        // применяем через updateChildProfileWithReadyVersion БЕЗ повторного
        // инкремента: иначе push ушёл бы с expected = server + 1 → конфликт.
        val toApply = mergeCloudWithLocal(updated)
        familyRepository.updateChildProfileWithReadyVersion(toApply)
        selectChild(toApply.id)
        // Флаги автовхода: при следующем запуске откроем ChildSection без Welcome
        getApplication<Application>()
            .let { SecurePrefs.get(it, "app_prefs") }
            .edit {
                putBoolean("is_logged_in", true)
                putString("logged_in_child_id", updated.id)
                putBoolean("is_admin_logged_in", false)
            }
        onResult(LoginResult.Success)
    }
}
