package com.example.familibalance.data.supabase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Подпись ссылки — сетевой вызов: без кэша он уходил бы на каждый кадр
 * рекомпозиции списка квестов. Проверяем, что подпись переиспользуется
 * и что ошибка подписи не кэшируется (иначе фото «залипнет» пустым).
 */
@RunWith(RobolectricTestRunner::class)
class PhotoUrlCacheTest {

    @Before
    fun clearCache() {
        PhotoUrlCache.clear()
    }

    @Test
    fun `second call for same path reuses cached url`() = runTest {
        var signerCalls = 0
        val signer: suspend (String) -> String? = {
            signerCalls++
            "https://signed/$it?token=$signerCalls"
        }

        val first = PhotoUrlCache.get("user_1/a.jpg", signer)
        val second = PhotoUrlCache.get("user_1/a.jpg", signer)

        assertEquals("https://signed/user_1/a.jpg?token=1", first)
        assertEquals(first, second)
        assertEquals(1, signerCalls)
    }

    @Test
    fun `different paths are signed separately`() = runTest {
        var signerCalls = 0
        val signer: suspend (String) -> String? = {
            signerCalls++
            "https://signed/$it"
        }

        PhotoUrlCache.get("user_1/a.jpg", signer)
        PhotoUrlCache.get("user_1/b.jpg", signer)

        assertEquals(2, signerCalls)
    }

    @Test
    fun `failed signature is not cached`() = runTest {
        var signerCalls = 0
        val failing: suspend (String) -> String? = {
            signerCalls++
            null
        }
        val working: suspend (String) -> String? = {
            signerCalls++
            "https://signed/ok.jpg"
        }

        assertNull(PhotoUrlCache.get("user_1/a.jpg", failing))
        assertEquals("https://signed/ok.jpg", PhotoUrlCache.get("user_1/a.jpg", working))
        assertEquals(2, signerCalls)
    }
}
