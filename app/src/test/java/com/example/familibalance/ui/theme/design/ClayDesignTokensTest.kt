package com.example.familibalance.ui.theme.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Инварианты дизайн-токенов.
 *
 * Токены существуют ровно для того, чтобы правила дизайна были
 * проверяемыми, а не «на глаз»: свет всегда сверху-слева, глина всегда
 * темнее блика, свечение никогда не выходит за лимит, а пружины — валидные.
 * Если кто-то поправит число, тест объяснит, какое правило сломано.
 */
class ClayDesignTokensTest {

    // ---------- Свет ----------

    @Test
    fun `light always comes from upper left`() {
        assertTrue("свет должен быть слева", ClayLighting.BIAS_X > 0f)
        assertTrue("свет должен быть сверху", ClayLighting.BIAS_Y > 0f)
    }

    @Test
    fun `gradient stops are ascending and anchored at zero`() {
        val stops = ClayLighting.GRADIENT_STOPS
        assertEquals(0f, stops.first(), 0.0001f)
        assertEquals(1f, stops.last(), 0.0001f)
        stops.toList().zipWithNext().forEach { (a, b) ->
            assertTrue("стопы должны возрастать: $a -> $b", b > a)
        }
    }

    @Test
    fun `accent rim is subtle and never acts as neon`() {
        assertTrue(ClayLighting.RIM_ACCENT_ALPHA <= 0.2f)
        assertTrue(ClayLighting.RIM_ACCENT_WIDTH <= 2.5f)
        // Ключевой rim и акцентный стоят с противоположных сторон.
        assertTrue(ClayLighting.RIM_ACCENT_START_ANGLE < ClayLighting.RIM_KEY_START_ANGLE)
    }

    @Test
    fun `occlusion stays a soft contact shadow`() {
        assertTrue(ClayLighting.AO_ALPHA in 0.1f..0.3f)
        assertTrue(ClayLighting.AO_RADIUS_FACTOR in 0.3f..0.8f)
    }

    // ---------- Материалы ----------

    @Test
    fun `clay materials keep the shadow at least as strong as the highlight`() {
        assertTrue("базовый мех", ClayMaterials.BASE.isClay)
        assertTrue("светлая шерсть", ClayMaterials.LIGHT.isClay)
    }

    @Test
    fun `metal and gold are the glossy exceptions`() {
        // У металла и золота блик жёстче тени — иначе они выглядят как пластилин.
        assertFalse("металл", ClayMaterials.METAL.isClay)
        assertFalse("золото", ClayMaterials.GOLD.isClay)
    }

    @Test
    fun `materials keep amounts within physically plausible range`() {
        listOf(
            ClayMaterials.BASE,
            ClayMaterials.LIGHT,
            ClayMaterials.METAL,
            ClayMaterials.GOLD
        ).forEach { spec ->
            assertTrue(spec.lightAmount in 0f..0.5f)
            assertTrue(spec.darkAmount in 0f..0.5f)
        }
    }

    // ---------- Геометрия ----------

    @Test
    fun `face strokes are half of the contour and never below the minimum`() {
        assertEquals(ClayGeometry.OUTLINE_STROKE / 2f, ClayGeometry.THIN_FACE, 0.0001f)
        assertTrue(ClayGeometry.MIN_STROKE > 0f)
        assertTrue(ClayGeometry.MIN_STROKE < ClayGeometry.THIN_FACE)
    }

    @Test
    fun `head never touches the cloud backdrop`() {
        assertTrue(ClayGeometry.HEAD_CLOUD_GAP >= 4f)
    }

    // ---------- Свечение и затемнение ----------

    @Test
    fun `glow tokens respect the no-acid-halo rule`() {
        assertTrue("alpha <= 0.42", GlowTokens.MAX_ALPHA <= 0.42f)
        assertTrue("radius <= 12 dp", GlowTokens.MAX_RADIUS <= 12.dp)
        assertTrue("чип — мягкая заливка", GlowTokens.CHIP_FILL_ALPHA < 0.2f)
        assertTrue(GlowTokens.BADGE_RADIUS < GlowTokens.CARD_RADIUS)
    }

    @Test
    fun `scrim is tinted by the theme instead of pure black`() {
        assertTrue(ScrimTokens.BASE != Color.Black)
        assertEquals(0.62f, ScrimTokens.ALPHA, 0.0001f)
        // Готовый цвет — именно затемнение, а не сплошная плашка.
        // Допуск 1/255: Color хранит альфу 8-битной, поэтому 0.62 → 0.6196.
        assertEquals(ScrimTokens.ALPHA, ScrimTokens.color.alpha, 0.005f)
        assertEquals(ScrimTokens.BASE.red, ScrimTokens.color.red, 0.0001f)
    }

    // ---------- Движение ----------

    @Test
    fun `every duration is positive and short enough for a child UI`() {
        val durations = listOf(
            MotionTokens.THEME_COLOR_MS,
            MotionTokens.THEME_ACCENT_MS,
            MotionTokens.PATTERN_FADE_MS,
            MotionTokens.RIPPLE_MS,
            MotionTokens.MASCOT_FADE_MS,
            MotionTokens.SHIMMER_MS,
            MotionTokens.SCRIM_MS,
            MotionTokens.EXIT_MS,
            MotionTokens.STAGGER_MS,
            MotionTokens.SHAKE_MS,
            MotionTokens.BLINK_CLOSE_MS,
            MotionTokens.BLINK_OPEN_MS,
            MotionTokens.REDUCED_FADE_MS
        )
        durations.forEach { assertTrue("длительность $it мс вне разумного диапазона", it in 1..1000) }
    }

    @Test
    fun `background animations are slower than accent ones`() {
        assertTrue(MotionTokens.THEME_COLOR_MS > MotionTokens.THEME_ACCENT_MS)
        assertTrue(MotionTokens.PATTERN_FADE_MS > MotionTokens.THEME_COLOR_MS)
    }

    @Test
    fun `exit is faster than enter`() {
        assertTrue(MotionTokens.EXIT_MS < MotionTokens.SCRIM_MS)
    }

    @Test
    fun `springs are damped and stiff`() {
        listOf(
            MotionTokens.TAP,
            MotionTokens.SELECT,
            MotionTokens.BADGE,
            MotionTokens.MASCOT_SWAP,
            MotionTokens.PREVIEW_BADGE,
            MotionTokens.SHEET
        ).forEach { spec ->
            assertTrue("dampingRatio ${spec.dampingRatio} вне 0..1", spec.dampingRatio in 0f..1f)
            assertTrue("stiffness ${spec.stiffness} должна быть > 0", spec.stiffness > 0f)
        }
    }

    @Test
    fun `selection overshoot stays modest`() {
        // Подъём выбранной карточки не должен ломать геометрию сетки 3×3.
        assertTrue(MotionTokens.SELECTED_SCALE in 1.0f..1.08f)
        assertTrue(MotionTokens.RIPPLE_SCALE_TO > MotionTokens.RIPPLE_SCALE_FROM)
    }

    @Test
    fun `locked cards press more gently than unlocked ones`() {
        assertTrue(MotionTokens.TAP_SCALE_LOCKED > MotionTokens.TAP_SCALE)
    }
}
