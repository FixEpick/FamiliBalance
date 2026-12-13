package com.example.familibalance.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Паритет RU/EN строк: одинаковый набор ключей, одинаковые
 * format-плейсхолдеры, отсутствие кириллицы в EN и непустые значения.
 */
class LocalizationParityTest {

    private data class Entry(
        val text: String,
        val placeholders: Set<String>,
        val translatable: Boolean
    )

    private val ru = parse("values/strings.xml")
    private val en = parse("values-en/strings.xml")

    @Test
    fun `key sets match`() {
        val ruKeys = ru.filterValues { it.translatable }.keys
        assertEquals(ruKeys, en.keys)
    }

    @Test
    fun `format placeholders match`() {
        ru.filterValues { it.translatable }.forEach { (name, ruEntry) ->
            val enEntry = en[name] ?: error("Нет EN-строки для $name")
            assertEquals("Плейсхолдеры не совпадают: $name", ruEntry.placeholders, enEntry.placeholders)
        }
    }

    @Test
    fun `english strings contain no cyrillic`() {
        en.forEach { (name, entry) ->
            if (name == "language_ru") return@forEach
            val hasCyrillic = entry.text.any { char ->
                char in 'А'..'я' || char == 'Ё' || char == 'ё'
            }
            assertFalse("Кириллица в EN-строке $name: ${entry.text}", hasCyrillic)
        }
    }

    @Test
    fun `all values are non blank`() {
        (ru + en).forEach { (name, entry) ->
            assertTrue("Пустая строка: $name", entry.text.isNotBlank())
        }
    }

    private fun parse(relativePath: String): Map<String, Entry> {
        val candidates = listOf(
            File("src/main/res/$relativePath"),
            File("app/src/main/res/$relativePath")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Не найден ресурс $relativePath (проверены: ${candidates.joinToString()})")

        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
        val entries = mutableMapOf<String, Entry>()

        val strings = document.getElementsByTagName("string")
        for (index in 0 until strings.length) {
            val node = strings.item(index) as? Element ?: continue
            val name = node.getAttribute("name")
            if (name.isBlank()) continue
            val text = node.textContent.trim()
            entries[name] = Entry(
                text = text,
                placeholders = placeholders(text),
                translatable = node.getAttribute("translatable") != "false"
            )
        }

        val plurals = document.getElementsByTagName("plurals")
        for (index in 0 until plurals.length) {
            val node = plurals.item(index) as? Element ?: continue
            val name = node.getAttribute("name")
            if (name.isBlank()) continue
            val items = node.getElementsByTagName("item")
            val text = buildString {
                for (itemIndex in 0 until items.length) {
                    appendLine(items.item(itemIndex).textContent)
                }
            }.trim()
            entries[name] = Entry(
                text = text,
                placeholders = placeholders(text),
                translatable = true
            )
        }
        return entries
    }

    private fun placeholders(text: String): Set<String> =
        PLACEHOLDER.findAll(text).map { it.value }.toSet()

    private companion object {
        val PLACEHOLDER = Regex("""%(\d+\$)?[sd]""")
    }
}
