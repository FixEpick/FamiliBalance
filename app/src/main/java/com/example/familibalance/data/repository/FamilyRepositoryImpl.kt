package com.example.familibalance.data.repository

import android.content.Context
import android.util.Log
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.storage.AppStateStorage
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.supabase.SupabaseManager
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.util.SandboxProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Реализация [FamilyRepository] поверх текущего Storage Layer:
 * AppSharedState (в памяти) + AppStateStorage (SharedPreferences) + SupabaseManager (облако).
 */
class FamilyRepositoryImpl(context: Context) : FamilyRepository {

    private val appContext = context.applicationContext

    /** Защита от рекурсивного шторма: повторный вход в retryDirtyChildren игнорируется. */
    private val retryInProgress = AtomicBoolean(false)

    /** Число push-запросов в полёте — для UI-статуса «синхронизация идёт». */
    private val pendingPushes = AtomicInteger(0)
    private val _isSyncing = MutableStateFlow(false)

    override val isSynced: StateFlow<Boolean> = SyncStatus.isSynced
    override val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    override val onRemoteStateChanged: SharedFlow<Unit> = AppSharedState.remoteStateChanged

    /** Scope для отложенной IO-инициализации (SecurePrefs/сеть) — не блокирует main. */
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // Вся инициализация — на IO: SyncStatus.attach читает
        // EncryptedSharedPreferences (дешифровка на каждый ключ),
        // retryDirtyChildren может дёргать сеть. На main это давало фризы.
        initScope.launch {
            // Восстанавливаем dirty-статусы с диска и запускаем монитор сети
            SyncStatus.attach(appContext)
            NetworkMonitor.start(appContext)

            // Сеть появилась -> автоматически досылаем несинхронизированные профили
            NetworkMonitor.addListener { online ->
                if (online && SyncStatus.hasDirtyChildren()) {
                    retryDirtyChildren()
                }
            }

            // После общего pull из облака (смена сессии, ручная синхронизация)
            // пробуем дослать dirty-профили: иначе несинхронизированные
            // изменения ждали бы следующего повода (свайпа/перезапуска).
            SupabaseManager.onCloudRefresh = { retryDirtyChildren() }

            // Стартовая проверка: если остались dirty-профили с прошлого запуска —
            // пробуем отправить (при offline push просто неудачен, статус сохранится)
            retryDirtyChildren()
        }
    }

    override fun childrenSnapshot(): Map<String, ChildProfileState> =
        AppSharedState.children.toMap()

    override fun getChild(userId: String): ChildProfileState? =
        AppSharedState.children[userId]

    override fun getAllChildren(): List<ChildProfileState> =
        AppSharedState.children.values.toList()

    override var selectedChildId: String
        get() = AppSharedState.selectedChildId
        set(value) {
            AppSharedState.selectedChildId = value
        }

    override fun selectChild(childId: String, pushRemote: Boolean) {
        AppSharedState.selectedChildId = childId
        if (pushRemote) {
            saveAndSync()
        } else {
            saveLocal()
        }
    }

    override fun loadState() {
        AppStateStorage.loadState(appContext)
        sanitizeSandboxProfiles()
        // После загрузки профилей досылаем всё, что осталось dirty с прошлого запуска
        retryDirtyChildren()
    }

    /**
     * Легаси-миграция тестового профиля: старые сборки сохраняли
     * sandbox_child с именем «Тестовый профиль» и принудительно
     * открытым магазином стиля (ВСЕ темы/аватары/рамки). Такой профиль
     * сбрасываем через createOrReset → «Fix» + стартовые анлоки 1-го
     * уровня. Если имя уже «Fix» — только переименовываем при
     * расхождении; честно купленные анлоки не трогаем.
     */
    private fun sanitizeSandboxProfiles() {
        val fixed = AppSharedState.children.values.mapNotNull { child ->
            if (!child.isSandbox) return@mapNotNull null
            val legacyFullUnlocks =
                child.unlockedThemes.size >= AllAppThemes.size &&
                    child.unlockedAvatars.size >= CloudAvatarType.entries.size &&
                    child.unlockedFrames.size >= AvatarFrameType.entries.size
            when {
                child.name != "Fix" && legacyFullUnlocks ->
                    SandboxProfile.createOrReset(child)
                child.name != "Fix" -> child.copy(name = "Fix")
                else -> null
            }
        }
        if (fixed.isEmpty()) return
        AppSharedState.write { AppSharedState.putAll(fixed) }
        saveLocalAsync()
    }

    /**
     * Локальное сохранение (JSON-сериализация всех профилей + запись в
     * EncryptedSharedPreferences) — только на IO. Вызов с main давал
     * Skipped frames: updateChildProfile/saveState дёргаются из UI.
     */
    private fun saveLocalAsync() {
        initScope.launch { AppStateStorage.saveLocalOnly(appContext) }
    }

    override fun saveLocal() {
        saveLocalAsync()
    }

    override fun saveAndSync(onlyChildId: String?) {
        saveLocalAsync()
        if (onlyChildId != null) {
            AppSharedState.children[onlyChildId]?.let { pushChildProfile(it) }
        } else {
            AppSharedState.children.values.forEach { pushChildProfile(it) }
        }
    }

    override fun checkResets() {
        // Изменённые профили отправляем через pushChildProfile: он помечает
        // их dirty в SyncStatus и повторяет отправку при неудаче (MVI-01).
        AppStateStorage.checkResets(appContext).forEach { changed ->
            // Сброс — локальное изменение: обновляем stateUpdatedAt/stateVersion,
            // чтобы last-writer-wins в ProfileSync не проигнорировал его.
            // Чтение свежей версии + штамповка + put — атомарно под write-lock.
            val stamped = AppSharedState.write {
                val freshVersion = AppSharedState.children[changed.id]?.stateVersion ?: 0L
                changed.copy(
                    stateUpdatedAt = System.currentTimeMillis(),
                    stateVersion = maxOf(changed.stateVersion, freshVersion) + 1
                ).also { AppSharedState.putChild(it) }
            }
            pushChildProfile(stamped)
        }
    }

    /** Счётчик инициированных push'ей — наблюдаемый признак для тестов/диагностики
     *  (dirty-флаг теперь ставится только на время upsert внутри ProfileSync). */
    internal val pushAttemptCount = java.util.concurrent.atomic.AtomicInteger(0)

    override fun pushChildProfile(child: ChildProfileState) {
        // Диагностика: push может быть пропущен молча (pending/sandbox),
        // и тогда изменения остаются только на устройстве без единой записи в лог.
        Log.d(
            "SupabaseManager",
            "push ${child.id}: status=${child.status} sandbox=${child.isSandbox} v=${child.stateVersion}"
        )
        if (child.status == "pending") return
        // Песочница (isSandbox) — локальный тестовый профиль:
        // в облако не отправляем, dirty-метку не ставим.
        if (child.isSandbox) return
        pushAttemptCount.incrementAndGet()
        // Dirty ставится внутри ProfileSync непосредственно перед upsert:
        // загрузка фото может идти десятки секунд, и всё это время Realtime
        // не должен игнорировать изменения админа (approve/reject) — иначе
        // наш устаревший снапшот затирал бы их при upsert (рассинхрон).
        pendingPushes.incrementAndGet()
        _isSyncing.value = true
        SupabaseManager.pushChildProfile(appContext, child) { success ->
            try {
                if (success) {
                    SyncStatus.markClean(child.id)
                    // НЕ вызываем retryDirtyChildren() здесь: иначе каждый успешный push
                    // запускает новый каскадный обход всех dirty-профилей (O(n²) запросов).
                    // Остальные dirty-профили подхватит текущий/следующий проход retryDirtyChildren.
                    //
                    // Pull после push: локальный push мог завершиться ПОСЛЕ того, как
                    // админ уже изменил профиль в облаке (approve/reject квеста, заявка
                    // на вывод). Realtime-обновление в этом окне игнорировалось
                    // (профиль был dirty), а наш upsert мог затереть чужое изменение.
                    // Стягиваем свежее состояние ТОЛЬКО по этому профилю (точечный
                    // pull по user_id) — applyRemoteChildJsonAsync применит его,
                    // так как профиль уже clean.
                    SupabaseManager.refreshFromCloud(appContext, onlyChildId = child.id)
                }
                // При неудаче профиль остаётся dirty — повторим при следующем push.
            } finally {
                if (pendingPushes.decrementAndGet() <= 0) {
                    pendingPushes.set(0)
                    _isSyncing.value = false
                }
            }
        }
    }

    override fun syncNow(childId: String?) {
        saveLocalAsync()
        // Pull-first: сначала дожидаемся свежих профилей из облака, чтобы
        // push ниже не отправил устаревший локальный снапшот поверх чужих
        // правок (approve/reject родителя, изменения с другого устройства).
        // LWW-проверка в ProfileSync.pushChildProfile — второй рубеж защиты.
        initScope.launch {
            // Индикатор показываем на время pull: пользователь видит, что
            // синхронизация реально идёт, а не «призрачный» спиннер.
            _isSyncing.value = true
            try {
                runCatching { SupabaseManager.pullFromCloud(appContext) }
            } finally {
                // Гасим сразу после скачивания: push'и дальше управляют
                // флагом сами через pendingPushes — ждать их здесь не нужно,
                // иначе индикатор висел до watchdog-таймаута (10 сек).
                if (pendingPushes.get() == 0) {
                    _isSyncing.value = false
                }
            }
            val targetId = childId ?: selectedChildId
            val target = AppSharedState.children[targetId]
            // Push только при наличии несинхронизированных локальных
            // изменений: чистый профиль не отправляем на каждый
            // Pull-to-Refresh — это и был источник «вечного» isSyncing.
            if (target != null && SyncStatus.isChildDirty(targetId)) {
                pushChildProfile(target)
            }
            retryDirtyChildren()
        }
        // Watchdog: если за 10 сек ни один push не завершился (сессия не создана,
        // сеть мёртвая, onResult не вызван) — принудительно сбрасываем isSyncing,
        // чтобы UI не висел на вечном спиннере. Сами push'и доработают в фоне,
        // а их колбэки безопасно обнулят счётчик (guard в pushChildProfile).
        initScope.launch {
            delay(10_000)
            if (_isSyncing.value && pendingPushes.get() > 0) {
                Log.w("FamilyRepository", "syncNow timeout: isSyncing принудительно сброшен")
                pendingPushes.set(0)
                _isSyncing.value = false
            }
        }
    }

    /** Повторяет отправку всех профилей, у которых есть неподтверждённые изменения. */
    private fun retryDirtyChildren() {
        // Один проход за раз: если синхронизация уже идёт (старт приложения +
        // NetworkMonitor + loadState могут вызвать её одновременно) — пропускаем.
        if (!retryInProgress.compareAndSet(false, true)) return
        try {
            // Снимок dirty-списка: новые dirty, появившиеся во время прохода,
            // будут обработаны следующим триггером (network/push/forceSync).
            SyncStatus.dirtyChildIdsSnapshot().forEach { id ->
                val child = AppSharedState.children[id]
                if (child != null) {
                    pushChildProfile(child)
                } else if (AppSharedState.children.isNotEmpty()) {
                    // Профиль недоступен этому устройству (удалён или принадлежит
                    // другому родителю) — push невозможен, а dirty-метка заблокировала
                    // бы isSynced навсегда. Снимаем её.
                    // (children.isEmpty() = стейт ещё не загружен — не трогаем.)
                    SyncStatus.markClean(id)
                }
            }
        } finally {
            retryInProgress.set(false)
        }
    }

    override fun updateChildProfile(profile: ChildProfileState) {
        applyChildProfile(profile, bumpVersion = true)
    }

    /**
     * Профиль с УЖЕ окончательной версией (например, после слияния при входе
     * по PIN: stateVersion = serverVersion + 1): повторный инкремент не делаем,
     * иначе push получил бы expected = server + 1 и ложный «конфликт версий».
     */
    override fun updateChildProfileWithReadyVersion(profile: ChildProfileState) {
        applyChildProfile(profile, bumpVersion = false)
    }

    private fun applyChildProfile(profile: ChildProfileState, bumpVersion: Boolean) {
        // Модель иммутабельна: заменяем экземпляр в shared state,
        // чтобы UI и Repository видели актуальную версию профиля.
        // stateUpdatedAt — метка последнего локального изменения для
        // last-writer-wins при синхронизации (ProfileSync сравнивает
        // с удалённой версией перед upsert). stateVersion — монотонный
        // счётчик, не зависящий от расхождения часов устройств.
        // max со свежей версией: если за время действия пришёл remote
        // (applyRemoteChildJson), устаревший снапшот не должен откатить
        // счётчик — иначе LWW в ProfileSync увидел бы «локальную» правку
        // с версией, коллидирующей с удалённой.
        // Чтение свежей версии, штамповка и put — атомарно под общим
        // write-lock: параллельный remote-apply (applyRemoteChildJsonAsync)
        // не вклинится между чтением stateVersion и записью.
        val stamped = AppSharedState.write {
            val freshVersion = AppSharedState.children[profile.id]?.stateVersion ?: 0L
            val stampedProfile = profile.copy(
                stateUpdatedAt = System.currentTimeMillis(),
                stateVersion = if (bumpVersion) {
                    maxOf(profile.stateVersion, freshVersion) + 1
                } else {
                    profile.stateVersion
                }
            )
            // Derived-баланс: balance = balanceBase + Σ historyItems.amountValue.
            // База вычисляется один раз (legacy-профили) и дальше хранится
            // в state_json; при явном null (сброс истории) пересчитывается.
            // Любая мутация balance без парной записи истории будет
            // автоматически «поглощена» базой — инвариант не ломается.
            val moneySum = stampedProfile.historyItems.sumOf { it.amountValue ?: 0 }
            val base = stampedProfile.balanceBase
                ?: (stampedProfile.balance - moneySum)
            val rawBalance = base + moneySum
            // Баланс НИКОГДА не уходит в минус: если леджер разошёлся
            // (например, после слияния конфликта версий или legacy-профиля),
            // клампим в 0 и подгоняем базу, чтобы инвариант
            // balance = balanceBase + Σ amountValue оставался точным.
            val safeBalance = rawBalance.coerceAtLeast(0)
            val safeBase = if (safeBalance == rawBalance) base else safeBalance - moneySum
            if (safeBalance != rawBalance) {
                Log.w(
                    "FamilyRepositoryImpl",
                    "Профиль ${stampedProfile.id}: леджер дал balance=$rawBalance — клампим в 0 " +
                        "(base=$base, moneySum=$moneySum)"
                )
            }
            stampedProfile.copy(
                balanceBase = safeBase,
                balance = safeBalance
            ).also { AppSharedState.putChild(it) }
        }
        saveLocalAsync()
        pushChildProfile(stamped)
    }
}
