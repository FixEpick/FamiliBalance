package com.example.familibalance.data.auth

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Разбор ответов RPC входа ребёнка.
 *
 * Вынесено из AuthRepository отдельными чистыми функциями: контракт с
 * сервером (snake_case/camelCase, тип state_version, ответ boolean у
 * claim_child_profile) — самое хрупкое место синхронизации, и его нужно
 * покрывать юнит-тестами без сети.
 */
internal data class VerifyLoginRow(
    val userId: String,
    val stateJson: String,
    /** state_version из строки family_profiles; 0 — сервер не прислал. */
    val serverVersion: Long
)

/**
 * `verify_child_login` возвращает TABLE(user_id text, state_json text,
 * state_version bigint) — PostgREST отдаёт массив строк. На всякий случай
 * принимаем и одиночный объект. Имена полей читаем в обоих стилях.
 */
internal fun parseVerifyLoginRows(element: JsonElement): List<VerifyLoginRow> {
    val rows = when (element) {
        is JsonArray -> element
        is JsonObject -> listOf(element)
        else -> return emptyList()
    }
    return rows.mapNotNull { rowEl ->
        val row = rowEl as? JsonObject ?: return@mapNotNull null
        val userId = row["user_id"]?.jsonPrimitive?.contentOrNull
            ?: row["userId"]?.jsonPrimitive?.contentOrNull
            ?: return@mapNotNull null
        val stateJson = row["state_json"]?.jsonPrimitive?.contentOrNull
            ?: row["stateJson"]?.jsonPrimitive?.contentOrNull
            ?: return@mapNotNull null
        val version = row["state_version"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            ?: row["stateVersion"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            ?: 0L
        VerifyLoginRow(userId = userId, stateJson = stateJson, serverVersion = version)
    }
}

/**
 * `claim_child_profile` возвращает boolean. PostgREST кодирует его как
 * `true` / `false` (иногда в кавычках), поэтому сравниваем строкой.
 * Пустой или нераспознанный ответ считаем отказом: без привязки сессии
 * ребёнок всё равно не сможет писать в облако, и молча пускать его нельзя.
 */
internal fun parseClaimResult(raw: String?): Boolean {
    val value = raw?.trim()?.removeSurrounding("\"")?.lowercase()
    return value == "true" || value == "t" || value == "1"
}
