package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint

/** Насыщенность закрытого аватара: узнаваемый силуэт, но «выключенный» цвет. */
const val LOCKED_SATURATION = 0.45f

/** Приглушение яркости закрытого аватара. */
const val LOCKED_BRIGHTNESS = 0.85f

/**
 * Обесцвечивание и приглушение готовой картинки маскота.
 *
 * Нужно состоянию `LOCKED` в сетке магазина: перерисовывать палитру
 * каждого из 9 персонажей ради «серой» версии — это 9 копий логики,
 * которые разъедутся при первой же правке. Поэтому обесцвечиваем
 * результат целиком одним цветовым фильтром.
 *
 * Матрица — стандартная desaturation-матрица Rec.601 (те же веса,
 * что в [perceivedLuminance]) с дополнительным множителем яркости.
 */
fun Modifier.clayMuted(
    enabled: Boolean,
    saturation: Float = LOCKED_SATURATION,
    brightness: Float = LOCKED_BRIGHTNESS
): Modifier {
    if (!enabled) return this
    return this.drawWithContent {
        val paint = Paint().apply {
            colorFilter = ColorFilter.colorMatrix(clayMutedMatrix(saturation, brightness))
        }
        val bounds = Rect(Offset.Zero, size)
        drawContext.canvas.saveLayer(bounds, paint)
        drawContent()
        drawContext.canvas.restore()
    }
}

/**
 * Матрица «серости»: сначала гасим насыщенность до [saturation],
 * затем умножаем каналы на [brightness].
 *
 * Чистая функция — покрыта юнит-тестом (`ClayMutedTest`), в том числе
 * проверкой, что при `saturation = 1` и `brightness = 1` картинка
 * не меняется (единичная матрица).
 */
fun clayMutedMatrix(saturation: Float, brightness: Float): ColorMatrix {
    val sat = saturation.coerceIn(0f, 1f)
    val k = brightness.coerceIn(0f, 2f)
    val inv = 1f - sat
    val r = 0.213f * inv
    val g = 0.715f * inv
    val b = 0.072f * inv
    return ColorMatrix(
        floatArrayOf(
            (r + sat) * k, g * k, b * k, 0f, 0f,
            r * k, (g + sat) * k, b * k, 0f, 0f,
            r * k, g * k, (b + sat) * k, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}
