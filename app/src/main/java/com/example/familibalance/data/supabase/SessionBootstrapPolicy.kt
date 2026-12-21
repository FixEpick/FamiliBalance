package com.example.familibalance.data.supabase

/**
 * Чистые правила восстановления сессии перед синхронизацией.
 * Вынесены из [SupabaseManager.ensureSession], чтобы покрываться юнит-тестами
 * без Supabase SDK и Android-зависимостей.
 *
 * Контекст (инцидент 2026-12-21): supabase-kt 3.9.0 в `AuthImpl.importSession`
 * при `initializing = true` делает `sessionJob.join()`, поэтому статус
 * `SessionStatus.Initializing` держится не только на время HTTP-refresh, но и
 * всё время ожидания авто-refresh (до 80 % жизни access-токена). Старый
 * `ensureSession()` ждал 5 секунд, не дожидался статуса и вызывал
 * `signInAnonymously()` — это выдавало НОВЫЙ `auth.uid()` и перезаписывало
 * валидную родительскую сессию в хранилище.
 */
internal object SessionBootstrapPolicy {

    /**
     * Сколько ждать выхода из `Initializing`, если в хранилище есть сохранённая
     * сессия. Хватает на один сетевой цикл SDK: requestTimeout 10 с +
     * retryDelay 10 с.
     */
    const val WAIT_STORED_SESSION_MS = 20_000L

    /**
     * Ожидание, когда сохранённой сессии нет (гость/устройство ребёнка).
     * Ждать бессмысленно: SDK при отсутствии сессии не выставляет
     * `NotAuthenticated`, статус так и остаётся `Initializing`.
     */
    const val WAIT_NO_STORED_SESSION_MS = 0L

    /** За сколько до истечения access-токена обновляем его заранее. */
    const val REFRESH_AHEAD_MS = 120_000L

    /**
     * Есть ли в сохранённой сессии токены, которыми можно восстановиться.
     * Пустые/пробельные значения — признак битой записи в хранилище.
     */
    fun hasUsableStoredSession(accessToken: String?, refreshToken: String?): Boolean =
        !accessToken.isNullOrBlank() || !refreshToken.isNullOrBlank()

    /** Таймаут ожидания статуса сессии перед синхронизацией. */
    fun statusWaitTimeoutMs(hasStoredSession: Boolean): Long =
        if (hasStoredSession) WAIT_STORED_SESSION_MS else WAIT_NO_STORED_SESSION_MS

    /**
     * Можно ли создавать анонимную сессию.
     *
     * Запрещено, пока в хранилище лежит сохранённая сессия: `signInAnonymously()`
     * выдаёт новый `auth.uid()` и затирает родительскую сессию (после этого push
     * идёт под чужим uid, а `auth_user_id` строки остаётся прежним).
     *
     * Если сохранённая сессия «мёртвая» (refresh-токен отозван), SDK сам вызовет
     * `clearSession()` — хранилище опустеет, и анонимка снова станет допустимой.
     */
    fun canCreateAnonymousSession(hasUser: Boolean, hasStoredSession: Boolean): Boolean =
        !hasUser && !hasStoredSession

    /**
     * Пора ли обновить access-токен заранее: он истёк или истекает в ближайшие
     * [REFRESH_AHEAD_MS] (иначе первый запрос уйдёт с протухшим токеном и
     * потратит лишний round-trip на авто-refresh SDK).
     */
    fun needsRefreshAhead(expiresAtMs: Long?, nowMs: Long): Boolean =
        expiresAtMs != null && expiresAtMs - nowMs < REFRESH_AHEAD_MS

    /**
     * Можно ли не заходить в ensureSession: пользователь уже есть, срок жизни
     * access-токена известен и он живёт ещё дольше [REFRESH_AHEAD_MS] — делать
     * и логировать нечего. На старте это отсекает 6 из 7 вызовов
     * (ProfileSync.loadProfilesFromCloud).
     *
     * Неизвестный срок ([expiresAtMs] == null) — не скипаем (перестраховка).
     */
    fun canSkipEnsureSession(hasUser: Boolean, expiresAtMs: Long?, nowMs: Long): Boolean =
        hasUser && expiresAtMs != null && !needsRefreshAhead(expiresAtMs, nowMs)
}
