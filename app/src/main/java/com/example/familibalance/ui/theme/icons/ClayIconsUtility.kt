package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.drawClayCone
import com.example.familibalance.ui.theme.avatar.drawClayEllipse
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawClaySphere
import com.example.familibalance.ui.theme.avatar.drawCatchlight
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * Утилитарные «глиняные» глифы: стрелки, глаз, «обновить», «язык»,
 * «предупреждение», «список».
 *
 * Это органы управления в полях ввода и кнопках (14–24 dp), а не
 * иллюстрации, поэтому у них действует особое правило набора:
 * плотный силуэт + контур, **без глянцевого блика** (`style.showGloss`).
 * Блеск на таком размере «замыливает» форму и мешает узнаваемости.
 *
 * Формы сознательно крупные и симметричные: узнаваемость важнее
 * детализации, поэтому почти у всех иконок здесь `showFineDetails`
 * влияет только на дополнительные блики.
 */

/**
 * Стрелка «назад/вперёд» одним шевроном.
 *
 * [forward] = true — острие вправо (переход вперёд), false — влево (назад).
 * Используется тот же приём «толстого штриха», что у галочки: тень
 * снизу-справа + тело + тонкий верхний блик.
 */
internal fun DrawScope.drawArrowIcon(style: ClayIconStyle, forward: Boolean) {
    val (startX, cornerX) = if (forward) 38f to 66f else 62f to 34f
    drawClayCheckMark(
        start = Offset(startX, 18f),
        corner = Offset(cornerX, 50f),
        end = Offset(startX, 82f),
        shade = style.shade,
        outline = style.outline,
        thickness = 16f,
    )
}

/** Глаз: веко-объектив, зрачок и (по флагу) перечёркивание «скрыто». */
internal fun DrawScope.drawEyeIcon(style: ClayIconStyle, crossedOut: Boolean = false) {
    drawClayEllipse(
        topLeft = Offset(6f, 32f),
        size = Size(88f, 36f),
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Зрачок — тёмный, чтобы глаз читался на любом акценте.
    drawClaySphere(
        center = Offset(50f, 50f),
        radius = 13f,
        shade = clayShade(style.outline),
        outline = Color.Transparent,
        strokeWidth = 0f,
        rimLight = false,
        detail = style.detail
    )
    if (style.showFineDetails) {
        drawCatchlight(Offset(45f, 45f), 4.5f, style.glossBoost)
    }
    if (crossedOut) {
        // Диагональ «скрыто»: тот же толстый штрих, что у стрелки.
        drawClayCheckMark(
            start = Offset(20f, 22f),
            corner = Offset(50f, 50f),
            end = Offset(80f, 78f),
            shade = style.shadeDark,
            outline = style.outline,
            thickness = 11f
        )
    }
    if (style.showGloss) {
        drawGloss(Offset(30f, 42f), 12f * style.glossBoost, 5f, alpha = 0.3f)
    }
}

/** «Обновить»: разомкнутое кольцо и стрелка-острие на конце. */
internal fun DrawScope.drawRefreshIcon(style: ClayIconStyle) {
    val topLeft = Offset(18f, 18f)
    val ringSize = Size(64f, 64f)
    drawArc(
        color = style.outline,
        startAngle = 40f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = topLeft,
        size = ringSize,
        style = Stroke(width = 16f, cap = StrokeCap.Round)
    )
    drawArc(
        color = style.shade.base,
        startAngle = 40f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = topLeft,
        size = ringSize,
        style = Stroke(width = 12f, cap = StrokeCap.Round)
    )
    drawArc(
        color = style.shade.light,
        startAngle = 120f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = topLeft,
        size = ringSize,
        style = Stroke(width = 4f, cap = StrokeCap.Round)
    )
    // Острие: треугольник у конца дуги.
    drawClayCone(70f, 12f, 92f, 32f, 62f, 40f, style.accent, style.outline, style.thin(0.7f))
}

/** «Язык»: глобус — сфера, экватор и два меридиана. */
internal fun DrawScope.drawGlobeIcon(style: ClayIconStyle) {
    drawClaySphere(
        center = Offset(50f, 50f),
        radius = 36f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    val meridian = clayShade(style.shade.dark)
    // Экватор.
    drawClayCapsule(Offset(15f, 48.4f), Size(70f, 3.2f), meridian)
    // Широкий меридиан рисуем всегда: без него на 16–20 dp глобус
    // схлопывался в «круг с полоской» и не читался как переключатель языка.
    drawClayEllipse(
        topLeft = Offset(38f, 16f),
        size = Size(24f, 68f),
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.thin(0.55f),
        rimLight = false
    )
    // Второй (узкий) меридиан — только на крупном размере: на 16–20 dp
    // два эллипса рядом превращаются в «кашу».
    if (style.showFineDetails) {
        drawClayEllipse(
            topLeft = Offset(54f, 16f),
            size = Size(12f, 68f),
            shade = style.shadeLight,
            outline = style.outline,
            strokeWidth = style.thin(0.5f),
            rimLight = false
        )
    }
    if (style.showGloss) {
        drawGloss(Offset(33f, 30f), 11f * style.glossBoost, 7f, alpha = 0.3f)
    }
}

/** «Предупреждение»: треугольник с восклицательным знаком. */
internal fun DrawScope.drawWarningIcon(style: ClayIconStyle) {
    drawClayCone(50f, 8f, 6f, 90f, 94f, 90f, style.accent, style.outline, style.strokeWidth)
    val mark = clayShade(style.outline)
    drawClayCapsule(Offset(47f, 38f), Size(6f, 30f), mark)
    drawClaySphere(
        center = Offset(50f, 78f),
        radius = 5f,
        shade = mark,
        outline = Color.Transparent,
        strokeWidth = 0f,
        rimLight = false,
        detail = style.detail
    )
    if (style.showGloss) {
        drawGloss(Offset(38f, 56f), 8f * style.glossBoost, 12f, alpha = 0.22f)
    }
}

/** «Подсказка»: круглый диск с восклицательным «i» — читается на 14 dp. */
internal fun DrawScope.drawInfoIcon(style: ClayIconStyle) {
    drawClaySphere(
        center = Offset(50f, 50f),
        radius = 38f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    val mark = clayShade(style.outline)
    drawClaySphere(
        center = Offset(50f, 30f),
        radius = 6f,
        shade = mark,
        outline = Color.Transparent,
        strokeWidth = 0f,
        rimLight = false,
        detail = style.detail
    )
    drawClayCapsule(Offset(46.5f, 42f), Size(7f, 30f), mark)
    if (style.showGloss) {
        drawGloss(Offset(36f, 32f), 10f * style.glossBoost, 6f, alpha = 0.26f)
    }
}

/** «Редактировать»: глиняный карандаш под 45°. */
internal fun DrawScope.drawPencilIcon(style: ClayIconStyle) {
    rotate(degrees = -45f, pivot = Offset(50f, 50f)) {
        // Корпус.
        drawClayRoundRect(
            topLeft = Offset(40f, 24f),
            size = Size(20f, 42f),
            cornerRadius = 6f,
            shade = style.shade,
            outline = style.outline,
            strokeWidth = style.thin(0.8f)
        )
        // Грифель.
        drawClayCone(40f, 66f, 50f, 84f, 60f, 66f, style.accent, style.outline, style.thin(0.7f))
        // Ластик.
        drawClayRoundRect(
            topLeft = Offset(40f, 14f),
            size = Size(20f, 11f),
            cornerRadius = 5f,
            shade = style.accentLight,
            outline = style.outline,
            strokeWidth = style.thin(0.6f)
        )
    }
    if (style.showGloss) {
        drawGloss(Offset(38f, 40f), 6f, 12f, alpha = 0.22f)
    }
}

/** «Удалить»: ведро с крышкой и ручкой. */
internal fun DrawScope.drawTrashIcon(style: ClayIconStyle) {
    // Крышка и ручка.
    drawClayCapsule(Offset(42f, 12f), Size(16f, 9f), style.accent)
    drawClayRoundRect(
        topLeft = Offset(20f, 22f),
        size = Size(60f, 13f),
        cornerRadius = 6f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f)
    )
    // Ведро.
    drawClayRoundRect(
        topLeft = Offset(27f, 37f),
        size = Size(46f, 50f),
        cornerRadius = 12f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    if (style.showFineDetails) {
        val rib = clayShade(style.shade.dark)
        drawClayCapsule(Offset(40f, 46f), Size(4f, 32f), rib)
        drawClayCapsule(Offset(56f, 46f), Size(4f, 32f), rib)
    }
    if (style.showGloss) {
        drawGloss(Offset(36f, 44f), 9f * style.glossBoost, 6f, alpha = 0.24f)
    }
}

/** «Список»: три строки с маркерами — без планшета, чтобы не путать с заданиями. */
internal fun DrawScope.drawListIcon(style: ClayIconStyle) {
    listOf(24f, 50f, 76f).forEach { y ->
        drawClaySphere(
            center = Offset(22f, y),
            radius = 8f,
            shade = style.accent,
            outline = style.outline,
            strokeWidth = style.thin(0.7f),
            detail = style.detail
        )
        drawClayCapsule(Offset(38f, y - 3.5f), Size(46f, 7f), style.shade)
    }
    if (style.showGloss) {
        drawGloss(Offset(46f, 20f), 12f * style.glossBoost, 6f, alpha = 0.24f)
    }
}
