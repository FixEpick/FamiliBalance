package com.example.familibalance.data.supabase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Правила восстановления сессии перед синхронизацией.
 *
 * Регрессия (инцидент 2026-12-21): старый `ensureSession()` ждал статус 5 секунд
 * и при `Initializing` вызывал `signInAnonymously()`, перезаписывая сохранённую
 * родительскую сессию новым `auth.uid()`. Покрываем оба запрета: не создавать
 * анонимную сессию при сохранённой сессии и не ждать «пустое» ожидание без неё.
 */
class SessionBootstrapPolicyTest {

    // ── hasUsableStoredSession ──

    @Test
    fun `stored session with both tokens is usable`() {
        assertTrue(SessionBootstrapPolicy.hasUsableStoredSession("access", "refresh"))
    }

    @Test
    fun `stored session with only access token is usable`() {
        assertTrue(SessionBootstrapPolicy.hasUsableStoredSession("access", ""))
    }

    @Test
    fun `stored session with only refresh token is usable`() {
        assertTrue(SessionBootstrapPolicy.hasUsableStoredSession("", "refresh"))
    }

    @Test
    fun `blank tokens mean broken record and not a session`() {
        assertFalse(SessionBootstrapPolicy.hasUsableStoredSession(" ", "\n"))
        assertFalse(SessionBootstrapPolicy.hasUsableStoredSession(null, null))
    }

    // ── statusWaitTimeoutMs ──

    @Test
    fun `stored session gives sdk a full network cycle`() {
        // 10 c requestTimeout + 10 c retryDelay из supabase-kt 3.9.0
        assertEquals(20_000L, SessionBootstrapPolicy.statusWaitTimeoutMs(hasStoredSession = true))
    }

    @Test
    fun `no stored session means no wait`() {
        // Без сохранённой сессии статус не выйдет из Initializing сам —
        // ждать нечего, сразу можно идти на анонимный вход.
        assertEquals(0L, SessionBootstrapPolicy.statusWaitTimeoutMs(hasStoredSession = false))
    }

    // ── canCreateAnonymousSession ──

    @Test
    fun `anonymous session is forbidden when stored session exists`() {
        // Главный инвариант: сессия в хранилище есть, но SDK её ещё не поднял
        // (идёт refresh) — анонимный вход перезаписал бы её новым uid.
        assertFalse(
            SessionBootstrapPolicy.canCreateAnonymousSession(
                hasUser = false,
                hasStoredSession = true
            )
        )
    }

    @Test
    fun `anonymous session is forbidden when user already exists`() {
        assertFalse(
            SessionBootstrapPolicy.canCreateAnonymousSession(
                hasUser = true,
                hasStoredSession = true
            )
        )
        assertFalse(
            SessionBootstrapPolicy.canCreateAnonymousSession(
                hasUser = true,
                hasStoredSession = false
            )
        )
    }

    @Test
    fun `anonymous session is allowed only for empty storage without user`() {
        // Устройство ребёнка / гость: сохранённой сессии нет — нужен свой uid.
        assertTrue(
            SessionBootstrapPolicy.canCreateAnonymousSession(
                hasUser = false,
                hasStoredSession = false
            )
        )
    }

    // ── needsRefreshAhead ──

    @Test
    fun `expired access token needs refresh ahead`() {
        val now = 1_000_000_000L
        assertTrue(SessionBootstrapPolicy.needsRefreshAhead(expiresAtMs = now - 1, nowMs = now))
    }

    @Test
    fun `token expiring within two minutes needs refresh ahead`() {
        val now = 1_000_000_000L
        assertTrue(SessionBootstrapPolicy.needsRefreshAhead(expiresAtMs = now + 60_000, nowMs = now))
    }

    @Test
    fun `token expiring in exactly two minutes does not need refresh ahead`() {
        val now = 1_000_000_000L
        assertFalse(SessionBootstrapPolicy.needsRefreshAhead(expiresAtMs = now + 120_000, nowMs = now))
    }

    @Test
    fun `fresh token and unknown token do not need refresh`() {
        val now = 1_000_000_000L
        assertFalse(SessionBootstrapPolicy.needsRefreshAhead(expiresAtMs = now + 3_600_000, nowMs = now))
        assertFalse(SessionBootstrapPolicy.needsRefreshAhead(expiresAtMs = null, nowMs = now))
    }

    // ── canSkipEnsureSession ──

    @Test
    fun `can skip ensureSession when user exists and token is fresh`() {
        val now = 1_000_000_000L
        assertTrue(SessionBootstrapPolicy.canSkipEnsureSession(true, now + 3_600_000, now))
    }

    @Test
    fun `cannot skip ensureSession when token expires within two minutes`() {
        val now = 1_000_000_000L
        assertFalse(SessionBootstrapPolicy.canSkipEnsureSession(true, now + 60_000, now))
    }

    @Test
    fun `cannot skip ensureSession without user or without expiry`() {
        val now = 1_000_000_000L
        assertFalse(SessionBootstrapPolicy.canSkipEnsureSession(false, now + 3_600_000, now))
        assertFalse(SessionBootstrapPolicy.canSkipEnsureSession(true, null, now))
    }
}
