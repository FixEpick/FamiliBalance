package com.example.familibalance.data.supabase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Переход на приватный бакет: в профиле хранится ПУТЬ, а старые записи
 * содержат публичный URL. Ошибка в этом разборе = фото не открывается
 * или удаляется не тот файл, поэтому покрываем оба формата.
 */
class PhotoStoragePathTest {

    private val publicUrl =
        "https://cbrmbwrnrmksyequxlwh.supabase.co/storage/v1/object/public/" +
            "quest-photos/user_42/quest_1730000000_ab12cd34.jpg"

    @Test
    fun `legacy public url converts to storage path`() {
        assertEquals(
            "user_42/quest_1730000000_ab12cd34.jpg",
            PhotoStorage.toStoragePath(publicUrl)
        )
    }

    @Test
    fun `legacy public url with query params keeps only path`() {
        val withQuery = "$publicUrl?download=1&token=abc"
        assertEquals(
            "user_42/quest_1730000000_ab12cd34.jpg",
            PhotoStorage.toStoragePath(withQuery)
        )
    }

    @Test
    fun `plain storage path stays unchanged`() {
        val path = "user_42/quest_1730000000_ab12cd34.jpg"
        assertEquals(path, PhotoStorage.toStoragePath(path))
    }

    @Test
    fun `local content uri is not a storage path`() {
        assertNull(PhotoStorage.toStoragePath("content://media/external/images/1234"))
        assertNull(PhotoStorage.toStoragePath("file:///data/user/0/app/cache/photo.jpg"))
    }

    @Test
    fun `foreign http url is not our photo`() {
        assertNull(PhotoStorage.toStoragePath("https://example.com/other/picture.jpg"))
    }

    // ── childFilePaths: пути для удаления всей папки профиля ──

    @Test
    fun `listed file names get folder prefix`() {
        assertEquals(
            listOf("user_42/a.jpg", "user_42/b.jpg"),
            PhotoStorage.childFilePaths("user_42", listOf("a.jpg", "b.jpg"))
        )
    }

    @Test
    fun `already prefixed names are not duplicated`() {
        // list() может вернуть путь вместе с префиксом: "id/id/x.jpg"
        // в delete означает «файл не найден», и фото навсегда остаётся в бакете.
        assertEquals(
            listOf("user_42/a.jpg"),
            PhotoStorage.childFilePaths("user_42", listOf("user_42/a.jpg"))
        )
    }

    @Test
    fun `empty listing produces empty paths`() {
        assertEquals(emptyList<String>(), PhotoStorage.childFilePaths("user_42", emptyList()))
    }

    @Test
    fun `blank values produce null`() {
        assertNull(PhotoStorage.toStoragePath(null))
        assertNull(PhotoStorage.toStoragePath(""))
        assertNull(PhotoStorage.toStoragePath("   "))
    }

    // ── isRemote: по нему синхронизация решает, надо ли заливать фото ──

    @Test
    fun `storage path counts as already uploaded`() {
        // Ключевой кейс: путь не имеет scheme, и раньше он считался локальным
        // файлом — фото «перезаливалось» на каждый push.
        assertTrue(PhotoStorage.isRemote("user_42/quest_1.jpg"))
    }

    @Test
    fun `legacy http url counts as already uploaded`() {
        assertTrue(PhotoStorage.isRemote(publicUrl))
    }

    @Test
    fun `local capture counts as not uploaded yet`() {
        assertFalse(PhotoStorage.isRemote("content://media/external/images/1234"))
        assertFalse(PhotoStorage.isRemote("file:///data/user/0/app/cache/photo.jpg"))
        assertFalse(PhotoStorage.isRemote("/data/user/0/app/cache/photo.jpg"))
        assertFalse(PhotoStorage.isRemote(null))
        assertFalse(PhotoStorage.isRemote(""))
    }
}
