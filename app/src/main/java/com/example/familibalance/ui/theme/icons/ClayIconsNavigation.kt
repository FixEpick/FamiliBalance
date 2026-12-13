package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.drawClayCone
import com.example.familibalance.ui.theme.avatar.drawClayPath
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawClaySphere
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * «Глиняные» иконки навигации и целей: дом, задания, достижения,
 * история, цель, экранное время.
 *
 * Все координаты — сетка 100×100, свет сверху-слева (см. `ClayLighting`).
 * Каждая иконка строится по одному рецепту: корпус основным материалом,
 * акцентная деталь вторым материалом, блик сверху-слева, контур для
 * читаемости на мелком размере. Тонкие штрихи отключаются через
 * `style.showFineDetails` — на 16–24 dp они превращаются в «кашу».
 */

/** Дом: корпус, акцентная крыша-конус, дверь и (на крупном размере) окно. */
internal fun DrawScope.drawHomeIcon(style: ClayIconStyle) {
    // Корпус рисуем первым — крыша перекроет его верхнюю кромку.
    drawClayRoundRect(
        topLeft = Offset(18f, 40f),
        size = Size(64f, 50f),
        cornerRadius = 10f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
    )
    // Скаты крыши: вершина светлая, к краям уходит в тень.
    drawClayCone(2f, 43f, 50f, 6f, 98f, 43f, style.accent, style.outline, style.strokeWidth)
    if (style.showFineDetails) {
        // Окно на фронтоне — второе «пятно света» дома.
        drawClaySphere(
            center = Offset(50f, 30f),
            radius = 6.5f,
            shade = style.accentLight,
            outline = style.outline,
            strokeWidth = style.thin(0.7f),
            detail = style.detail
        )
    }
    // Дверь темнее корпуса — иначе дом читается как «два квадрата».
    drawClayRoundRect(
        topLeft = Offset(40f, 58f),
        size = Size(20f, 32f),
        cornerRadius = 9f,
        shade = style.shadeDark,
        outline = style.outline,
        strokeWidth = style.thin(0.85f),
        bevel = false
    )
    if (style.showFineDetails) {
        drawCircle(style.accent.light, 1.7f, Offset(55f, 76f))
    }
    drawGloss(Offset(33f, 27f), 9f * style.glossBoost, 5f, alpha = 0.34f)
}

/** Задания: планшет с зажимом и три строки, первые две — с галочками. */
internal fun DrawScope.drawTasksIcon(style: ClayIconStyle) {
    drawClayRoundRect(
        topLeft = Offset(15f, 10f),
        size = Size(70f, 82f),
        cornerRadius = 14f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Зажим сверху — узнаваемый силуэт планшета-чеклиста.
    drawClayCapsule(
        topLeft = Offset(36f, 3f),
        size = Size(28f, 15f),
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.9f)
    )
    val rows = listOf(38f, 56f, 74f)
    rows.forEach { y ->
        drawClaySphere(
            center = Offset(33f, y),
            radius = 7f,
            shade = style.accent,
            outline = style.outline,
            strokeWidth = style.thin(0.7f),
            detail = style.detail
        )
        // Строка текста: светлая капсула, читается даже на 16 dp.
        drawClayCapsule(
            topLeft = Offset(46f, y - 2.5f),
            size = Size(28f, 5f),
            shade = style.shadeLight
        )
    }
    if (style.showFineDetails) {
        // Галочки только в двух первых строках: третья ещё не сделана.
        rows.take(2).forEach { y ->
            drawClayCheckMark(
                start = Offset(30f, y - 0.5f),
                corner = Offset(32.7f, y + 2.6f),
                end = Offset(36.6f, y - 2.8f),
                shade = clayShade(style.outline),
                thickness = 1.8f
            )
        }
    }
    drawGloss(Offset(30f, 24f), 11f * style.glossBoost, 7f, alpha = 0.28f)
}

/** Достижения: медальон с ободком и звездой плюс две ленты снизу. */
internal fun DrawScope.drawAchievementsIcon(style: ClayIconStyle) {
    // Ленты под медальоном: слегка расходящиеся «хвосты».
    drawClayCone(36f, 52f, 22f, 94f, 46f, 94f, style.accent, style.outline, style.thin(0.9f))
    drawClayCone(64f, 52f, 54f, 94f, 78f, 94f, style.accent, style.outline, style.thin(0.9f))
    drawClaySphere(
        center = Offset(50f, 38f),
        radius = 30f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    drawClayRing(Offset(50f, 38f), 23f, 3.6f, style.shadeLight)
    drawClayStar(
        center = Offset(50f, 38f),
        outerRadius = 14.5f,
        innerRadius = 6.2f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.75f)
    )
    drawGloss(Offset(33f, 20f), 12f * style.glossBoost, 7f, alpha = 0.32f)
}

/** История: часы — светлый циферблат, две стрелки, метки на крупном размере. */
internal fun DrawScope.drawHistoryIcon(style: ClayIconStyle) {
    drawClaySphere(
        center = Offset(50f, 50f),
        radius = 36f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    // Циферблат: светлее корпуса, чтобы стрелки читались.
    drawClaySphere(
        center = Offset(50f, 50f),
        radius = 26f,
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.thin(0.7f),
        rimLight = false,
        detail = style.detail
    )
    val hand = clayShade(style.outline)
    drawClayCapsule(Offset(48.4f, 30f), Size(3.4f, 21f), hand)
    drawClayCapsule(Offset(50f, 48.4f), Size(15f, 3.4f), hand)
    drawClaySphere(
        center = Offset(50f, 50f),
        radius = 3.6f,
        shade = style.accent,
        outline = Color.Transparent,
        strokeWidth = 0f,
        rimLight = false,
        detail = style.detail
    )
    if (style.showFineDetails) {
        // Метки 12 / 3 / 6 / 9 — по одной капсуле на сторону.
        val mark = clayShade(style.outline)
        drawClayCapsule(Offset(48.9f, 26f), Size(2.2f, 4f), mark)
        drawClayCapsule(Offset(70f, 48.9f), Size(4f, 2.2f), mark)
        drawClayCapsule(Offset(48.9f, 70f), Size(2.2f, 4f), mark)
        drawClayCapsule(Offset(26f, 48.9f), Size(4f, 2.2f), mark)
    }
    drawGloss(Offset(33f, 28f), 11f * style.glossBoost, 7f, alpha = 0.3f)
}

/** Цель: древко с шариком и волнистое полотнище. */
internal fun DrawScope.drawGoalIcon(style: ClayIconStyle) {
    drawClayCapsule(
        topLeft = Offset(22f, 14f),
        size = Size(7f, 78f),
        shade = style.shadeDark,
        outline = style.outline,
        strokeWidth = style.thin(0.8f)
    )
    val flag = Path().apply {
        moveTo(29f, 17f)
        cubicTo(48f, 9f, 70f, 25f, 88f, 17f)
        lineTo(88f, 45f)
        cubicTo(70f, 53f, 48f, 37f, 29f, 45f)
        close()
    }
    drawClayPath(
        path = flag,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        start = Offset(34f, 18f),
        end = Offset(84f, 46f)
    )
    // Шарик на вершине древка — «финиш».
    drawClaySphere(
        center = Offset(25.5f, 12f),
        radius = 6.5f,
        shade = style.accentLight,
        outline = style.outline,
        strokeWidth = style.thin(0.8f),
        detail = style.detail
    )
    drawGloss(Offset(45f, 25f), 12f * style.glossBoost, 6f, alpha = 0.3f)
}

/** Экранное время: песочные часы с крышками и струйкой песка. */
internal fun DrawScope.drawScreenTimeIcon(style: ClayIconStyle) {
    // Колбы: два конуса, сходящиеся в горловине.
    drawClayCone(28f, 20f, 50f, 50f, 72f, 20f, style.shade, style.outline, style.strokeWidth)
    drawClayCone(28f, 80f, 50f, 50f, 72f, 80f, style.shade, style.outline, style.strokeWidth)
    // Песок внизу и струйка — акцентный материал.
    drawClayCone(38f, 78f, 50f, 61f, 62f, 78f, style.accent, Color.Transparent, 0f)
    if (style.showFineDetails) {
        drawClayCapsule(Offset(49.2f, 48f), Size(1.6f, 12f), style.accentLight)
    }
    // Крышки поверх колб: держат силуэт на мелком размере.
    drawClayCapsule(
        topLeft = Offset(22f, 7f),
        size = Size(56f, 12f),
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.9f)
    )
    drawClayCapsule(
        topLeft = Offset(22f, 81f),
        size = Size(56f, 12f),
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.9f)
    )
    drawGloss(Offset(38f, 29f), 7f * style.glossBoost, 5f, alpha = 0.3f)
}
