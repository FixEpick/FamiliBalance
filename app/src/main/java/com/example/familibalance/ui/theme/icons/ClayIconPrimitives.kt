package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.familibalance.ui.theme.avatar.ClayShade
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawGloss
import com.example.familibalance.ui.theme.avatar.lightenColor
import com.example.familibalance.ui.theme.design.ClayGeometry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Общие «глиняные» примитивы для иконок разделов.
 *
 * Всё рисуется в сетке 100×100 (как персонажи в `ClayAvatar3D.kt`),
 * поэтому одна и та же геометрия масштабируется и на 16 dp, и на 76 dp.
 * Базовые формы (`drawClayRoundRect`, `drawClaySphere`, `drawGloss`)
 * переиспользуются из пакета `ui.theme.avatar` — иконки и аватары
 * обязаны иметь одинаковый контур, блик и направление света.
 */

/**
 * «Глиняная» плашка под иконку.
 *
 * Раньше это был плоский `background(accent.copy(alpha = 0.18f))`:
 * на объёмной карточке такая плашка выглядела дыркой. Теперь это
 * приподнятая плитка с фаской — тот же материал, что у рамок аватара.
 */
internal fun DrawScope.drawClayPlate(
    shade: ClayShade,
    outline: Color,
    insetFraction: Float = 0.03f,
) {
    val inset = size.minDimension * insetFraction
    drawClayRoundRect(
        topLeft = Offset(inset, inset),
        size = Size(size.width - (inset * 2f), size.height - (inset * 2f)),
        cornerRadius = size.minDimension * 0.30f,
        shade = shade,
        outline = outline,
        strokeWidth = (inset * 0.8f).coerceAtLeast(ClayGeometry.MIN_STROKE),
        bevel = true
    )
}

/**
 * Капсула (древко флага, стрелки, ленты текста): прямоугольник
 * со скруглением в половину высоты — то есть «толстая линия» из глины.
 */
internal fun DrawScope.drawClayCapsule(
    topLeft: Offset,
    size: Size,
    shade: ClayShade,
    outline: Color = Color.Transparent,
    strokeWidth: Float = 0f,
    bevel: Boolean = false
) {
    drawClayRoundRect(
        topLeft = topLeft,
        size = size,
        cornerRadius = size.minDimension / 2f,
        shade = shade,
        outline = outline,
        strokeWidth = strokeWidth,
        bevel = bevel
    )
}

/**
 * Объёмная звезда (медаль, награды).
 *
 * [rotationDegrees] = -90° ставит один луч строго вверх — так звезда
 * читается как «награда», а не как «шестерёнка».
 */
internal fun DrawScope.drawClayStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    shade: ClayShade,
    outline: Color,
    strokeWidth: Float = ClayGeometry.OUTLINE_STROKE,
    points: Int = 5,
    rotationDegrees: Float = -90f,
    rimLight: Boolean = true
) {
    if (points < 3 || outerRadius <= 0f) return
    val path = Path()
    val total = points * 2
    for (index in 0 until total) {
        val radius = if (index % 2 == 0) outerRadius else innerRadius
        val angle = (rotationDegrees + index * (360f / total)) * PI / 180.0
        val x = center.x + (radius * cos(angle)).toFloat()
        val y = center.y + (radius * sin(angle)).toFloat()
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        brush = Brush.linearGradient(
            colors = listOf(shade.light, shade.base, shade.dark),
            start = Offset(center.x - outerRadius * 0.75f, center.y - outerRadius * 0.85f),
            end = Offset(center.x + outerRadius * 0.85f, center.y + outerRadius * 0.9f)
        ),
        path = path
    )
    if (rimLight) {
        drawGloss(
            center = Offset(center.x - outerRadius * 0.2f, center.y - outerRadius * 0.3f),
            radiusX = outerRadius * 0.42f,
            radiusY = outerRadius * 0.3f,
            alpha = 0.42f
        )
    }
    drawPath(path, outline, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
}

/**
 * Объёмное кольцо (ободок медали, корпус часов, оправа).
 *
 * Светлая дуга сверху-слева + тёмная снизу-справа дают тот же
 * «металлический» профиль, что у ободков рамок аватара.
 */
internal fun DrawScope.drawClayRing(
    center: Offset,
    radius: Float,
    thickness: Float,
    shade: ClayShade,
    outline: Color = Color.Transparent
) {
    if (radius <= 0f || thickness <= 0f) return
    val topLeft = Offset(center.x - radius, center.y - radius)
    val ringSize = Size(radius * 2f, radius * 2f)
    if (outline != Color.Transparent) {
        drawCircle(
            color = outline,
            radius = radius,
            center = center,
            style = Stroke(width = thickness + 1.2f)
        )
    }
    drawCircle(color = shade.base, radius = radius, center = center, style = Stroke(thickness))
    drawArc(
        color = shade.dark.copy(alpha = 0.55f),
        startAngle = -20f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = topLeft,
        size = ringSize,
        style = Stroke(width = thickness * 0.8f, cap = StrokeCap.Round)
    )
    drawArc(
        color = shade.light,
        startAngle = 150f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = topLeft,
        size = ringSize,
        style = Stroke(width = thickness * 0.7f, cap = StrokeCap.Round)
    )
}

/**
 * Объёмная галочка: «толстый штрих» со тенью снизу-справа.
 *
 * Тень рисуется отдельной более широкой линией со сдвигом — так
 * галочка получает толщину, оставаясь одинаково читаемой на 16 dp.
 */
internal fun DrawScope.drawClayCheckMark(
    start: Offset,
    corner: Offset,
    end: Offset,
    shade: ClayShade,
    outline: Color = Color.Transparent,
    thickness: Float = 12f
) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        lineTo(corner.x, corner.y)
        lineTo(end.x, end.y)
    }
    // Контур рисуем первым и самым широким: следующий слой «тела»
    // должен лежать поверх него, иначе обводка съест объём.
    if (outline != Color.Transparent) {
        drawPath(
            path = path,
            color = outline,
            style = Stroke(width = thickness + 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    // Тень-подложка: сдвиг вниз-вправо (свет всегда сверху-слева).
    val shadow = Path().apply {
        moveTo(start.x + thickness * 0.14f, start.y + thickness * 0.16f)
        lineTo(corner.x + thickness * 0.14f, corner.y + thickness * 0.16f)
        lineTo(end.x + thickness * 0.14f, end.y + thickness * 0.16f)
    }
    drawPath(
        path = shadow,
        color = shade.dark,
        style = Stroke(width = thickness, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = shade.base,
        style = Stroke(width = thickness * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Верхний блик — узкая линия по светлой стороне штриха.
    val highlight = Path().apply {
        moveTo(start.x - thickness * 0.10f, start.y - thickness * 0.12f)
        lineTo(corner.x - thickness * 0.10f, corner.y - thickness * 0.12f)
        lineTo(end.x - thickness * 0.10f, end.y - thickness * 0.12f)
    }
    drawPath(
        path = highlight,
        color = lightenColor(shade.base, 0.45f).copy(alpha = 0.75f),
        style = Stroke(width = thickness * 0.34f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/** Объёмная монета: диск, ободок и (опционально) внутреннее кольцо. */
internal fun DrawScope.drawClayCoin(
    center: Offset,
    radius: Float,
    shade: ClayShade,
    outline: Color,
    strokeWidth: Float = ClayGeometry.OUTLINE_STROKE,
    showInnerRing: Boolean = true
) {
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(shade.light, shade.base, shade.dark),
            start = Offset(center.x - radius * 0.8f, center.y - radius * 0.9f),
            end = Offset(center.x + radius * 0.8f, center.y + radius * 0.9f)
        ),
        radius = radius,
        center = center
    )
    drawCircle(outline, radius, center, style = Stroke(width = strokeWidth))
    if (showInnerRing) {
        drawCircle(
            color = shade.dark.copy(alpha = 0.55f),
            radius = radius * 0.62f,
            center = center,
            style = Stroke(width = radius * 0.12f)
        )
    }
    drawGloss(
        center = Offset(center.x - radius * 0.3f, center.y - radius * 0.36f),
        radiusX = radius * 0.42f,
        radiusY = radius * 0.3f,
        alpha = 0.6f
    )
}
