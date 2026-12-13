package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.familibalance.ui.theme.design.ClayGeometry

/**
 * Готовые «детали лиц» персонажей: лапки, глаза, улыбки, искры.
 *
 * Вынесено из `ClayAvatar3D.kt` (лимит 300–400 строк, `AGENTS.md` §3):
 * геометрия форм — в `ClayAvatar3D.kt`, эффекты — в `ClayEffects.kt`,
 * общие черты лица — здесь.
 */

/** Объёмная лапка: основание-овал + три пальчика с бликами. */
internal fun DrawScope.drawClayPaw(
    center: Offset,
    radius: Float,
    shade: ClayShade,
    style: ClayAvatarStyle
) {
    drawContactShadow(center, radius * 0.9f, alpha = 0.16f)
    drawClayEllipse(
        topLeft = Offset(center.x - radius, center.y - radius * 0.82f),
        size = Size(radius * 2f, radius * 1.7f),
        shade = shade,
        outline = style.outline,
        strokeWidth = style.thin(0.8f),
        rimLight = false
    )
    val toeRadius = radius * 0.34f
    listOf(-radius * 0.5f, 0f, radius * 0.5f).forEach { dx ->
        val toe = Offset(center.x + dx, center.y - radius * 0.78f)
        drawClaySphere(
            center = toe,
            radius = toeRadius,
            shade = shade,
            outline = style.outline,
            strokeWidth = style.thin(0.55f),
            rimLight = false
        )
        drawGloss(
            center = Offset(toe.x - toeRadius * 0.3f, toe.y - toeRadius * 0.35f),
            radiusX = toeRadius * 0.4f,
            radiusY = toeRadius * 0.3f,
            alpha = 0.5f * style.glossBoost
        )
    }
}

/**
 * Глаз-«дуга» для довольного лица (HAPPY).
 *
 * Общий приём для всех персонажей — и тех, что рисуют глаза через
 * [drawClayEyes], и тех, у которых глаза кастомные (панда, пришелец,
 * пират, робот): иначе улыбка есть, а радости в глазах нет.
 */
internal fun DrawScope.drawHappyEye(
    center: Offset,
    radius: Float,
    style: ClayAvatarStyle,
    tint: Color = style.outline
) {
    drawArc(
        color = tint,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 1.05f, center.y - radius * 0.9f),
        size = Size(radius * 2.1f, radius * 1.8f),
        style = Stroke(style.thin(0.85f), cap = StrokeCap.Round)
    )
}

/** Звёздочки восторга (EXCITED) у внешних уголков глаз. */
internal fun DrawScope.drawExcitedSparkles(
    style: ClayAvatarStyle,
    eyeY: Float,
    dx: Float,
    radius: Float
) {
    if (style.expression != ClayAvatarExpression.EXCITED) return
    drawSparkle(
        center = Offset(50f - dx - radius * 1.9f, eyeY - radius * 1.6f),
        radius = radius * 0.75f,
        alpha = 0.9f
    )
    drawSparkle(
        center = Offset(50f + dx + radius * 1.9f, eyeY - radius * 1.6f),
        radius = radius * 0.75f,
        alpha = 0.9f
    )
}

/**
 * Пара глаз с глянцевыми катчлайтами на симметричных позициях.
 *
 * `LOCKED` рисуется как `NEUTRAL`: закрытый персонаж не должен выглядеть
 * грустным, его «выключает» общая десатурация композиции.
 */
internal fun DrawScope.drawClayEyes(
    style: ClayAvatarStyle,
    centerY: Float = 54f,
    dx: Float = 9f,
    radius: Float = 3.6f,
    tint: Color = style.outline
) {
    val shade = clayShade(tint, lightAmount = 0.16f, darkAmount = 0.30f)
    listOf(50f - dx, 50f + dx).forEach { x ->
        if (style.expression == ClayAvatarExpression.HAPPY) {
            drawHappyEye(Offset(x, centerY), radius, style, tint)
        } else {
            drawClaySphere(
                center = Offset(x, centerY),
                radius = radius,
                shade = shade,
                outline = tint,
                strokeWidth = style.thin(0.5f),
                rimLight = false
            )
            drawCatchlight(
                center = Offset(x + radius * 0.3f, centerY - radius * 0.36f),
                radius = radius * 0.42f,
                boost = style.glossBoost * if (style.expression == ClayAvatarExpression.EXCITED) 1.15f else 1f
            )
        }
    }
    // Восторг: звёздочки-искры у внешних уголков глаз.
    drawExcitedSparkles(style, eyeY = centerY, dx = dx, radius = radius)
}

/** Улыбка/рот одной дугой — объём читается за счёт толщины линии. */
internal fun DrawScope.drawClaySmile(
    from: Offset,
    control: Offset,
    to: Offset,
    style: ClayAvatarStyle,
    scale: Float = 0.6f
) {
    // HAPPY расширяет улыбку: конечная точка и изгиб отодвигаются
    // от начала координат рта — геометрия персонажей не меняется.
    val widen = style.smileWiden
    val end = Offset(from.x + (to.x - from.x) * widen, from.y + (to.y - from.y) * widen)
    val curve = Offset(
        from.x + (control.x - from.x) * widen,
        from.y + (control.y - from.y) * widen
    )
    val width = style.thin(scale).coerceAtLeast(ClayGeometry.MIN_STROKE)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(curve.x, curve.y, end.x, end.y)
    }
    drawPath(path, style.outline, style = Stroke(width, cap = StrokeCap.Round))
}
