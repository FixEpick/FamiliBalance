package com.example.familibalance.ui.theme.avatar

import com.example.familibalance.R
import com.example.familibalance.ui.theme.CloudAvatarType
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit-тесты растровых аватаров: маппинг «персонаж → картинка»,
 * коэффициенты подгонки и переключатель растровой/векторной отрисовки.
 */
class RasterAvatarsTest {

    // ---------- Маппинг на файлы ----------

    @Test
    fun `every character has its own artwork resource`() {
        val resIds = CloudAvatarType.entries.map { it.artworkRes() }
        assertTrue("У каждого персонажа должна быть картинка", resIds.all { it != 0 })
        assertEquals(
            "Один и тот же файл не должен достаться двум персонажам",
            CloudAvatarType.entries.size,
            resIds.toSet().size
        )
    }

    @Test
    fun `artwork resources match the character ids`() {
        assertEquals(R.drawable.avatar_cat, CloudAvatarType.CAT.artworkRes())
        assertEquals(R.drawable.avatar_panda, CloudAvatarType.PANDA.artworkRes())
        assertEquals(R.drawable.avatar_alien, CloudAvatarType.ALIEN.artworkRes())
        assertEquals(R.drawable.avatar_unicorn, CloudAvatarType.UNICORN.artworkRes())
        assertEquals(R.drawable.avatar_robot, CloudAvatarType.ROBOT.artworkRes())
        assertEquals(R.drawable.avatar_ninja, CloudAvatarType.NINJA.artworkRes())
        assertEquals(R.drawable.avatar_pirate, CloudAvatarType.PIRATE.artworkRes())
        assertEquals(R.drawable.avatar_astronaut, CloudAvatarType.ASTRONAUT.artworkRes())
        assertEquals(R.drawable.avatar_dragon, CloudAvatarType.DRAGON.artworkRes())
    }

    // ---------- Подгонка под контейнер ----------

    @Test
    fun `raster fit keeps every character inside the container`() {
        CloudAvatarType.entries.forEach { type ->
            val fit = type.rasterFit()
            assertTrue("$type: высота вне разумного диапазона", fit.heightFraction in 0.6f..1f)
            assertTrue("$type: сдвиг по X вне диапазона", abs(fit.offsetX) <= 0.1f)
            assertTrue("$type: сдвиг по Y вне диапазона", abs(fit.offsetY) <= 0.1f)
        }
    }

    @Test
    fun `wide characters are made shorter than narrow ones`() {
        // «Ниндзя» и «дракон» сильно шире остальных, поэтому по высоте они меньше —
        // иначе в сетке 3×3 они визуально перевешивали бы соседей.
        val alien = CloudAvatarType.ALIEN.rasterFit().heightFraction
        assertTrue(CloudAvatarType.NINJA.rasterFit().heightFraction < alien)
        assertTrue(CloudAvatarType.DRAGON.rasterFit().heightFraction < alien)
    }

    // ---------- Переключатель отрисовки ----------

    @Test
    fun `raster artwork is the active mode by default`() {
        assertTrue(AvatarArtwork.usesRaster)
        assertEquals(AvatarArtworkMode.RASTER, AvatarArtwork.mode)
    }

    @Test
    fun `vector mode stays available for rollback`() {
        // Оба режима перечисления должны остаться: старая отрисовка не удаляется.
        assertEquals(
            setOf(AvatarArtworkMode.VECTOR, AvatarArtworkMode.RASTER),
            AvatarArtworkMode.entries.toSet()
        )
    }

    // ---------- Настроение без мимики ----------

    @Test
    fun `neutral and locked characters are never transformed`() {
        listOf(ClayAvatarExpression.NEUTRAL, ClayAvatarExpression.LOCKED).forEach { expression ->
            val emotion = RasterAvatarEmotion.of(expression)
            assertEquals(1f, emotion.scale, 0f)
            assertEquals(0f, emotion.tiltDegrees, 0f)
        }
    }

    @Test
    fun `happy and excited characters are lifted more as emotion grows`() {
        val happy = RasterAvatarEmotion.of(ClayAvatarExpression.HAPPY)
        val excited = RasterAvatarEmotion.of(ClayAvatarExpression.EXCITED)
        assertTrue(happy.scale > 1f)
        assertTrue(excited.scale > happy.scale)
        // Наклон есть, но небольшой: персонаж не должен «вываливаться» из контейнера.
        assertTrue(abs(happy.tiltDegrees) <= 5f)
        assertTrue(abs(excited.tiltDegrees) <= 5f)
    }
}
