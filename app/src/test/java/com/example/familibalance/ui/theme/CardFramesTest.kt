package com.example.familibalance.ui.theme

import com.example.familibalance.ui.theme.avatar.cardFrameSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit-тесты рамок карточки баланса (v2.5.15): состав, правила
 * разблокировки, обратная совместимость старых ID, геометрия окон.
 */
class CardFramesTest {

    // ---------- Состав и правила ----------

    @Test
    fun `frames are NONE plus eight raster frames`() {
        assertEquals(9, AvatarFrameType.entries.size)
        assertEquals(AvatarFrameType.NONE, AvatarFrameType.entries.first())
        assertEquals(listOf("NONE"), DefaultUnlockedFrameIds)
    }

    @Test
    fun `paid frames cost 150 each`() {
        listOf(AvatarFrameType.NEON_TECH, AvatarFrameType.FIRE).forEach { type ->
            val rule = type.unlockRule as ThemeUnlockRule.Paid
            assertEquals("$type", 150, rule.price)
        }
    }

    @Test
    fun `level frames unlock at 5 10 and 15`() {
        assertEquals(5, (AvatarFrameType.NATURE_WOOD.unlockRule as ThemeUnlockRule.Level).minLevel)
        assertEquals(10, (AvatarFrameType.ICE_CRYSTAL.unlockRule as ThemeUnlockRule.Level).minLevel)
        assertEquals(15, (AvatarFrameType.SPACE_GALAXY.unlockRule as ThemeUnlockRule.Level).minLevel)
    }

    @Test
    fun `achievement frames are bound to the last achievement of each branch`() {
        val expected = mapOf(
            AvatarFrameType.GREEN_VINES to "Легенда Сервера",
            AvatarFrameType.ROYAL_CROWN to "Бог Гардероба",
            AvatarFrameType.PURPLE_WINGED to "Властелин Квадратных Метров"
        )
        expected.forEach { (type, title) ->
            val rule = type.unlockRule as ThemeUnlockRule.Achievement
            assertEquals(title, rule.achievementTitle)
        }
    }

    // ---------- Разблокировка ----------

    @Test
    fun `level frames unlock by level only`() {
        assertTrue(AvatarFrameType.NATURE_WOOD.isFrameUnlocked(emptyList(), level = 5))
        assertTrue(!AvatarFrameType.NATURE_WOOD.isFrameUnlocked(emptyList(), level = 4))
        assertTrue(AvatarFrameType.SPACE_GALAXY.isFrameUnlocked(emptyList(), level = 15))
        assertTrue(!AvatarFrameType.ICE_CRYSTAL.isFrameUnlocked(emptyList(), level = 9))
    }

    @Test
    fun `achievement frames unlock when the achievement is claimed`() {
        val claimed = setOf("Легенда Сервера")
        assertTrue(AvatarFrameType.GREEN_VINES.isFrameUnlocked(emptyList(), 1, claimed))
        assertTrue(!AvatarFrameType.ROYAL_CROWN.isFrameUnlocked(emptyList(), 1, claimed))
        assertTrue(!AvatarFrameType.GREEN_VINES.isFrameUnlocked(emptyList(), 1, emptySet()))
    }

    @Test
    fun `purchased frame stays unlocked regardless of the rule`() {
        assertTrue(
            AvatarFrameType.PURPLE_WINGED.isFrameUnlocked(listOf("PURPLE_WINGED"), level = 1)
        )
        // Старый ID рамки в списке купленных тоже считается владением.
        assertTrue(
            AvatarFrameType.NEON_TECH.isFrameUnlocked(listOf("NEON"), level = 1)
        )
    }

    @Test
    fun `achievementFrameIds returns frames earned by claimed achievements`() {
        assertEquals(
            setOf("ROYAL_CROWN"),
            achievementFrameIds(setOf("Бог Гардероба"))
        )
        assertEquals(
            setOf("GREEN_VINES", "PURPLE_WINGED"),
            achievementFrameIds(setOf("Легенда Сервера", "Властелин Квадратных Метров"))
        )
        assertTrue(achievementFrameIds(emptySet()).isEmpty())
    }

    // ---------- Обратная совместимость ----------

    @Test
    fun `legacy frame ids resolve to new frames`() {
        assertEquals(AvatarFrameType.NEON_TECH, avatarFrameTypeOf("NEON"))
        assertEquals(AvatarFrameType.FIRE, avatarFrameTypeOf("FIRE"))
        assertEquals(AvatarFrameType.NATURE_WOOD, avatarFrameTypeOf("GUARDIAN"))
        assertEquals(AvatarFrameType.ROYAL_CROWN, avatarFrameTypeOf("ROYAL_GOLD"))
        assertEquals(AvatarFrameType.PURPLE_WINGED, avatarFrameTypeOf("STAR_LEGEND"))
        // Регистр не важен.
        assertEquals(AvatarFrameType.NEON_TECH, avatarFrameTypeOf("neon"))
    }

    @Test
    fun `unknown and blank frame ids fall back to NONE`() {
        assertEquals(AvatarFrameType.NONE, avatarFrameTypeOf(null))
        assertEquals(AvatarFrameType.NONE, avatarFrameTypeOf(""))
        assertEquals(AvatarFrameType.NONE, avatarFrameTypeOf("SOMETHING_ELSE"))
    }

    @Test
    fun `migration rewrites legacy ids and keeps the selected frame available`() {
        val migrated = migrateFrameIds(listOf("NEON", "GUARDIAN"), selectedFrameId = "STAR_LEGEND")
        assertTrue("NONE" in migrated)
        assertTrue("NEON_TECH" in migrated)
        assertTrue("NATURE_WOOD" in migrated)
        // Выбранная старая рамка остаётся доступной, иначе она бы «потерялась».
        assertTrue("PURPLE_WINGED" in migrated)
        assertEquals("PURPLE_WINGED", migrateFrameId("STAR_LEGEND"))
    }

    // ---------- Геометрия и ассеты ----------

    @Test
    fun `NONE has no artwork`() {
        assertNull(AvatarFrameType.NONE.cardFrameSpec())
    }

    @Test
    fun `every raster frame has artwork thumbnail and a window inside the image`() {
        val specs = AvatarFrameType.entries
            .filter { it != AvatarFrameType.NONE }
            .map { type ->
                val spec = type.cardFrameSpec()
                assertNotNull("$type: нет описания рамки", spec)
                spec!!
            }
        assertEquals(8, specs.size)
        assertEquals(
            "Полноразмерные рамки не должны повторяться",
            specs.size,
            specs.map { it.artworkRes }.toSet().size
        )
        assertEquals(
            "Превью рамок не должны повторяться",
            specs.size,
            specs.map { it.thumbRes }.toSet().size
        )
        specs.forEach { spec ->
            assertTrue("aspectRatio вне диапазона", spec.aspectRatio in 1.3f..1.7f)
            assertTrue("окно выходит влево", spec.window.left >= 0f)
            assertTrue("окно выходит вверх", spec.window.top >= 0f)
            assertTrue("окно выходит вправо", spec.window.left + spec.window.width <= 1.0f)
            assertTrue("окно выходит вниз", spec.window.top + spec.window.height <= 1.0f)
            assertTrue("окно слишком узкое", spec.window.width in 0.5f..0.9f)
            assertTrue("окно слишком низкое", spec.window.height in 0.45f..0.8f)
        }
    }

    @Test
    fun `the narrowest window still fits the compact balance card`() {
        // Самое узкое окно (royal_crown) при ширине карточки 371 dp:
        // 256×131 dp — под этот размер и свёрстана компактная карточка.
        var minWidth = Float.MAX_VALUE
        var minHeight = Float.MAX_VALUE
        AvatarFrameType.entries.forEach { type ->
            val spec = type.cardFrameSpec() ?: return@forEach
            val frameWidth = 371f
            val frameHeight = frameWidth / spec.aspectRatio
            minWidth = minOf(minWidth, frameWidth * spec.window.width)
            minHeight = minOf(minHeight, frameHeight * spec.window.height)
        }
        assertTrue("minWidth = $minWidth", minWidth >= 250f)
        assertTrue("minHeight = $minHeight", minHeight >= 128f)
    }
}
