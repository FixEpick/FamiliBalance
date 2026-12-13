package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.graphics.Color
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.contrastRatio
import com.example.familibalance.ui.theme.avatar.perceivedLuminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Инварианты «глиняных» иконок разделов.
 *
 * Проверяем не картинку, а правила, которые легко сломать незаметно:
 * 1. детализация растёт с размером и не выходит за границы 0..1;
 * 2. мелкие иконки не рисуют тонкие штрихи (иначе «каша» на 16 dp);
 * 3. на **всех** темах материал иконки читается на карточке, а контур
 *    отделяет её от заливки — та же проблема, из-за которой старый набор
 *    «исчезал» на светлых темах;
 * 4. два материала иконки (основной и акцентный) не слипаются по яркости,
 *    иначе дом, флаг и подарок превращаются в одно цветовое пятно;
 * 5. явный цвет-основа (цвет вкладки навигации) не подмешивает чужой
 *    акцент — иначе серый замок зеленел бы.
 */
class ClayIconStyleTest {

    @Test
    fun `detail grows with size and is clamped`() {
        assertTrue(clayIconDetail(16f) == 0f)
        assertTrue(clayIconDetail(24f) == 0f)
        assertTrue(clayIconDetail(76f) == 1f)
        assertTrue(clayIconDetail(200f) == 1f)

        // Монотонность: больше размер — не меньше детализация.
        val sizes = listOf(16f, 24f, 32f, 40f, 48f, 64f, 76f, 96f)
        sizes.zipWithNext().forEach { (small, large) ->
            assertTrue(
                "детализация должна расти: $small -> $large",
                clayIconDetail(large) >= clayIconDetail(small)
            )
        }
    }

    @Test
    fun `tiny icon hides fine details`() {
        val tiny = clayIconStyle(AllAppThemes.first(), sizeDp = 18f)
        assertTrue(tiny.showFineDetails.not())
        assertTrue(tiny.showTactileDetails.not())

        val large = clayIconStyle(AllAppThemes.first(), sizeDp = 76f)
        assertTrue(large.showFineDetails)
        assertTrue(large.showTactileDetails)
    }

    @Test
    fun `gloss grows as the icon shrinks`() {
        val tiny = clayIconStyle(AllAppThemes.first(), sizeDp = 16f).glossBoost
        val large = clayIconStyle(AllAppThemes.first(), sizeDp = 76f).glossBoost
        assertTrue("на мелком размере блик должен усиливаться", tiny > large)
    }

    @Test
    fun `thin scales the stroke width`() {
        val style = clayIconStyle(AllAppThemes.first(), sizeDp = 76f)
        assertTrue(style.thin(0.5f) < style.strokeWidth)
        assertTrue(style.thin(1f) == style.strokeWidth)
    }

    @Test
    fun `every theme keeps the icon readable on its card`() {
        AllAppThemes.forEach { theme ->
            val style = clayIconStyle(theme, sizeDp = 40f)
            assertTrue(
                "материал иконки должен контрастировать с карточкой (${theme.id})",
                contrastRatio(style.shade.base, theme.cardBackground) >= ICON_BASE_MIN_CONTRAST
            )
            assertTrue(
                "вторичный материал должен контрастировать с карточкой (${theme.id})",
                contrastRatio(style.accent.base, theme.cardBackground) >= ICON_BASE_MIN_CONTRAST
            )
            // Порог ниже, чем у плашки: контур выводится из фона темы
            // (`avatarOutlineColor`), поэтому на ярких акцентах («Галактический
            // закат») он получается средне-серым, а не чёрным. Задача контура —
            // отделить силуэт, а не дать максимальный контраст.
            assertTrue(
                "контур должен отделять иконку от заливки (${theme.id})",
                contrastRatio(style.outline, style.shade.base) >= 1.45f
            )
        }
    }

    @Test
    fun `main and accent materials do not merge in luminance`() {
        AllAppThemes.forEach { theme ->
            val style = clayIconStyle(theme, sizeDp = 40f)
            val delta = kotlin.math.abs(
                perceivedLuminance(style.accent.base) - perceivedLuminance(style.shade.base)
            )
            assertTrue(
                "два материала иконки слиплись по яркости (${theme.id}): $delta",
                delta >= 0.08f
            )
        }
    }

    @Test
    fun `clay shade keeps highlight above shadow`() {
        AllAppThemes.forEach { theme ->
            val shade = clayIconStyle(theme, sizeDp = 40f).shade
            assertTrue(
                "блик должен быть светлее тени (${theme.id})",
                perceivedLuminance(shade.light) > perceivedLuminance(shade.base)
            )
            assertTrue(
                "тень должна быть темнее основы (${theme.id})",
                perceivedLuminance(shade.dark) < perceivedLuminance(shade.base)
            )
        }
    }

    @Test
    fun `utility glyphs are drawn without gloss`() {
        // Стрелки, «глаз», «обновить», «язык» — органы управления в полях ввода:
        // блик на 16 dp мешает узнаваемости, поэтому у них showGloss = false.
        val utility = listOf(
            GameIconType.ArrowBack,
            GameIconType.ArrowForward,
            GameIconType.Eye,
            GameIconType.EyeOff,
            GameIconType.Refresh,
            GameIconType.Language,
            GameIconType.Warning,
            GameIconType.List
        )
        utility.forEach { type ->
            assertTrue("$type должен быть утилитарным глифом", type.isUtilityGlyph())
        }
        listOf(
            GameIconType.Rocket,
            GameIconType.Family,
            GameIconType.Trophy,
            GameIconType.Coin
        ).forEach { type ->
            assertTrue("$type — иллюстрация, а не глиф", !type.isUtilityGlyph())
        }
        assertTrue(CloudIconType.EYE.isUtilityGlyph())
        assertTrue(!CloudIconType.TROPHY.isUtilityGlyph())
    }

    @Test
    fun `explicit base color builds a monochrome family`() {
        val theme = AllAppThemes.first()
        val muted = Color(0xFF94A3B8)
        val style = clayIconStyle(theme, baseColor = muted, sizeDp = 24f)

        // Основа — ровно переданный цвет, акцент выведен из него же,
        // а не из акцента темы: приглушённый замок не должен «зеленеть».
        assertTrue(perceivedLuminance(style.shade.base) == perceivedLuminance(muted))
        assertTrue(perceivedLuminance(style.accent.base) > perceivedLuminance(style.shade.base))
    }
}
