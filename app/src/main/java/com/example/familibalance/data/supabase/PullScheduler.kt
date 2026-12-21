package com.example.familibalance.data.supabase

import android.content.Context
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Дедуп/дебаунс pull-запросов из облака (точка входа — [ProfileSync.refreshFromCloud]).
 *
 * На старте приложения запросы прилетают пачкой: AppSessionEffects после
 * появления sessionUid, точечные pull'ы после push каждого изменённого
 * ребёнка, ручная синхронизация. Раньше каждый запускал свой
 * loadProfilesFromCloud — 4-6 сетевых pull'ов подряд (замер 2026-12-21).
 *
 * Теперь запросы копятся в [Pending] и склеиваются в один проход:
 *  - общий pull (full или без onlyChildId) перекрывает точечные;
 *  - если общего нет — точечные выполняются по одному на накопленный user_id;
 *  - после общего pull, как и раньше, дёргается [SupabaseManager.onCloudRefresh].
 */
internal object PullScheduler {

    /** Окно склейки: пачка refreshFromCloud в пределах окна даёт один pull. */
    const val DEBOUNCE_MS = 150L

    /** Один снятый с очереди проход (см. [Pending.drain]). */
    internal data class Batch(
        /** Общий pull с full = true (перекрывает точечные). */
        val full: Boolean,
        /** Нужен общий pull (full или инкрементальный). */
        val general: Boolean,
        /** После общего pull — повод дослать dirty-профили. */
        val hook: Boolean,
        /** Точечные pull'ы (используются, только если [general] == false). */
        val children: List<String>
    )

    /**
     * Чистая очередь запросов (покрыта юнит-тестами).
     * Общий pull важнее точечных, дубликаты детей схлопываются.
     */
    internal class Pending {
        private var fullRequested = false
        private var generalRequested = false
        private val childIds = linkedSetOf<String>()

        fun add(full: Boolean, onlyChildId: String?) {
            if (full) fullRequested = true
            if (onlyChildId != null) childIds += onlyChildId else generalRequested = true
        }

        fun isEmpty(): Boolean = !fullRequested && !generalRequested && childIds.isEmpty()

        fun drain(): Batch {
            val batch = Batch(
                full = fullRequested,
                general = fullRequested || generalRequested,
                hook = fullRequested || generalRequested,
                children = childIds.toList()
            )
            fullRequested = false
            generalRequested = false
            childIds.clear()
            return batch
        }
    }

    private val lock = Any()
    private val pending = Pending()
    private var job: Job? = null

    /** Кладёт запрос в очередь; drain-цикл стартует, если ещё не запущен. */
    fun schedule(context: Context, full: Boolean = false, onlyChildId: String? = null) {
        synchronized(lock) {
            pending.add(full, onlyChildId)
            if (job?.isActive == true) return
            job = SupabaseManager.scope.launch(SupabaseManager.exceptionHandler) {
                drainLoop(context)
            }
        }
    }

    private suspend fun drainLoop(context: Context) {
        while (true) {
            delay(DEBOUNCE_MS.milliseconds)
            val batch: Batch
            synchronized(lock) {
                if (pending.isEmpty()) {
                    job = null
                    return
                }
                batch = pending.drain()
            }
            if (batch.general) {
                ProfileSync.loadProfilesFromCloud(context, full = batch.full)
                if (batch.hook) SupabaseManager.onCloudRefresh?.invoke()
            } else {
                batch.children.forEach { childId ->
                    ProfileSync.loadProfilesFromCloud(context, onlyChildId = childId)
                }
            }
        }
    }
}
