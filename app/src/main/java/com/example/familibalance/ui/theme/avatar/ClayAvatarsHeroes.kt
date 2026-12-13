package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * «Глиняные» персонажи-герои: робот, ниндзя, пират, космонавт.
 *
 * Те же приёмы, что и у зверят (см. ClayAvatarsCute.kt): сферический объём,
 * блики-«катчлайты», rim-light по верхне-левой кромке, металл и стекло
 * через линейные градиенты. Геометрия — в юнитах 100×100.
 */

// ---------- Робот ----------

internal fun DrawScope.drawRobotAvatar(style: ClayAvatarStyle) {
    val metal = ClayShade(
        light = Color(0xFFF1F5F9),
        base = Color(0xFFB0BEC5),
        dark = Color(0xFF6B7C88)
    )
    val glass = ClayShade(
        light = Color(0xFF3E4C5E),
        base = Color(0xFF1E293B),
        dark = Color(0xFF0B1220)
    )
    val lamp = clayShade(Color(0xFFEF5350), lightAmount = 0.36f, darkAmount = 0.26f)

    // Антенна: стержень + глянцевая лампа со свечением.
    drawLine(metal.dark, Offset(50f, 30f), Offset(50f, 17f), strokeWidth = style.thin(1.2f))
    drawGlow(Offset(50f, 12f), 9.5f, Color(0xFFFF7043), alpha = 0.45f)
    drawClaySphere(Offset(50f, 12f), 5f, lamp, style.outline, style.thin(0.8f))
    drawGloss(Offset(48.3f, 10.4f), 1.8f, 1.3f, 0.85f)

    // Уши-«болты» (за корпусом).
    drawClaySphere(Offset(26f, 44f), 5.2f, metal, style.outline, style.thin(0.7f))
    drawClaySphere(Offset(74f, 44f), 5.2f, metal, style.outline, style.thin(0.7f))

    // Корпус: металлическая плитка с фаской сверху.
    drawClayRoundRect(
        topLeft = Offset(30f, 27f),
        size = Size(40f, 47f),
        cornerRadius = 11f,
        shade = metal,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Боковая подсветка металла (слева светлее, справа темнее).
    drawGloss(Offset(35f, 36f), 4.6f, 9f, 0.5f * style.glossBoost)

    // AO в стыках «болтов» с корпусом: металл лежит в фаске.
    drawClayOcclusion(Offset(26f, 44f), 5.2f)
    drawClayOcclusion(Offset(74f, 44f), 5.2f)
    drawAccentRim(Offset(50f, 50f), 24f, style)

    // Визор-стекло с диагональным бликом.
    drawClayRoundRect(
        topLeft = Offset(35f, 41f),
        size = Size(30f, 15f),
        cornerRadius = 7f,
        shade = glass,
        outline = style.outline,
        strokeWidth = style.thin(0.7f)
    )
    drawGlassStreak(Offset(50f, 48.5f), 25f, 13f, angle = -16f, alpha = 0.38f)
    if (style.showTactileDetails) {
        // Узкая яркая полоса — кромка стекла, видна только на крупном превью.
        drawGlassStreak(Offset(59f, 48.5f), 7f, 13f, angle = -16f, alpha = 0.5f)
    }

    // Глаза-лампы с бликом и свечением; HAPPY — дуги-прищур.
    listOf(43.6f, 56.4f).forEach { x ->
        if (style.expression == ClayAvatarExpression.HAPPY) {
            drawHappyEye(Offset(x, 48.5f), 2.9f, style)
        } else {
            drawGlow(Offset(x, 48.5f), 6.5f, Color(0xFF4DD0E1), alpha = 0.45f)
            drawClaySphere(
                center = Offset(x, 48.5f),
                radius = 2.9f,
                shade = clayShade(Color(0xFF4DD0E1), 0.34f, 0.24f),
                outline = style.outline,
                strokeWidth = style.thin(0.3f),
                rimLight = false
            )
            drawCatchlight(Offset(x + 0.9f, 47.6f), 1.1f, style.glossBoost)
        }
    }
    drawExcitedSparkles(style, eyeY = 48.5f, dx = 6.4f, radius = 2.9f)

    // Рот: на крупном размере — решётка, на мелком — одна объёмная полоса.
    if (style.showFineDetails) {
        for (i in 0 until 3) {
            drawLine(
                color = style.outline.copy(alpha = 0.65f),
                start = Offset(42f, 63f + i * 4f),
                end = Offset(58f, 63f + i * 4f),
                strokeWidth = style.thin(0.5f)
            )
        }
    } else {
        drawLine(
            color = style.outline.copy(alpha = 0.7f),
            start = Offset(43f, 66f),
            end = Offset(57f, 66f),
            strokeWidth = style.thin(1.1f)
        )
    }
}

// ---------- Ниндзя ----------

internal fun DrawScope.drawNinjaAvatar(style: ClayAvatarStyle) {
    val cloth = clayShade(Color(0xFF546E7A), lightAmount = 0.28f, darkAmount = 0.38f)
    val band = clayShade(Color(0xFFEF5350), lightAmount = 0.34f, darkAmount = 0.28f)
    val mask = clayShade(Color(0xFF263238), lightAmount = 0.18f, darkAmount = 0.28f)

    // Хвосты повязки — за головой, с объёмом.
    val leftTail = Path().apply {
        moveTo(30f, 38f)
        lineTo(14f, 30f)
        lineTo(28f, 48f)
        close()
    }
    val rightTail = Path().apply {
        moveTo(70f, 38f)
        lineTo(86f, 30f)
        lineTo(72f, 48f)
        close()
    }
    drawClayPath(leftTail, band, style.outline, style.thin(0.8f), Offset(30f, 38f), Offset(16f, 46f))
    drawClayPath(rightTail, band, style.outline, style.thin(0.8f), Offset(70f, 38f), Offset(84f, 46f))

    // Голова: сфера с подсветкой контура.
    drawClaySphere(Offset(50f, 56f), 26f, cloth, style.outline, style.strokeWidth, detail = style.detail)
    drawGloss(Offset(37f, 44f), 8.6f, 5.4f, 0.34f * style.glossBoost)

    // AO у основания хвостов повязки (они уходят за голову).
    drawClayOcclusion(Offset(30f, 38f), 8f)
    drawClayOcclusion(Offset(70f, 38f), 8f)
    drawAccentRim(Offset(50f, 56f), 26f, style)

    // Повязка на лоб: глиняная лента с блик-полосой.
    drawClayRoundRect(
        topLeft = Offset(25f, 37f),
        size = Size(50f, 10f),
        cornerRadius = 5f,
        shade = band,
        outline = style.outline,
        strokeWidth = style.thin(0.7f)
    )
    drawGloss(Offset(40f, 40.4f), 9f, 1.9f, 0.5f)
    // Тканевая фактура повязки — только на крупном размере.
    drawFabricFolds(Offset(27f, 38.5f), Size(46f, 7f), style, folds = 2, alpha = 0.16f)

    // Глаза-щели: объёмные белые плашки + зрачки с бликом.
    listOf(36f, 53f).forEach { x ->
        drawClayRoundRect(
            topLeft = Offset(x, 50f),
            size = Size(11f, 6f),
            cornerRadius = 3f,
            shade = ClayShade(Color.White, Color(0xFFF1F5F9), Color(0xFFB9C6D4)),
            outline = style.outline,
            strokeWidth = style.thin(0.45f),
            bevel = false
        )
        drawClaySphere(
            center = Offset(x + 5.2f, 53f),
            radius = 2f,
            shade = clayShade(style.outline, 0.16f, 0.3f),
            outline = style.outline,
            strokeWidth = style.thin(0.25f),
            rimLight = false
        )
        drawCatchlight(Offset(x + 6f, 52.2f), 0.8f, style.glossBoost)
    }

    // Маска нижней части лица.
    drawClayRoundRect(
        topLeft = Offset(36f, 61f),
        size = Size(28f, 13f),
        cornerRadius = 6f,
        shade = mask,
        outline = style.outline,
        strokeWidth = style.thin(0.7f)
    )
}

// ---------- Пират ----------

internal fun DrawScope.drawPirateAvatar(style: ClayAvatarStyle) {
    val bandana = clayShade(Color(0xFFD32F2F), lightAmount = 0.34f, darkAmount = 0.30f)
    val skin = clayShade(Color(0xFFF6C9A0), lightAmount = 0.26f, darkAmount = 0.22f)
    val patch = ClayShade(Color(0xFF2A3441), Color(0xFF161C26), Color(0xFF0A0E14))

    // Бандана: сфера с бликом.
    drawClaySphere(Offset(50f, 56f), 27f, bandana, style.outline, style.strokeWidth, detail = style.detail)
    drawGloss(Offset(36f, 42f), 9.5f, 6.2f, 0.55f * style.glossBoost)

    // AO под узлом банданы — он должен «давить» на ткань.
    drawClayOcclusion(Offset(74f, 40f), 6f)
    drawAccentRim(Offset(50f, 56f), 27f, style)

    // Узел банданы справа — объёмный «лепесток».
    val knot = Path().apply {
        moveTo(74f, 40f)
        lineTo(85f, 33f)
        lineTo(79f, 47f)
        close()
    }
    drawClayPath(knot, bandana, style.outline, style.thin(0.6f), Offset(76f, 36f), Offset(84f, 46f))
    // Складки банданы — только на крупных размерах.
    drawFabricFolds(Offset(30f, 41f), Size(40f, 18f), style, folds = 2, alpha = 0.13f)

    // Лицо: сфера со смещённым вниз светом (мягкая тень от банданы).
    drawClaySphere(Offset(50f, 63f), 20f, skin, style.outline, style.strokeWidth)
    drawGloss(Offset(42f, 56f), 6.4f, 4f, 0.45f)

    // Ремешок повязки + сама повязка с глянцем.
    drawLine(
        color = style.outline,
        start = Offset(50f, 50f),
        end = Offset(71f, 44f),
        strokeWidth = style.thin(1.6f)
    )
    drawClaySphere(Offset(61f, 57f), 6.2f, patch, style.outline, style.thin(1.0f), rimLight = false)
    drawGloss(Offset(59.4f, 55.2f), 2.6f, 1.8f, 0.55f)

    // Левый глаз и улыбка. HAPPY — прищур-дуга вместо шарика.
    if (style.expression == ClayAvatarExpression.HAPPY) {
        drawHappyEye(Offset(40f, 59f), 3.3f, style)
    } else {
        drawClaySphere(Offset(40f, 59f), 3.3f, clayShade(style.outline, 0.18f, 0.3f), style.outline, style.thin(0.35f), rimLight = false)
        drawCatchlight(Offset(41f, 58f), 1.1f, style.glossBoost)
    }
    drawExcitedSparkles(style, eyeY = 59f, dx = 10f, radius = 3.3f)
    drawClaySmile(Offset(44f, 73f), Offset(50f, 78.5f), Offset(56f, 73f), style, scale = 0.85f)
}

// ---------- Космонавт ----------

internal fun DrawScope.drawAstronautAvatar(style: ClayAvatarStyle) {
    val suit = ClayShade(
        light = Color(0xFFF8FAFC),
        base = Color(0xFFCFD8DC),
        dark = Color(0xFF8FA2AE)
    )
    val visor = ClayShade(
        light = Color(0xFF5C7C93),
        base = Color(0xFF34536B),
        dark = Color(0xFF16303F)
    )
    val skin = clayShade(Color(0xFFFFCC80), lightAmount = 0.24f, darkAmount = 0.24f)
    val lamp = clayShade(Color(0xFFEF5350), lightAmount = 0.36f, darkAmount = 0.26f)

    // Шлем-купол: сфера с сильной подсветкой контура.
    drawClaySphere(Offset(50f, 54f), 30f, suit, style.outline, style.strokeWidth, detail = style.detail)
    drawGloss(Offset(33f, 36f), 11f, 7.6f, 0.6f * style.glossBoost)

    // AO у основания антенны — стержень посажен в купол.
    drawClayOcclusion(Offset(50f, 25f), 4.4f)
    drawAccentRim(Offset(50f, 54f), 30f, style)

    // Визор: тёмное стекло.
    drawClayRoundRect(
        topLeft = Offset(28f, 36f),
        size = Size(44f, 27f),
        cornerRadius = 13f,
        shade = visor,
        outline = style.outline,
        strokeWidth = style.thin(0.7f)
    )

    // Лицо внутри шлема (перекрыто стеклом — поэтому блики рисуем после).
    drawClaySphere(Offset(50f, 60f), 19f, skin, style.outline, style.thin(0.8f))
    drawGloss(Offset(43f, 53f), 6f, 4f, 0.4f)
    drawClayEyes(style, centerY = 58f, dx = 7f, radius = 3.2f)
    drawClaySmile(Offset(45f, 68f), Offset(50f, 71.4f), Offset(55f, 68f), style, scale = 0.7f)

    // Блики на стекле поверх лица: диагональная полоса + глянцевое пятно.
    drawGlassStreak(Offset(50f, 49f), 40f, 24f, angle = -18f, alpha = 0.34f)
    drawGloss(Offset(38f, 42f), 7.6f, 4.2f, 0.5f)
    // Отражение окружения в куполе (дуга + искра) — только на крупном превью.
    drawGlassReflection(
        center = Offset(50f, 54f),
        radius = 26.5f,
        style = style,
        startAngle = 188f,
        sweepAngle = 84f,
        thickness = 1.8f,
        alpha = 0.30f
    )

    // Антенна с лампой.
    drawLine(suit.dark, Offset(50f, 25f), Offset(50f, 16f), strokeWidth = style.thin(1.0f))
    drawGlow(Offset(50f, 12f), 8f, Color(0xFFFF7043), alpha = 0.4f)
    drawClaySphere(Offset(50f, 12f), 4.4f, lamp, style.outline, style.thin(0.7f))
    drawGloss(Offset(48.5f, 10.6f), 1.5f, 1.1f, 0.8f)
}
