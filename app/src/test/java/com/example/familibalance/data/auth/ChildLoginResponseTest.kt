package com.example.familibalance.data.auth

import com.example.familibalance.data.PinHasher
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Контракт клиента с RPC входа ребёнка.
 *
 * Это самое хрупкое место синхронизации: если сервер поменяет имя поля
 * или тип `state_version`, ребёнок «войдёт», но не сможет писать в облако
 * (и это выглядит как «конфликт версий»). Тесты фиксируют формат ответов
 * и совместимость PIN-хеша с серверной проверкой claim_child_profile.
 */
class ChildLoginResponseTest {

    // ---------- verify_child_login ----------

    @Test
    fun `parses snake_case rows with state_version`() {
        val json = Json.parseToJsonElement(
            """[{"user_id":"user_1","state_json":"{\"name\":\"rety\"}","state_version":4}]"""
        )

        val rows = parseVerifyLoginRows(json)

        assertEquals(1, rows.size)
        assertEquals("user_1", rows[0].userId)
        assertEquals("""{"name":"rety"}""", rows[0].stateJson)
        assertEquals(4L, rows[0].serverVersion)
    }

    @Test
    fun `parses camelCase rows`() {
        val json = Json.parseToJsonElement(
            """[{"userId":"user_2","stateJson":"{}","stateVersion":7}]"""
        )

        val rows = parseVerifyLoginRows(json)

        assertEquals("user_2", rows[0].userId)
        assertEquals(7L, rows[0].serverVersion)
    }

    @Test
    fun `accepts a single object instead of array`() {
        val json = Json.parseToJsonElement(
            """{"user_id":"user_3","state_json":"{}","state_version":1}"""
        )

        assertEquals(1, parseVerifyLoginRows(json).size)
    }

    @Test
    fun `missing state_version falls back to zero`() {
        val json = Json.parseToJsonElement("""[{"user_id":"u","state_json":"{}"}]""")

        assertEquals(0L, parseVerifyLoginRows(json)[0].serverVersion)
    }

    @Test
    fun `rows without required fields are skipped`() {
        val json = Json.parseToJsonElement(
            """[{"user_id":"only_id"},{"state_json":"{}"},{"user_id":"ok","state_json":"{}"}]"""
        )

        val rows = parseVerifyLoginRows(json)

        assertEquals(1, rows.size)
        assertEquals("ok", rows[0].userId)
    }

    @Test
    fun `empty array and non-json produce no rows`() {
        assertTrue(parseVerifyLoginRows(Json.parseToJsonElement("[]")).isEmpty())
        assertTrue(parseVerifyLoginRows(Json.parseToJsonElement("null")).isEmpty())
        assertTrue(parseVerifyLoginRows(Json.parseToJsonElement("\"oops\"")).isEmpty())
    }

    // ---------- claim_child_profile ----------

    @Test
    fun `claim result true variants are treated as success`() {
        listOf("true", "TRUE", " true ", "\"true\"", "t", "1").forEach { raw ->
            assertTrue("ожидали success для $raw", parseClaimResult(raw))
        }
    }

    @Test
    fun `claim result false and garbage are treated as refusal`() {
        // Пустой/непонятный ответ = отказа нет привязки сессии: без неё
        // ребёнок всё равно не сможет писать в облако.
        listOf(null, "", "false", "FALSE", "\"false\"", "0", "null", "error").forEach { raw ->
            assertFalse("ожидали отказ для $raw", parseClaimResult(raw))
        }
    }

    // ---------- PIN: клиент и сервер должны понимать один формат ----------

    /** Повторяет https://…/claim_child_profile: sha256(salt|pin) для salted-формата. */
    private fun serverPinAccepts(storedPin: String, inputPin: String): Boolean {
        if (storedPin.isBlank()) return false
        return if (storedPin.contains(':')) {
            val salt = storedPin.substringBefore(':')
            val expected = storedPin.substringAfter(':')
            sha256("$salt:$inputPin") == expected
        } else {
            sha256(inputPin) == storedPin || inputPin == storedPin
        }
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    @Test
    fun `salted pin hash from PinHasher is accepted by server algorithm`() {
        val salt = PinHasher.generateSalt()
        val stored = PinHasher.hash("5555", salt)

        assertTrue("salted-хеш должен проверяться на сервере", serverPinAccepts(stored, "5555"))
        assertFalse(serverPinAccepts(stored, "5556"))
    }

    @Test
    fun `legacy hex pin hash is accepted by server algorithm`() {
        val stored = PinHasher.hash("1234", "")

        assertTrue(serverPinAccepts(stored, "1234"))
        assertFalse(serverPinAccepts(stored, "4321"))
    }

    @Test
    fun `legacy plaintext pin is accepted by server algorithm`() {
        // Старые профили хранили PIN открытым текстом — вход должен работать,
        // клиент перехэширует его после успешного логина.
        assertTrue(serverPinAccepts("9999", "9999"))
        assertFalse(serverPinAccepts("9999", "0000"))
    }

    @Test
    fun `empty stored pin never matches`() {
        assertFalse(serverPinAccepts("", "5555"))
    }
}
