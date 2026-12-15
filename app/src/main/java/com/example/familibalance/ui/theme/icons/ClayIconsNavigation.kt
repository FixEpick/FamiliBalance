package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.drawClayCone
import com.example.familibalance.ui.theme.avatar.drawClaySphere
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * «Глиняные» иконки, которые ещё используются игровым набором
 * (`ClayGameIcon`): часы (история / расписание) и песочные часы
 * (экранное время).
 *
 * Остальные иконки навигации (дом, задания, достижения, цель) перешли
 * на растровый набор и удалены — см. `ui/components/FixIcon.kt`.
 *
 * Все координаты — сетка 100×100, свет сверху-слева (см. `ClayLighting`).
 */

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
