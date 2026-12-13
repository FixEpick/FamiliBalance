package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.drawCatchlight
import com.example.familibalance.ui.theme.avatar.drawClayCone
import com.example.familibalance.ui.theme.avatar.drawClayPath
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawClaySphere
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * «Глиняные» иконки-«метки»: настройки, магазин тем, честный кот,
 * замок, галочка, праздник.
 *
 * Это самые мелкие иконки набора (16–24 dp в бейджах и статусах),
 * поэтому у них самый простой силуэт: узнаваемая форма + контур,
 * а все штрихи включаются только через `style.showFineDetails`.
 */

/** Настройки: шестерёнка из восьми зубцов и тёмного отверстия. */
internal fun DrawScope.drawSettingsIcon(style: ClayIconStyle) {
    val center = Offset(50f, 50f)
    // Зубцы рисуем поворотом одной плитки — ровный шаг без ручных координат.
    repeat(8) { index ->
        rotate(degrees = index * 45f, pivot = center) {
            drawClayRoundRect(
                topLeft = Offset(center.x - 9f, center.y - 45f),
                size = Size(18f, 26f),
                cornerRadius = 7f,
                shade = style.shadeLight,
                outline = style.outline,
                strokeWidth = style.thin(0.7f),
                bevel = false,
            )
        }
    }
    drawClaySphere(
        center = center,
        radius = 29f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    // Отверстие: тёмный материал, а не прозрачность — читается на любом фоне.
    drawClaySphere(
        center = center,
        radius = 12f,
        shade = style.shadeDark,
        outline = style.outline,
        strokeWidth = style.thin(0.8f),
        rimLight = false,
        detail = style.detail
    )
    drawGloss(Offset(35f, 30f), 10f * style.glossBoost, 6f, alpha = 0.3f)
}

/** Магазин тем: палитра с вырезом под палец и четырьмя красками. */
internal fun DrawScope.drawShopThemesIcon(style: ClayIconStyle) {
    val palette = Path().apply {
        moveTo(52f, 10f)
        cubicTo(27f, 10f, 8f, 29f, 8f, 52f)
        cubicTo(8f, 76f, 28f, 92f, 52f, 92f)
        cubicTo(62f, 92f, 64f, 84f, 59f, 78f)
        cubicTo(54f, 72f, 59f, 63f, 68f, 63f)
        lineTo(84f, 63f)
        cubicTo(90f, 63f, 93f, 56f, 93f, 47f)
        cubicTo(92f, 26f, 75f, 10f, 52f, 10f)
        close()
    }
    drawClayPath(
        path = palette,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        start = Offset(26f, 16f),
        end = Offset(74f, 90f)
    )
    // Краски: акцент, его блик и светлая капля — набор читается как «палитра».
    val paints = if (style.showFineDetails) {
        listOf(
            Offset(31f, 32f) to style.accent,
            Offset(52f, 24f) to style.accentLight,
            Offset(30f, 55f) to style.shadeLight,
            Offset(51f, 45f) to style.accent
        )
    } else {
        listOf(
            Offset(32f, 33f) to style.accent,
            Offset(52f, 27f) to style.accentLight,
            Offset(33f, 56f) to style.shadeLight
        )
    }
    paints.forEach { (spot, shade) ->
        drawClaySphere(
            center = spot,
            radius = if (style.showFineDetails) 7f else 8f,
            shade = shade,
            outline = style.outline,
            strokeWidth = style.thin(0.6f),
            detail = style.detail
        )
    }
    drawGloss(Offset(30f, 20f), 9f * style.glossBoost, 6f, alpha = 0.26f)
}

/** Честный кот: морда с ушами, глазами-бусинами, носом и усами. */
internal fun DrawScope.drawHonestCatIcon(style: ClayIconStyle) {
    // Уши — конусы под головой.
    drawClayCone(19f, 36f, 24f, 5f, 47f, 26f, style.shade, style.outline, style.strokeWidth)
    drawClayCone(81f, 36f, 76f, 5f, 53f, 26f, style.shade, style.outline, style.strokeWidth)
    drawClaySphere(
        center = Offset(50f, 54f),
        radius = 34f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    // Глаза: тёмные бусины с бликом — «честный взгляд».
    listOf(38f, 62f).forEach { x ->
        drawClaySphere(
            center = Offset(x, 48f),
            radius = 7.5f,
            shade = clayShade(style.outline),
            outline = Color.Transparent,
            strokeWidth = 0f,
            rimLight = false,
            detail = style.detail
        )
        if (style.showFineDetails) {
            drawCatchlight(Offset(x - 2.2f, 45.5f), 2.4f, style.glossBoost)
        }
    }
    // Нос-треугольник акцентом.
    drawClayCone(44f, 58f, 50f, 67f, 56f, 58f, style.accent, style.outline, style.thin(0.6f))
    if (style.showFineDetails) {
        // Рот двумя дугами + усы.
        drawArc(
            color = style.outline,
            startAngle = 20f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(40f, 64f),
            size = Size(10f, 10f),
            style = Stroke(width = style.thin(0.7f), cap = StrokeCap.Round)
        )
        drawArc(
            color = style.outline,
            startAngle = 100f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(50f, 64f),
            size = Size(10f, 10f),
            style = Stroke(width = style.thin(0.7f), cap = StrokeCap.Round)
        )
        drawClayCapsule(Offset(14f, 56f), Size(16f, 2.2f), clayShade(style.outline))
        drawClayCapsule(Offset(70f, 56f), Size(16f, 2.2f), clayShade(style.outline))
    }
    drawGloss(Offset(34f, 34f), 11f * style.glossBoost, 8f, alpha = 0.3f)
}

/** Замок: дужка-дуга и объёмный корпус со скважиной. */
internal fun DrawScope.drawLockIcon(style: ClayIconStyle) {
    // Дужка: сначала контур шире, затем акцентная дуга внутри.
    val shackleTopLeft = Offset(28f, 12f)
    val shackleSize = Size(44f, 44f)
    drawArc(
        color = style.outline,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = shackleTopLeft,
        size = shackleSize,
        style = Stroke(width = 11f, cap = StrokeCap.Round)
    )
    drawArc(
        color = style.accent.base,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = shackleTopLeft,
        size = shackleSize,
        style = Stroke(width = 8f, cap = StrokeCap.Round)
    )
    drawArc(
        color = style.accent.light,
        startAngle = 196f,
        sweepAngle = 78f,
        useCenter = false,
        topLeft = shackleTopLeft,
        size = shackleSize,
        style = Stroke(width = 3f, cap = StrokeCap.Round)
    )
    drawClayRoundRect(
        topLeft = Offset(16f, 36f),
        size = Size(68f, 54f),
        cornerRadius = 14f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    if (style.showFineDetails) {
        // Скважина: круг + короткая капсула вниз.
        drawClaySphere(
            center = Offset(50f, 58f),
            radius = 7f,
            shade = style.shadeDark,
            outline = Color.Transparent,
            strokeWidth = 0f,
            rimLight = false,
            detail = style.detail
        )
        drawClayCapsule(Offset(47.8f, 60f), Size(4.4f, 14f), style.shadeDark)
    }
    drawGloss(Offset(28f, 44f), 10f * style.glossBoost, 6f, alpha = 0.3f)
}

/** Галочка «выполнено»: толстый объёмный штрих. */
internal fun DrawScope.drawCheckIcon(style: ClayIconStyle) {
    drawClayCheckMark(
        start = Offset(20f, 52f),
        corner = Offset(41f, 74f),
        end = Offset(80f, 24f),
        shade = style.shade,
        outline = style.outline,
        thickness = 15f
    )
}

/** Крестик «закрыть»: две глиняные капсулы под 45°, со скруглёнными концами. */
internal fun DrawScope.drawCrossIcon(style: ClayIconStyle) {
    val armSize = Size(13f, 72f)
    listOf(45f, -45f).forEach { angle ->
        rotate(degrees = angle, pivot = Offset(50f, 50f)) {
            drawClayCapsule(
                topLeft = Offset(50f - (armSize.width / 2f), 50f - (armSize.height / 2f)),
                size = armSize,
                shade = style.shade,
                outline = style.outline,
                strokeWidth = style.thin(0.9f)
            )
        }
    }
    if (style.showGloss) {
        drawGloss(Offset(40f, 32f), 7f * style.glossBoost, 9f, alpha = 0.26f)
    }
}

/** Праздник: хлопушка-рожок и разлетающееся конфетти. */
internal fun DrawScope.drawCelebrationIcon(style: ClayIconStyle) {
    // Рожок: конус от основания к раструбу.
    drawClayCone(8f, 92f, 44f, 34f, 52f, 78f, style.shade, style.outline, style.strokeWidth)
    // Раструб-кромка.
    drawClayCapsule(Offset(30f, 30f), Size(26f, 11f), style.accentLight)
    // Конфетти: мелкие объёмные шарики — «салют».
    val dots = listOf(
        Offset(62f, 30f),
        Offset(80f, 22f),
        Offset(74f, 48f),
        Offset(90f, 44f),
        Offset(66f, 12f)
    )
    dots.forEach { spot ->
        drawClaySphere(
            center = spot,
            radius = if (style.showFineDetails) 5.5f else 6.5f,
            shade = style.accent,
            outline = style.outline,
            strokeWidth = style.thin(0.6f),
            detail = style.detail
        )
    }
    drawGloss(Offset(22f, 66f), 8f * style.glossBoost, 10f, alpha = 0.26f)
}
