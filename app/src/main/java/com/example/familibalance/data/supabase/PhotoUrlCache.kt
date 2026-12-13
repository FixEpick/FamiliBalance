package com.example.familibalance.data.supabase

import android.util.LruCache
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Кэш подписанных ссылок (signed URL) на фото квестов.
 *
 * Бакет `quest-photos` приватный, поэтому ссылка живёт ограниченное время.
 * Подписывать её на каждый кадр рекомпозиции нельзя (сетевой запрос + новый
 * ключ для кэша Coil), поэтому держим подписи в памяти с запасом до истечения.
 *
 * TTL кэша (45 мин) намеренно меньше времени жизни подписи (1 час): ссылка
 * не протухнет между кадрами, но и не будет висеть в памяти сутками.
 */
internal object PhotoUrlCache {

    private const val TTL_MS = 45L * 60 * 1000

    private data class Entry(val url: String, val expiresAt: Long)

    /** 64 записи — с запасом на пару профилей с квестами и аватарами. */
    private val cache = LruCache<String, Entry>(64)
    private val mutex = Mutex()

    fun clear() = cache.evictAll()

    /**
     * Ссылка для [path]: из кэша или через [signer].
     * null — подписать не удалось (нет сети/сессии) — вызывающий решает,
     * что показать.
     */
    suspend fun get(path: String, signer: suspend (String) -> String?): String? {
        freshFromCache(path)?.let { return it }
        return mutex.withLock {
            // Пока ждали мьютекс, ссылку мог подписать другой вызов.
            freshFromCache(path)?.let { return@withLock it }
            val url = signer(path) ?: return@withLock null
            cache.put(path, Entry(url, System.currentTimeMillis() + TTL_MS))
            url
        }
    }

    private fun freshFromCache(path: String): String? {
        val entry = cache.get(path) ?: return null
        if (entry.expiresAt > System.currentTimeMillis()) return entry.url
        cache.remove(path)
        return null
    }
}
