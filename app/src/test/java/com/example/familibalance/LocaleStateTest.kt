package com.example.familibalance

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Нормализация тега языка.
 *
 * Регрессия: в хранилище мог попасть регистр/регион («EN-us») или пустое
 * значение — тогда `AppLocaleState.tag` не совпадал ни с одним пунктом
 * списка языков, и галочка в шторке «Выберите язык» показывалась не на
 * активном языке.
 */
class LocaleStateTest {

    @Test
    fun `supported tags are kept as is`() {
        assertEquals("ru", normalizeLocaleTag("ru"))
        assertEquals("en", normalizeLocaleTag("en"))
    }

    @Test
    fun `case and region are stripped`() {
        assertEquals("en", normalizeLocaleTag("EN"))
        assertEquals("en", normalizeLocaleTag("en-US"))
        assertEquals("ru", normalizeLocaleTag("RU_ru"))
        assertEquals("en", normalizeLocaleTag("  En-GB  "))
    }

    @Test
    fun `unknown and empty values fall back to default`() {
        assertEquals(DEFAULT_LOCALE_TAG, normalizeLocaleTag(null))
        assertEquals(DEFAULT_LOCALE_TAG, normalizeLocaleTag(""))
        assertEquals(DEFAULT_LOCALE_TAG, normalizeLocaleTag("de"))
        assertEquals(DEFAULT_LOCALE_TAG, normalizeLocaleTag("fr-FR"))
    }

    @Test
    fun `all supported tags resolve to themselves`() {
        SUPPORTED_LOCALE_TAGS.forEach { tag ->
            assertEquals(tag, normalizeLocaleTag(tag))
        }
    }
}
