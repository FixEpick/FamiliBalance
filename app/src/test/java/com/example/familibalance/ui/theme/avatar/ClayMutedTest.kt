package com.example.familibalance.ui.theme.avatar

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Матрица обесцвечивания закрытого аватара (`LOCKED`).
 *
 * Проверяем ровно те свойства, от которых зависит «выключенный» вид
 * карточки: при saturation = 1 и brightness = 1 картинка не меняется,
 * при saturation = 0 каналы становятся равными (серость), а альфа
 * остаётся нетронутой — иначе прозрачные края маскота «поплывут».
 */
class ClayMutedTest {

    @Test
    fun `identity parameters produce the identity matrix`() {
        val values = clayMutedMatrix(saturation = 1f, brightness = 1f).values
        val expected = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        assertArrayEquals(expected, values, 0.0001f)
    }

    @Test
    fun `full desaturation makes all colour rows equal`() {
        val values = clayMutedMatrix(saturation = 0f, brightness = 1f).values
        // R-, G- и B-строки совпадают: любой цвет превращается в серый.
        val redRow = values.sliceArray(0..2)
        val greenRow = values.sliceArray(5..7)
        val blueRow = values.sliceArray(10..12)
        assertArrayEquals(redRow, greenRow, 0.0001f)
        assertArrayEquals(redRow, blueRow, 0.0001f)
    }

    @Test
    fun `locked preset desaturates and dims`() {
        val values = clayMutedMatrix(LOCKED_SATURATION, LOCKED_BRIGHTNESS).values
        // Насыщенность неполная — строки различаются, но ближе друг к другу,
        // чем у исходного цвета; яркость даёт множитель < 1.
        assertTrue(LOCKED_SATURATION in 0f..1f)
        assertTrue(LOCKED_BRIGHTNESS < 1f)
        // Диагональ RGB меньше единицы: и обесцвечивание, и приглушение.
        assertTrue(values[0] < LOCKED_BRIGHTNESS)
        assertTrue(values[0] > 0f)
    }

    @Test
    fun `alpha channel is never touched`() {
        val values = clayMutedMatrix(saturation = 0.2f, brightness = 0.5f).values
        assertEquals(0f, values[15], 0.0001f)
        assertEquals(0f, values[16], 0.0001f)
        assertEquals(0f, values[17], 0.0001f)
        assertEquals(1f, values[18], 0.0001f)
        assertEquals(0f, values[19], 0.0001f)
    }

    @Test
    fun `parameters are clamped to safe range`() {
        val tooDark = clayMutedMatrix(saturation = 5f, brightness = -3f).values
        tooDark.forEach { assertTrue("значение $it вне допустимого", it in 0f..1f) }
    }
}
