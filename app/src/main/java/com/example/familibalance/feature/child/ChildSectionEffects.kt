package com.example.familibalance.feature.child

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.familibalance.ui.theme.FramePreviewState
import com.example.familibalance.ui.theme.ThemePreviewState

/**
 * Жизненный цикл live-preview темы:
 * - сброс при выходе из детского раздела/смене ребёнка;
 * - сброс при сворачивании приложения (ON_STOP);
 * - автосброс через 30 секунд «осмотра», если шторка закрыта.
 *
 * Возвращает оставшиеся секунды для плашки предпросмотра.
 */
@Composable
internal fun rememberThemePreviewCountdown(
    childId: String,
    showThemeSheet: Boolean
): Int {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(childId) {
        onDispose {
            ThemePreviewState.previewThemeId = null
            FramePreviewState.previewFrameId = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                ThemePreviewState.previewThemeId = null
                FramePreviewState.previewFrameId = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var previewSecondsLeft by remember { mutableIntStateOf(0) }
    // Отсчёт один на оба предпросмотра: тема и рамка живут по одним правилам.
    LaunchedEffect(ThemePreviewState.previewThemeId, FramePreviewState.previewFrameId, showThemeSheet) {
        val hasPreview = ThemePreviewState.previewThemeId != null ||
            FramePreviewState.previewFrameId != null
        if (hasPreview && !showThemeSheet) {
            for (remaining in 30 downTo 1) {
                previewSecondsLeft = remaining
                kotlinx.coroutines.delay(1000L)
            }
            ThemePreviewState.previewThemeId = null
            FramePreviewState.previewFrameId = null
            previewSecondsLeft = 0
        } else {
            previewSecondsLeft = 0
        }
    }
    return previewSecondsLeft
}

/** Состояние pull-to-refresh с защитным таймаутом от «вечного» индикатора. */
@Stable
internal class SyncRefreshState {
    var isRefreshing by mutableStateOf(false)
}

@Composable
internal fun rememberSyncRefreshState(isSynced: Boolean): SyncRefreshState {
    val state = remember { SyncRefreshState() }

    LaunchedEffect(isSynced) {
        if (isSynced) state.isRefreshing = false
    }

    // forceSync() асинхронный, а isSynced не эмитит, если значение
    // не изменилось (всё синхронизировано или офлайн).
    LaunchedEffect(state.isRefreshing) {
        if (state.isRefreshing) {
            kotlinx.coroutines.delay(15_000)
            state.isRefreshing = false
        }
    }
    return state
}
