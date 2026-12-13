package com.example.familibalance.data.supabase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.time.Duration.Companion.hours

/**
 * Фото квестов в Supabase Storage (бакет `quest-photos`, приватный).
 *
 * В профиле хранится ПУТЬ внутри бакета (`<childId>/quest_<ts>_<id>.jpg`),
 * а ссылка подписывается только в момент показа ([resolvePhotoUrl]).
 * Раньше хранился публичный URL — бакет был открыт всему интернету.
 *
 * Обратная совместимость: старые значения в виде
 * `https://<ref>.supabase.co/storage/v1/object/public/quest-photos/...`
 * распознаются и приводятся к пути.
 */
internal object PhotoStorage {

    private const val BUCKET = "quest-photos"

    /** Максимальная сторона фото после сжатия — хватает для проверки родителем. */
    private const val MAX_DIMENSION = 1600
    private const val JPEG_QUALITY = 80

    /** Время жизни подписанной ссылки (кэш держит меньше — см. [PhotoUrlCache]). */
    private val SIGNED_URL_TTL = 1.hours

    // ───────────────────────────── Загрузка ─────────────────────────────────

    /**
     * Загружает фото в Storage и возвращает ПУТЬ в бакете (не URL):
     * подписывать ссылку заранее нельзя — она истечёт.
     */
    suspend fun uploadPhotoToStorage(context: Context, userId: String, uri: Uri): String? {
        val supabase = SupabaseManager.client ?: return null
        return try {
            val bytes = withContext(Dispatchers.IO) { readCompressedBytes(context, uri) }
                ?: return null
            val uniqueId = java.util.UUID.randomUUID().toString().substring(0, 8)
            val fileName = "$userId/quest_${System.currentTimeMillis()}_$uniqueId.jpg"
            supabase.storage.from(BUCKET).upload(fileName, bytes) { upsert = true }
            fileName
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("SupabaseManager", "Ошибка загрузки фото в Storage: ${e.message}")
            null
        }
    }

    // ───────────────────────────── Разрешение ───────────────────────────────

    /** Значение — http(s)-ссылка. */
    fun isHttpUrl(value: String?): Boolean {
        val v = value?.trim().orEmpty()
        return v.startsWith("http://", ignoreCase = true) ||
            v.startsWith("https://", ignoreCase = true)
    }

    /** Значение — локальный файл/контент, который ещё не загружен в облако. */
    fun isLocalFile(value: String?): Boolean {
        val v = value?.trim().orEmpty()
        return v.startsWith("content://") || v.startsWith("file://") || v.startsWith("/")
    }

    /**
     * Значение уже лежит в облаке (http-ссылка или путь в бакете).
     * Используется при синхронизации, чтобы не «перезаливать» уже
     * загруженное фото: путь не является локальным файлом.
     */
    fun isRemote(value: String?): Boolean {
        val v = value?.trim().orEmpty()
        if (v.isEmpty()) return false
        return !isLocalFile(v)
    }

    /**
     * Приводит значение из профиля к пути в бакете.
     * null — это не наше фото (внешняя ссылка) или пустое значение.
     */
    fun toStoragePath(value: String?): String? {
        val v = value?.trim().orEmpty()
        if (v.isEmpty()) return null
        if (!isHttpUrl(v)) return if (isLocalFile(v)) null else v

        // legacy-публичный URL: .../object/public/quest-photos/<path>
        val marker = "/$BUCKET/"
        val idx = v.indexOf(marker)
        if (idx < 0) return null
        return v.substring(idx + marker.length)
            .substringBefore('?')
            .substringBefore('#')
            .ifBlank { null }
    }

    /**
     * Готовая ссылка для показа фото: путь подписывается, локальный файл
     * и внешняя ссылка отдаются как есть.
     */
    suspend fun resolvePhotoUrl(value: String?): String? {
        val v = value?.trim().orEmpty()
        if (v.isEmpty()) return null
        if (isLocalFile(v)) return v

        if (isHttpUrl(v)) {
            // Старая публичная ссылка могла перестать работать (бакет закрыт):
            // извлекаем путь и подписываем заново. Внешнюю ссылку — как есть.
            val path = toStoragePath(v) ?: return v
            return PhotoUrlCache.get(path) { sign(it) } ?: v
        }

        return PhotoUrlCache.get(v) { sign(it) }
    }

    private suspend fun sign(path: String): String? {
        val supabase = SupabaseManager.client ?: return null
        return try {
            supabase.storage.from(BUCKET).createSignedUrl(path, SIGNED_URL_TTL)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("SupabaseManager", "Не удалось подписать ссылку на фото: ${e.message}")
            null
        }
    }

    // ────────────────────────────── Удаление ────────────────────────────────

    /**
     * Удаляет ВСЮ папку профиля в бакете (`<childId>/…`).
     *
     * [deleteQuestPhoto] чистит только те файлы, чьи URL ещё есть в состоянии
     * профиля. Фото, удалённые из состояния раньше (или потерянные при
     * конфликтах синхронизации), оставались в бакете навсегда: в продакшене
     * накопилось 64 таких «сироты», которые до перевода бакета в приватный
     * были доступны по прямой ссылке.
     */
    /**
     * Полные пути файлов для удаления: `list()` может вернуть как имя файла,
     * так и путь вместе с префиксом. Двойной префикс (`id/id/quest.jpg`)
     * привёл бы к «тихому» отказу удаления — фото остались бы в бакете.
     */
    internal fun childFilePaths(childId: String, listedNames: List<String>): List<String> {
        val prefix = "$childId/"
        return listedNames.map { name ->
            if (name.startsWith(prefix)) name else prefix + name
        }
    }

    suspend fun deleteChildFolder(childId: String): Boolean {
        if (childId.isBlank()) return false
        val supabase = SupabaseManager.client ?: return true
        return try {
            val bucket = supabase.storage.from(BUCKET)
            val paths = childFilePaths(childId, bucket.list(prefix = childId).map { it.name })
            if (paths.isNotEmpty()) bucket.delete(paths)
            Log.d("SupabaseManager", "Storage: папка $childId очищена (${paths.size} файлов)")
            true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("SupabaseManager", "Ошибка очистки папки $childId: ${e.message}")
            false
        }
    }

    suspend fun deleteQuestPhoto(photoUrl: String): Boolean {
        if (photoUrl.isBlank()) return true
        val supabase = SupabaseManager.client ?: return true

        // Работает и для пути, и для legacy-публичного URL.
        val fileName = toStoragePath(photoUrl)
        if (fileName.isNullOrBlank()) {
            // Локальный файл или чужая ссылка — в Storage удалять нечего.
            return true
        }

        return try {
            supabase.storage.from(BUCKET).delete(fileName)
            true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("SupabaseManager", "Ошибка удаления фото из Storage: ${e.message}")
            false
        }
    }

    // ───────────────────────────── Сжатие ───────────────────────────────────

    /**
     * Читает фото и сжимает: длинная сторона ≤ [MAX_DIMENSION], JPEG [JPEG_QUALITY].
     * Большие фото из галереи (12+ МБ) не влезали в 30-секундный таймаут
     * uploadIfLocal — push отменялся, и родитель получал только пуш без квеста.
     * Если декодирование не удалось (HEIC и т.п.) — отдаём исходные байты.
     */
    private fun readCompressedBytes(context: Context, uri: Uri): ByteArray? {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return raw

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
        }
        val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size, decodeOpts)
            ?: return raw

        return try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int): Int {
        val maxSide = maxOf(width, height)
        var sample = 1
        while (maxSide / (sample * 2) >= MAX_DIMENSION) sample *= 2
        return sample
    }
}
