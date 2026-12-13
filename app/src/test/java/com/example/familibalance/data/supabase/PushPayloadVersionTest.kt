package com.example.familibalance.data.supabase

import com.example.familibalance.data.model.ChildProfileDto
import com.example.familibalance.data.model.ChildProfileState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Страж инварианта push-payload (save_profile_state).
 *
 * Сервер: строка обновится только если `p_expected_version` совпадает с текущей
 * `state_version`, а триггер `enforce_family_profiles_version` требует, чтобы
 * `state_json->>'stateVersion'` было СТРОГО больше версии строки.
 *
 * Модель клиента: `stateVersion` в профиле инкрементируется при каждом
 * локальном изменении (FamilyRepositoryImpl.updateChildProfile), поэтому
 * в момент push это НОВАЯ версия, а версия строки — предыдущая.
 *
 * Регресс, который ловит этот тест (v2.5.5 и ранее): клиент отправлял
 * `expected == payload`, сервер отвечал «конфликт версий» — изменения
 * ребёнка (стрик, квесты, награды) откатывались из облака и никогда
 * не сохранялись, а UI продолжал показывать «всё синхронизировано».
 */
class PushPayloadVersionTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Правило триггера: новая версия обязана быть строго больше версии строки. */
    private fun triggerAccepts(payloadVersion: Long, rowVersion: Long): Boolean =
        payloadVersion > rowVersion

    private fun child(version: Long, balance: Int = 0) = ChildProfileState(
        id = "user_1",
        name = "rety",
        avatar = "CAT",
        initialBalance = balance
    ).copy(stateVersion = version, balance = balance)

    @Test
    fun `payload carries the new revision, expected points to the row version`() {
        val local = child(version = 5)
        val versions = ProfileSync.pushVersionsFor(local.stateVersion)
        val dto = json.decodeFromString<ChildProfileDto>(ProfileSync.buildPushStateJson(local))

        // Локальная версия 5 = строка на сервере 4 + локальное изменение.
        assertEquals(4L, versions.expected)
        assertEquals(5L, versions.payload)
        assertEquals(5L, dto.stateVersion)
        assertTrue(
            "триггер БД отклонит payload ${dto.stateVersion} при строке ${versions.expected}",
            triggerAccepts(dto.stateVersion, versions.expected)
        )
    }

    @Test
    fun `first change of a fresh profile starts from version one`() {
        val local = child(version = 1)
        val versions = ProfileSync.pushVersionsFor(local.stateVersion)
        val dto = json.decodeFromString<ChildProfileDto>(ProfileSync.buildPushStateJson(local))

        assertEquals(0L, versions.expected)
        assertEquals(1L, dto.stateVersion)
        assertTrue(triggerAccepts(dto.stateVersion, versions.expected))
    }

    @Test
    fun `expected version never goes negative`() {
        // Защита от legacy-профилей с stateVersion = 0: сервер ждёт 0, не -1.
        assertEquals(0L, ProfileSync.pushVersionsFor(0).expected)
        // payload = локальная версия как есть; триггер пропускает проверку при 0.
        assertEquals(0L, ProfileSync.pushVersionsFor(0).payload)
    }

    @Test
    fun `payload keeps the actual profile data`() {
        val local = child(version = 8, balance = 120)
        val dto = json.decodeFromString<ChildProfileDto>(ProfileSync.buildPushStateJson(local))

        assertEquals("rety", dto.name)
        assertEquals(120, dto.balance)
        assertEquals(8L, dto.stateVersion)
    }

    @Test
    fun `local profile is not mutated by building the payload`() {
        val local = child(version = 3)
        ProfileSync.buildPushStateJson(local)

        assertEquals(3L, local.stateVersion)
    }
}
