package com.example.familibalance.data.supabase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.familibalance.BuildConfig
import com.example.familibalance.SupabaseConfig
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.storage.AppStateStorage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SettingsSessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

object SupabaseManager {
    internal val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        Log.e("SupabaseManager", "Uncaught exception in Supabase scope: ${throwable.message}", throwable)
        isSubscribed = false
    }

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    internal var isSubscribed = false
    /** Job Realtime-подписки: null/неактивен — канал закрыт (экономия батареи в фоне). */
    private var realtimeJob: Job? = null
    /** Активный Realtime-канал — нужен для removeChannel при остановке. */
    internal var realtimeChannel: RealtimeChannel? = null

    /**
     * SessionManager, который передаётся в Auth. Держим ссылку, чтобы читать
     * сохранённую сессию ДО старта SDK (см. [ensureSession]): от этого зависят
     * ожидание статуса и запрет на создание анонимной сессии.
     */
    private val authSessionManager: SettingsSessionManager by lazy { SettingsSessionManager() }

    val client: SupabaseClient? by lazy {
        if (!SupabaseConfig.isConfigured()) {
            Log.w("SupabaseManager", "Supabase ключи ещё не настроены!")
            null
        } else {
            try {
                createSupabaseClient(
                    supabaseUrl = SupabaseConfig.SUPABASE_URL,
                    supabaseKey = SupabaseConfig.SUPABASE_ANON_KEY
                ) {
                    // OkHttp-таймауты: дефолтные 10 с на connect/read не проходят на
                    // медленных сетях (2026-12-21: Realtime дважды упал в SocketTimeout
                    // после 10 с connect). Ktor-овый requestTimeout для HTTP-запросов
                    // Supabase (10 с) не трогаем — его ждёт SessionBootstrapPolicy.
                    httpEngine = OkHttp.create {
                        config {
                            connectTimeout(15, TimeUnit.SECONDS)
                            readTimeout(30, TimeUnit.SECONDS)
                            writeTimeout(30, TimeUnit.SECONDS)
                            // Keep-alive для WebSocket: OkHttp-пинг не даёт read-таймауту
                            // закрыть соединение между heartbeat-сообщениями SDK (15 с).
                            pingInterval(20, TimeUnit.SECONDS)
                        }
                    }
                    install(Postgrest)
                    install(Auth) {
                        // SharedPreferences для сохранения сессии (автовход)
                        sessionManager = authSessionManager
                        // Deeplink для auth-писем (сброс пароля и т.п.):
                        // Supabase шлёт ссылку familibalance://auth#access_token=...
                        scheme = "familibalance"
                        host = "auth"
                    }
                    install(Realtime) {
                        // Пауза перед повторной попыткой websocket-коннекта (было 7 с).
                        // Число попыток SDK не ограничивает: RealtimeImpl.reconnect() после
                        // ошибки connect() уходит в бесконечный цикл с этой паузой.
                        // ВАЖНО: maxAttempts сюда не подходит — в realtime-kt 3.9.0 он про
                        // rejoin каналов (RErrorEvent), а не про коннект сокета.
                        reconnectDelay = 3.seconds
                    }
                    install(Storage)
                    install(Functions)
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "Ошибка инициализации клиента", e)
                null
            }
        }
    }

    /**
     * Хук «общий pull из облака завершён». Регистрируется репозиторием:
     * после pull пробуем дослать dirty-профили (иначе после смены сессии
     * или ручной синхронизации несинхронизированные изменения ждали бы
     * следующего повода). Точечный pull (onlyChildId != null) хук не зовёт —
     * он идёт сразу после push и дал бы каскад push→pull→push.
     */
    @Volatile
    var onCloudRefresh: (() -> Unit)? = null

    /**
     * Мьютекс ensureSession: без него параллельные вызовы (MainViewModel.init,
     * ProfilePush, loadProfilesFromCloud, registerPendingProfile, claimChildProfile,
     * PushTokenRegistrar) создавали ДВЕ анонимные сессии за одну миллисекунду —
     * сохранённой оставалась последняя, а привязанный к строке auth_user_id
     * оставался от прежней (инцидент 2026-12-21 07:44 UTC).
     */
    private val sessionMutex = Mutex()

    /**
     * Гарантирует наличие сессии перед синхронизацией.
     *
     * Сессия восстанавливается из хранилища; статус `Initializing` ждём тем
     * дольше, чем дольше его может держать SDK (см. [SessionBootstrapPolicy]).
     * Анонимный вход выполняется ТОЛЬКО когда в хранилище нет сохранённой
     * сессии (устройство ребёнка, гость): `signInAnonymously()` выдаёт новый
     * `auth.uid()` и перезаписывает валидную родительскую сессию.
     */
    suspend fun ensureSession() {
        // Быстрый путь без mutex и без лога: сессия уже в памяти и токен живой
        // (не истекает в ближайшие 2 минуты) — это 6 из 7 вызовов на старте.
        val fastClient = client ?: return
        val fastSession = runCatching { fastClient.auth.currentSessionOrNull() }.getOrNull()
        if (SessionBootstrapPolicy.canSkipEnsureSession(
                hasUser = fastSession?.user != null,
                expiresAtMs = fastSession?.expiresAt?.toEpochMilliseconds(),
                nowMs = Clock.System.now().toEpochMilliseconds()
            )
        ) {
            return
        }
        sessionMutex.withLock {
            val supabase = client ?: return@withLock

            // Читаем хранилище ДО ожидания статуса: от этого зависит и таймаут
            // ожидания, и право создать анонимную сессию.
            val stored = runCatching { authSessionManager.loadSessionOrNull() }.getOrNull()
            val hasStoredSession = stored?.let {
                SessionBootstrapPolicy.hasUsableStoredSession(it.accessToken, it.refreshToken)
            } == true

            val waitMs = SessionBootstrapPolicy.statusWaitTimeoutMs(hasStoredSession)
            if (waitMs > 0) {
                withTimeoutOrNull(waitMs.milliseconds) {
                    supabase.auth.sessionStatus.first { it !is SessionStatus.Initializing }
                }
            }

            // double-check ПОД мьютексом: пока ждали восстановления сессии,
            // её мог создать соседний вызов — повторный signInAnonymously
            // недопустим (сменил бы uid уже идущему push).
            val hasUser = runCatching { supabase.auth.currentUserOrNull() }.getOrNull() != null
            val canCreateAnonymous =
                SessionBootstrapPolicy.canCreateAnonymousSession(hasUser, hasStoredSession)
            // Кто позвал (компактно). Для вызовов из launch-корутин кадра
            // приложения в стеке нет — будет "?": стек обрывается на
            // ensureSession$1.invokeSuspend → BaseContinuationImpl.resumeWith
            // (проверено 2026-12-21 полным stackTrace.take(8)).
            val caller = Throwable().stackTrace
                .firstOrNull {
                    it.className.startsWith("com.example.familibalance") &&
                        !it.className.contains("SupabaseManager")
                }
                ?.let { "${it.className.substringAfterLast('.')}.${it.methodName}" }
                ?: "?"
            Log.d(
                "SupabaseManager",
                "ensureSession(${BuildConfig.SUPABASE_URL}): stored=$hasStoredSession, " +
                    "waitMs=$waitMs, hasUser=$hasUser, caller=$caller"
            )
            if (!hasUser) {
                if (!canCreateAnonymous) {
                    // Сессия в хранилище есть, но SDK её ещё не восстановил (идёт
                    // refresh или нет сети). Анонимную НЕ создаём — иначе потеряем
                    // родительский uid и сломаем привязку строк family_profiles.
                    Log.w(
                        "SupabaseManager",
                        "ensureSession: сохранённая сессия не восстановлена — анонимную не создаём"
                    )
                    return@withLock
                }
                runCatching { supabase.auth.signInAnonymously() }
                    .onFailure { Log.w("SupabaseManager", "signInAnonymously failed: ${it.message}") }
                    .onSuccess {
                        val tail = runCatching { supabase.auth.currentUserOrNull()?.id }
                            .getOrNull()?.takeLast(8)
                        Log.d("SupabaseManager", "signInAnonymously: создана анонимная сессия ...$tail")
                    }
                return@withLock
            }
            // После долгого простоя access token протухает: первый запрос уходит
            // с expired token, и SDK тратит round-trip на авто-refresh. Обновляем
            // заранее, если токен истёк или истекает в ближайшие 2 минуты.
            val expiresAt = runCatching { supabase.auth.currentSessionOrNull()?.expiresAt }
                .getOrNull()
            if (SessionBootstrapPolicy.needsRefreshAhead(
                    expiresAtMs = expiresAt?.toEpochMilliseconds(),
                    nowMs = Clock.System.now().toEpochMilliseconds()
                )
            ) {
                runCatching { supabase.auth.refreshCurrentSession() }
                    .onFailure { Log.w("SupabaseManager", "refreshCurrentSession failed: ${it.message}") }
            }
        }
    }

    /**
     * Перехватывает auth deep link (сброс пароля, подтверждение email)
     * и импортирует сессию из fragment/code ссылки.
     */
    fun handleAuthDeepLink(intent: Intent): Boolean {
        val supabase = client ?: return false
        val data = intent.data

        // Защита от подмены сессии (session fixation): ссылка вида
        // familibalance://auth#access_token=<чужие токены> молча переключала
        // аккаунт на чужой, и локальные данные семьи уезжали злоумышленнику.
        // Сброс пароля нужен тем, кто НЕ может войти, поэтому при активной
        // сессии ссылку игнорируем.
        val activeUser = runCatching { supabase.auth.currentUserOrNull() }.getOrNull()
        if (activeUser != null) {
            Log.w("SupabaseManager", "Auth deeplink ignored: session already active")
            return false
        }

        Log.d("SupabaseManager", "Auth deeplink received: host=${data?.host}, hasFragment=${!data?.fragment.isNullOrBlank()}")
        // Логируем только ИМЕНА параметров фрагмента — значения содержат токены.
        data?.fragment?.split("&")?.forEach { part ->
            val key = part.substringBefore("=")
            if (key.isNotBlank()) Log.d("SupabaseManager", "deeplink fragment param: $key")
        }
        // Supabase может вернуть error-фрагмент (протухшая/использованная ссылка) —
        // в нём нет access_token, handleDeeplinks упадёт. Логируем и выходим.
        val fragment = data?.fragment.orEmpty()
        if (fragment.contains("error=") || fragment.contains("error_code=")) {
            Log.e("SupabaseManager", "Auth deeplink contains error params — link expired or invalid")
            return false
        }
        runCatching {
            supabase.handleDeeplinks(
                intent,
                onSessionSuccess = { session ->
                    Log.d("SupabaseManager", "Auth session imported from deeplink: user=${session.user?.id}")
                }
            )
        }.onFailure { Log.e("SupabaseManager", "handleDeeplinks failed", it) }
        return true
    }

    /**
     * Запускает загрузку данных из облака и подписку на обновления в реальном времени
     */
    fun startRealtimeSync(context: Context) {
        val supabase = client ?: return
        // Дубликаты запрещены: если подписка уже активна — выходим.
        if (realtimeJob?.isActive == true) return
        isSubscribed = true

        // Подписка на изменения в реальном времени (Realtime) с авто-переподпиской.
        // Начальный pull профилей здесь НЕ делаем: его выполняют MainViewModel.init
        // (инкрементальный, до checkResets) и AppSessionEffects при смене uid
        // (полный) — иначе на старте уходило 3-4 pull подряд.
        realtimeJob = scope.launch(exceptionHandler) {
            RealtimeSync.runSubscriptionLoop(supabase, context)
        }
    }

    /**
     * Останавливает Realtime-подписку: отменяет job и закрывает канал.
     * Вызывается при выходе из аккаунта (AppNavGraph) — перед очисткой
     * локального состояния, иначе фоновая подписка «воскресит» профили.
     * В фоне (ON_STOP) подписка живёт намеренно — см. AppSessionEffects.
     * Повторный startRealtimeSync после этого создаст подписку заново.
     */
    fun stopRealtimeSync() {
        realtimeJob?.cancel()
        realtimeJob = null
        isSubscribed = false
        val channel = realtimeChannel
        realtimeChannel = null
        if (channel != null) {
            scope.launch {
                runCatching { client?.realtime?.removeChannel(channel) }
            }
        }
    }

    /**
     * Перезагрузка видимых профилей из облака (pull-часть синхронизации).
     *
     * @param full true — полный pull (cold start, смена сессии);
     *             false — инкрементальный (только изменённые после курсора).
     * @param onlyChildId точечный pull одного профиля (сразу после его push).
     */
    fun refreshFromCloud(context: Context, full: Boolean = false, onlyChildId: String? = null) =
        ProfileSync.refreshFromCloud(context, full = full, onlyChildId = onlyChildId)

    /**
     * Suspend-вариант pull: ждёт завершения загрузки профилей.
     * Используется в pull-before-push (syncNow), чтобы push не ушёл
     * со stale-снапшотом до применения свежих данных из облака.
     */
    suspend fun pullFromCloud(context: Context, full: Boolean = false) =
        ProfileSync.loadProfilesFromCloud(context, full = full)

    /**
     * Отправляет обновлённое состояние конкретного ребёнка в Supabase
     * (а если есть локальное фото — сначала загружает его в облачный Storage)
     */
    fun pushChildProfile(context: Context, child: ChildProfileState, onResult: ((Boolean) -> Unit)? = null) =
        ProfileSync.pushChildProfile(context, child, onResult)

    /**
     * Полное удаление аккаунта родителя (Google Play requirement).
     * Порядок: 1) чистим Storage от фото квестов всех детей,
     * 2) RPC delete_my_account удаляет family_profiles и auth.users,
     * 3) локальный signOut. Возвращает true при успехе RPC.
     */
    suspend fun deleteAccount(context: Context): Boolean {
        val supabase = client ?: return false

        // 1. Storage: удаляем ПАПКИ всех детей целиком.
        // Раньше чистились только URL, перечисленные в состоянии профиля:
        // фото, убранные из состояния раньше, оставались в бакете навсегда
        // (в продакшене так накопилось 64 «сироты»).
        AppSharedState.children.keys.forEach { childId ->
            runCatching { PhotoStorage.deleteChildFolder(childId) }
        }

        // 2. RPC: удаляет строки family_profiles и самого auth.users.
        try {
            supabase.postgrest.rpc("delete_my_account", buildJsonObject { })
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("SupabaseManager", "delete_my_account RPC failed: ${e.message}", e)
            return false
        }

        // 3. Локальный signOut — best-effort: пользователь на сервере уже удалён.
        runCatching { supabase.auth.signOut() }
        return true
    }

    suspend fun deleteQuestPhoto(photoUrl: String): Boolean = PhotoStorage.deleteQuestPhoto(photoUrl)

    /**
     * Удаление профиля ребёнка по инициативе родителя (Настройки).
     * Порядок: 1) best-effort чистим Storage от фото профиля,
     * 2) DELETE строки family_profiles (user_id = childId),
     * 3) DELETE device_tokens ребёнка (best-effort),
     * 4) локально убираем профиль из AppSharedState и сохраняем.
     * Возвращает false, если облачное удаление не удалось (RLS/сеть) —
     * тогда локальный профиль сохраняем, чтобы не было рассинхрона.
     */
    suspend fun deleteChildProfile(context: Context, childId: String): Boolean {
        val supabase = client ?: return false
        AppSharedState.children[childId] ?: return false

        // 1. Storage: удаляем папку профиля целиком — все его фото, включая
        // те, чьи URL уже убраны из состояния (иначе они остаются навсегда).
        runCatching { PhotoStorage.deleteChildFolder(childId) }

        // 2. DELETE family_profiles — под RLS родителя (parent_user_id = auth.uid()).
        try {
            supabase.from("family_profiles").delete {
                filter { eq("user_id", childId) }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("SupabaseManager", "deleteChildProfile family_profiles failed: ${e.message}", e)
            return false
        }

        // 3. device_tokens ребёнка — best-effort (политики могут не позволять).
        runCatching {
            supabase.from("device_tokens").delete {
                filter { eq("user_id", childId) }
            }
        }

        // 4. Локальное удаление — под общим write-lock вместе с коррекцией
        // selectedChildId, чтобы читатели не увидели dangling-выбор.
        AppSharedState.write {
            AppSharedState.removeChild(childId)
            if (AppSharedState.selectedChildId == childId) {
                AppSharedState.selectedChildId = AppSharedState.children.keys.firstOrNull() ?: "user_1"
            }
        }
        com.example.familibalance.data.repository.SyncStatus.markClean(childId)
        AppStateStorage.saveLocalOnly(context)
        return true
    }
}
