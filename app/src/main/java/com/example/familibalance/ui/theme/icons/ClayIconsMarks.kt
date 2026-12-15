package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
