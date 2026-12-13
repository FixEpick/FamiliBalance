package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.familibalance.ui.theme.design.ClayLighting
import kotlin.math.max

/**
 * Блики, тени, свечения и фактура «глиняных» аватаров.
 *
 * Вынесено из `ClayAvatar3D.kt`, чтобы файл форм не превышал лимит
 * 300–400 строк (см. `AGENTS.md` §3) и чтобы эффекты можно было
 * править, не задевая геометрию персонажей.
 *
 * Источник света всегда сверху-слева (см. [ClayLighting]) — здесь
 * только реализация, числовые параметры берутся из токенов.
 */

/** Глянцевый блик: белый радиальный «пятак», тающий к краю эллипса. */
internal fun DrawScope.drawGloss(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    alpha: Float = 0.72f
) {
    val a = alpha.coerceIn(0f, 1f)
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = a),
                0.55f to Color.White.copy(alpha = a * 0.45f),
                1.0f to Color.Transparent
            ),
            center = center,
            radius = max(radiusX, radiusY) * 1.1f
        ),
        topLeft = Offset(center.x - radiusX, center.y - radiusY),
        size = Size(radiusX * 2f, radiusY * 2f)
    )
}

/** Двойной «catchlight» в глазу: большой блик + маленькая искра. */
internal fun DrawScope.drawCatchlight(center: Offset, radius: Float, boost: Float = 1f) {
    drawCircle(Color.White.copy(alpha = (0.92f * boost).coerceIn(0f, 1f)), radius, center)
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.45f,
        center = Offset(center.x + radius * 0.85f, center.y + radius * 0.85f)
    )
}

/** Мягкая контактная тень под формой — «приплюснутость» глины. */
internal fun DrawScope.drawContactShadow(center: Offset, radius: Float, alpha: Float = 0.18f) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = alpha), Color.Transparent),
            center = Offset(center.x, center.y + radius * 0.9f),
            radius = radius * 1.1f
        ),
        topLeft = Offset(center.x - radius * 0.95f, center.y + radius * 0.72f),
        size = Size(radius * 1.9f, radius * 0.36f)
    )
}

/**
 * Контактное затенение (ambient occlusion) на стыке деталей.
 *
 * Без него уши, лапы, рога и края визора выглядят «наклеенными»:
 * деталь есть, а тени под ней нет. Рисуется **поверх** дочернего
 * элемента — то есть уже после того, как нарисованы и голова, и ухо.
 *
 * Тень смещается в сторону от источника света ([ClayLighting.AO_OFFSET_FACTOR]),
 * поэтому пятно всегда «сползает» вниз-вправо, как у настоящей глины.
 *
 * @param contact точка соприкосновения детали с родительской формой
 * @param radius радиус меньшего из соприкасающихся элементов
 */
internal fun DrawScope.drawClayOcclusion(
    contact: Offset,
    radius: Float,
    alpha: Float = ClayLighting.AO_ALPHA
) {
    val r = radius * ClayLighting.AO_RADIUS_FACTOR
    if (r <= 0f || alpha <= 0f) return
    val center = Offset(
        contact.x + radius * ClayLighting.AO_OFFSET_FACTOR,
        contact.y + radius * ClayLighting.AO_OFFSET_FACTOR
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = r
        ),
        radius = r,
        center = center
    )
}

/**
 * Цветной отсвет темы по правому краю головы.
 *
 * Единственный «неон» у маскота: тонкая дуга акцентом темы отделяет
 * силуэт от тёмной карточки. Дешевле любого blur-слоя, потому что
 * это обычный `drawArc` с прозрачностью [ClayLighting.RIM_ACCENT_ALPHA].
 */
internal fun DrawScope.drawAccentRim(
    center: Offset,
    radius: Float,
    style: ClayAvatarStyle,
    color: Color = style.accent
) {
    if (color.alpha <= 0f) return
    drawArc(
        color = color.copy(alpha = ClayLighting.RIM_ACCENT_ALPHA * color.alpha),
        startAngle = ClayLighting.RIM_ACCENT_START_ANGLE,
        sweepAngle = ClayLighting.RIM_ACCENT_SWEEP_ANGLE,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.94f),
        size = Size(radius * 1.88f, radius * 1.88f),
        style = Stroke(ClayLighting.RIM_ACCENT_WIDTH, cap = StrokeCap.Round)
    )
}

/** Свечение вокруг лампы/диода (робот, антенна пришельца). */
internal fun DrawScope.drawGlow(center: Offset, radius: Float, color: Color, alpha: Float = 0.5f) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

/**
 * Диагональный блик на стекле (визор робота, шлем космонавта):
 * полоса отражающегося света поверх тёмного стекла.
 */
internal fun DrawScope.drawGlassStreak(
    center: Offset,
    width: Float,
    height: Float,
    angle: Float = -18f,
    alpha: Float = 0.42f
) {
    rotate(angle, center) {
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = alpha), Color.Transparent)
            ),
            topLeft = Offset(center.x - width / 2f, center.y - height * 0.30f),
            size = Size(width, height * 0.30f),
            cornerRadius = CornerRadius(height * 0.15f)
        )
    }
}

/**
 * Мягкие складки ткани на повязке/бандане.
 *
 * Рисуются только при [ClayAvatarStyle.showTactileDetails] (от 76 dp):
 * на мелкой иконке три полупрозрачные дуги превратились бы в грязь.
 */
internal fun DrawScope.drawFabricFolds(
    topLeft: Offset,
    size: Size,
    style: ClayAvatarStyle,
    folds: Int = 3,
    alpha: Float = 0.18f
) {
    if (!style.showTactileDetails) return
    for (i in 1..folds) {
        val t = i / (folds + 1f)
        val y = topLeft.y + size.height * (0.28f + t * 0.55f)
        val path = Path().apply {
            moveTo(topLeft.x + size.width * 0.12f, y)
            quadraticTo(
                topLeft.x + size.width * 0.5f,
                y - size.height * 0.22f,
                topLeft.x + size.width * 0.88f,
                y
            )
        }
        drawPath(
            path = path,
            color = Color.White.copy(alpha = alpha),
            style = Stroke(size.height * 0.09f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Отражение окружения в стекле: дуга по верхней кромке купола или визора.
 * Тоже только для крупных размеров — на мелких дуга сливается с бликом.
 */
internal fun DrawScope.drawGlassReflection(
    center: Offset,
    radius: Float,
    style: ClayAvatarStyle,
    startAngle: Float = 200f,
    sweepAngle: Float = 80f,
    thickness: Float = 1.6f,
    alpha: Float = 0.32f
) {
    if (!style.showTactileDetails) return
    drawArc(
        color = Color.White.copy(alpha = alpha),
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(thickness, cap = StrokeCap.Round)
    )
    // Маленькая «искра» отражения — стекло, а не пластик.
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.8f),
        radius = radius * 0.06f,
        center = Offset(center.x - radius * 0.55f, center.y - radius * 0.55f)
    )
}

/** Звёздочка-искра (единорог, космос): белый контур + мягкое свечение. */
internal fun DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    alpha: Float = 0.9f
) {
    drawGlow(center, radius * 1.8f, Color.White, alpha * 0.35f)
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.28f, center.y - radius * 0.28f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.28f, center.y + radius * 0.28f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.28f, center.y + radius * 0.28f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.28f, center.y - radius * 0.28f)
        close()
    }
    drawPath(path, Color.White.copy(alpha = alpha))
}
