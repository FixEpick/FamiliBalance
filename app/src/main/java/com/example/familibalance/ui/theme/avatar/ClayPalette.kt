package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.graphics.Color

/**
 * Чистая цветовая математика «глиняных» аватаров (claymorphism).
 *
 * Здесь нет ни Android-, ни Compose-рантайма: только immutable [Color],
 * поэтому функции покрываются обычными JVM unit-тестами
 * (см. `ClayPaletteTest`). Вся отрисовка опирается на эти тона:
 * источник света всегда сверху-слева, значит у каждого материала
 * есть блик ([ClayShade.light]), основной тон и тень ([ClayShade.dark]).
 */

/** Смешивает цвета: 0 — [from], 1 — [to]. Значение зажимается в диапазон 0..1. */
fun blendColor(from: Color, to: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
        alpha = from.alpha + (to.alpha - from.alpha) * t
    )
}

/** Подсветка: сдвиг тона к белому на [amount] (0..1). */
fun lightenColor(color: Color, amount: Float): Color = blendColor(color, Color.White, amount)

/** Затенение: сдвиг тона к чёрному на [amount] (0..1). */
fun darkenColor(color: Color, amount: Float): Color = blendColor(color, Color.Black, amount)

/**
 * Двунаправленный сдвиг тона: положительное [amount] подсвечивает,
 * отрицательное — затемняет. Удобно для быстрой правки одного канала.
 */
fun shadeColor(color: Color, amount: Float): Color =
    if (amount >= 0f) lightenColor(color, amount) else darkenColor(color, -amount)

/** Воспринимаемая яркость (Rec.601) — для проверки порядка тонов в тестах. */
fun perceivedLuminance(color: Color): Float =
    0.299f * color.red + 0.587f * color.green + 0.114f * color.blue

/**
 * Обесцвечивание: сдвиг к серому той же яркости.
 *
 * Нужно состоянию `LOCKED`: закрытый персонаж должен оставаться
 * узнаваемым (силуэт и черты на месте), но «выключенным» по цвету,
 * поэтому тень и блик сохраняют порядок, а насыщенность падает.
 *
 * [amount] = 0 — цвет не меняется, 1 — полностью серый.
 */
fun desaturate(color: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    if (t == 0f) return color
    val luminance = perceivedLuminance(color)
    return Color(
        red = color.red + (luminance - color.red) * t,
        green = color.green + (luminance - color.green) * t,
        blue = color.blue + (luminance - color.blue) * t,
        alpha = color.alpha
    )
}

/**
 * Масштаб яркости: [factor] < 1 приглушает, > 1 подсвечивает.
 * Каналы зажимаются в sRGB, альфа не трогается.
 */
fun withBrightness(color: Color, factor: Float): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha
)

/** Все три тона материала обесцвечиваются одинаково — глина остаётся глиной. */
fun ClayShade.desaturated(amount: Float): ClayShade = ClayShade(
    light = desaturate(light, amount),
    base = desaturate(base, amount),
    dark = desaturate(dark, amount)
)

/**
 * «Глиняный» материал: три тона одного цвета.
 *
 * [light] — блик (к источнику света сверху-слева), [base] — основной тон,
 * [dark] — тень терминатора и внутренние затемнения.
 */
data class ClayShade(
    val light: Color,
    val base: Color,
    val dark: Color
)

/**
 * Строит [ClayShade] из базового цвета.
 * Светлые оттенки нельзя «пересветить» — [lightAmount] намеренно меньше
 * [darkAmount], иначе глина выглядит как пластик.
 */
fun clayShade(
    base: Color,
    lightAmount: Float = 0.34f,
    darkAmount: Float = 0.40f
): ClayShade = ClayShade(
    light = lightenColor(base, lightAmount),
    base = base,
    dark = darkenColor(base, darkAmount)
)
