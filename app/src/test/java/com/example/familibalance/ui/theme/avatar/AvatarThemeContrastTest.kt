package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.graphics.Color
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Контраст аватара на всех темах приложения.
 *
 * Раньше контур и подложка были константами, и на части тем маскот
 * «пропадал»: тёмный контур на тёмной карточке плюс почти прозрачное
 * облако. Теперь цвета считаются от темы, а инварианты проверяются
 * здесь — перебор всех тем вместо разглядывания скриншотов.
 */
class AvatarThemeContrastTest {

    @Test
    fun `every theme keeps the avatar readable`() {
        AllAppThemes.forEach { theme ->
            val backdrop = avatarCloudBackdrop(theme)
            val outline = avatarOutlineColor(theme)

            assertTrue(
                "тема ${theme.id}: облако-подложка не отделяется от карточки " +
                    "(контраст ${contrastRatio(backdrop, theme.cardBackground)})",
                contrastRatio(backdrop, theme.cardBackground) >= AVATAR_BACKDROP_MIN_CONTRAST
            )
            assertTrue(
                "тема ${theme.id}: контур сливается с подложкой " +
                    "(контраст ${contrastRatio(outline, backdrop)})",
                contrastRatio(outline, backdrop) >= AVATAR_OUTLINE_MIN_CONTRAST
            )
            assertTrue(
                "тема ${theme.id}: инвариант isAvatarReadableOnTheme нарушен",
                isAvatarReadableOnTheme(theme)
            )
        }
    }

    @Test
    fun `cloud backdrop is opaque on every theme`() {
        // Полупрозрачные карточки (GALAXY_SUNSET, GOLDEN_DRAGON) не должны
        // делать облако «прозрачным»: иначе контраст зависит от содержимого.
        AllAppThemes.forEach { theme ->
            assertEquals(
                "тема ${theme.id}: подложка должна быть плотной",
                1f,
                avatarCloudBackdrop(theme).alpha,
                0.0001f
            )
        }
    }

    @Test
    fun `halo is used only on dark themes`() {
        AllAppThemes.forEach { theme ->
            val halo = avatarCloudHaloAlpha(theme)
            if (theme.isDark) {
                assertTrue("тёмная тема ${theme.id} без ореола", halo > 0f)
            } else {
                assertEquals("светлой теме ${theme.id} ореол не нужен", 0f, halo, 0.0001f)
            }
        }
    }

    // ---------- ensureContrast ----------

    @Test
    fun `ensureContrast keeps colour when ratio is already enough`() {
        val color = Color(0xFF336699)
        assertEquals(color, ensureContrast(color, Color.White, minRatio = 1.1f))
    }

    @Test
    fun `ensureContrast moves colour away from background until ratio is reached`() {
        val almostSame = Color(0xFF131B33)
        val background = Color(0xFF101828)
        val result = ensureContrast(almostSame, background, minRatio = 2f)
        assertTrue(
            "контраст должен вырасти до 2, получили ${contrastRatio(result, background)}",
            contrastRatio(result, background) >= 2f
        )
    }

    @Test
    fun `ensureContrast darkens on light backgrounds`() {
        val result = ensureContrast(Color(0xFFF7FBFF), Color.White, minRatio = 1.5f)
        assertTrue(
            "на белом фоне цвет должен уходить в тень",
            result.luminanceSafe() < Color.White.luminanceSafe()
        )
    }

    private fun Color.luminanceSafe(): Float = 0.299f * red + 0.587f * green + 0.114f * blue
}
