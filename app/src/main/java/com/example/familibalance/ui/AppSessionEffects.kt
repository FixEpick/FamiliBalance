package com.example.familibalance.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.familibalance.MainViewModel
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.supabase.SupabaseManager
import com.example.familibalance.viewmodel.UpdateViewModel
import io.github.jan.supabase.auth.status.SessionStatus

/**
 * Жизненный цикл синхронизации данных:
 *  - ON_START: гарантируем Realtime-подписку (startRealtimeSync идемпотентен —
 *    повторный вызов no-op);
 *  - ON_RESUME: досылаем несинхронизированные данные и обновления.
 *
 * Фоновый Realtime — best-effort, а не гарантия: на TECNO (Android 13) процесс
 * замораживается, и WS-сокет умирает примерно к 40-й секунде в фоне (проверено
 * 2026-12-21: /proc/net/tcp6 по uid 2 → 0 → 2). При возврате в foreground
 * первое же чтение сокета падает с SocketException, и SDK переподключается сам
 * через reconnectDelay = 3 c (install(Realtime) в SupabaseManager) — в прогоне
 * Connected через 3.42 с. Поэтому обновления в фоне приходят только через
 * FCM-пуш, а не по WebSocket.
 *
 * Вынесено из MainActivity — activity только монтирует эффект.
 */
@Composable
fun AppSessionEffects(
    viewModel: MainViewModel,
    updateViewModel: UpdateViewModel,
    sessionStatus: SessionStatus
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Смена/восстановление сессии (логин родителя, cold start с сохранённой
    // сессией, anon→parent): первичная загрузка в MainViewModel могла
    // отработать до auth или под другой учёткой — isRowVisibleToUser тогда
    // отфильтровывал все строки, и админка открывалась пустой. Перетягиваем
    // профили и гарантируем Realtime-подписку под новый uid.
    val sessionUid = (sessionStatus as? SessionStatus.Authenticated)
        ?.session?.user?.id
    LaunchedEffect(sessionUid) {
        if (sessionUid != null) {
            // Другая сессия/аккаунт: курсор инкрементального pull от прежнего
            // пользователя недействителен — сбрасываем и тянем всё полностью.
            SyncStatus.resetPullCursor()
            SupabaseManager.refreshFromCloud(context, full = true)
            SupabaseManager.startRealtimeSync(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (sessionStatus is SessionStatus.Authenticated) {
                        SupabaseManager.startRealtimeSync(context)
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    // Смена дня/недели могла наступить в фоне: прогоняем
                    // сбросы квестов без перезапуска приложения.
                    viewModel.checkResets()
                    viewModel.forceSync()
                    // Возврат из настроек/установщика: продолжаем обновление
                    // либо сбрасываем зависший спиннер.
                    updateViewModel.onResume()
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    // Экран ушёл в фон (в т.ч. открылся системный установщик) —
                    // помечаем это, чтобы на возврате не залипнуть в Installing.
                    updateViewModel.onBackground()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
