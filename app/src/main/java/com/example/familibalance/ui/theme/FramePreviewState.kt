package com.example.familibalance.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Live-предпросмотр рамки карточки баланса (аналог [ThemePreviewState]).
 *
 * Пока идёт примерка, карточка баланса на главной рисуется в примеряемой
 * рамке — даже если она ещё не куплена. Живёт только в UI-памяти:
 * в профиль не пишется и в Supabase не уезжает. Сбрасывается при выходе
 * из детского раздела, при сворачивании приложения, по таймеру
 * и кнопкой ✕ на плашке предпросмотра.
 */
object FramePreviewState {
    var previewFrameId: String? by mutableStateOf(null)
}
