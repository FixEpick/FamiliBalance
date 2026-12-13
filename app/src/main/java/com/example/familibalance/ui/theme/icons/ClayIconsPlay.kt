package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.drawClayCone
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawClaySphere
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * Сюжетные «глиняные» иконки: ракета, геймпад, семья, человек, телефон,
 * камера.
 *
 * Это иллюстрации (онбординг, сплэш, экран доставки квеста), поэтому
 * у них полный набор объёма: фаска, блик сверху-слева, контур.
 */

/** Ракета: корпус-капсула, нос, два крыла, иллюминатор и пламя. */
internal fun DrawScope.drawRocketIcon(style: ClayIconStyle) {
    // Пламя стартует под корпусом и перекрывается им — так читается «тяга».
    drawClayCone(42f, 62f, 50f, 94f, 58f, 62f, style.accent, style.outline, style.thin(0.8f))
    drawClayCone(38f, 40f, 18f, 74f, 38f, 68f, style.accent, style.outline, style.thin(0.8f))
    drawClayCone(62f, 40f, 82f, 74f, 62f, 68f, style.accent, style.outline, style.thin(0.8f))
    drawClayRoundRect(
        topLeft = Offset(36f, 12f),
        size = Size(28f, 54f),
        cornerRadius = 14f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    drawClayCone(36f, 18f, 50f, 2f, 64f, 18f, style.accent, style.outline, style.strokeWidth)
    // Иллюминатор.
    drawClaySphere(
        center = Offset(50f, 34f),
        radius = 9f,
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.thin(0.7f),
        detail = style.detail
    )
    if (style.showGloss) {
        drawGloss(Offset(42f, 24f), 6f * style.glossBoost, 9f, alpha = 0.3f)
    }
}

/** Геймпад: корпус, крестовина и две кнопки. */
internal fun DrawScope.drawGamepadIcon(style: ClayIconStyle) {
    drawClayRoundRect(
        topLeft = Offset(8f, 32f),
        size = Size(84f, 46f),
        cornerRadius = 22f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Крестовина: две капсулы.
    drawClayCapsule(Offset(26f, 44f), Size(6f, 22f), style.accent)
    drawClayCapsule(Offset(18f, 52f), Size(22f, 6f), style.accent)
    // Кнопки.
    drawClaySphere(
        center = Offset(70f, 46f),
        radius = 6.5f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        detail = style.detail
    )
    drawClaySphere(
        center = Offset(80f, 60f),
        radius = 6.5f,
        shade = style.accentLight,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        detail = style.detail
    )
    if (style.showGloss) {
        drawGloss(Offset(28f, 42f), 14f * style.glossBoost, 6f, alpha = 0.26f)
    }
}

/** Семья: взрослый по центру и двое детей по бокам. */
internal fun DrawScope.drawFamilyIcon(style: ClayIconStyle) {
    // Дети рисуются первыми — взрослый перекрывает их внутренние края.
    listOf(22f, 78f).forEach { x ->
        drawClaySphere(
            center = Offset(x, 40f),
            radius = 10f,
            shade = style.accent,
            outline = style.outline,
            strokeWidth = style.thin(0.7f),
            detail = style.detail
        )
        drawClayCone(x - 12f, 92f, x, 56f, x + 12f, 92f, style.accent, style.outline, style.thin(0.7f))
    }
    drawClaySphere(
        center = Offset(50f, 24f),
        radius = 14f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    drawClayCone(30f, 92f, 50f, 44f, 70f, 92f, style.shade, style.outline, style.strokeWidth)
    if (style.showGloss) {
        drawGloss(Offset(42f, 16f), 7f * style.glossBoost, 5f, alpha = 0.3f)
    }
}

/** Человек: голова и плечи — «профиль» без лица, чтобы не спорить с аватаром. */
internal fun DrawScope.drawPersonIcon(style: ClayIconStyle) {
    drawClayCone(14f, 94f, 50f, 48f, 86f, 94f, style.shade, style.outline, style.strokeWidth)
    drawClaySphere(
        center = Offset(50f, 26f),
        radius = 16f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        detail = style.detail
    )
    if (style.showGloss) {
        drawGloss(Offset(42f, 18f), 8f * style.glossBoost, 5f, alpha = 0.32f)
    }
}

/** Телефон: корпус, экран, динамик и кнопка. */
internal fun DrawScope.drawPhoneIcon(style: ClayIconStyle) {
    drawClayRoundRect(
        topLeft = Offset(30f, 4f),
        size = Size(40f, 92f),
        cornerRadius = 12f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    drawClayRoundRect(
        topLeft = Offset(35f, 16f),
        size = Size(30f, 62f),
        cornerRadius = 5f,
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        bevel = false
    )
    drawClayCapsule(Offset(44f, 8f), Size(12f, 3f), clayShade(style.outline))
    drawClaySphere(
        center = Offset(50f, 85f),
        radius = 4.5f,
        shade = style.accent,
        outline = Color.Transparent,
        strokeWidth = 0f,
        rimLight = false,
        detail = style.detail
    )
    if (style.showGloss) {
        drawGloss(Offset(40f, 26f), 6f * style.glossBoost, 8f, alpha = 0.24f)
    }
}

/** Камера: корпус, видоискатель сверху, объектив-кольцо и вспышка. */
internal fun DrawScope.drawCameraIcon(style: ClayIconStyle) {
    drawClayRoundRect(
        topLeft = Offset(8f, 32f),
        size = Size(84f, 54f),
        cornerRadius = 16f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    drawClayRoundRect(
        topLeft = Offset(34f, 20f),
        size = Size(28f, 14f),
        cornerRadius = 7f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f)
    )
    drawClayRing(Offset(50f, 60f), 17f, 8f, clayShade(style.outline), style.outline)
    drawClaySphere(
        center = Offset(50f, 60f),
        radius = 11f,
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        rimLight = false,
        detail = style.detail
    )
    drawClaySphere(
        center = Offset(76f, 44f),
        radius = 4.5f,
        shade = style.accentLight,
        outline = Color.Transparent,
        strokeWidth = 0f,
        rimLight = false,
        detail = style.detail
    )
    if (style.showGloss) {
        drawGloss(Offset(26f, 44f), 10f * style.glossBoost, 6f, alpha = 0.26f)
    }
}
