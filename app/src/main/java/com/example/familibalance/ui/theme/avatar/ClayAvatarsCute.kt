package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * «Глиняные» персонажи-зверята: котик, панда, пришелец, единорог, дракончик.
 *
 * Геометрия — в юнитах 100×100 (см. [ClayAvatar3D]). Силуэты и позиции
 * деталей совпадают с прежними плоскими версиями, поэтому персонажи
 * остаются узнаваемыми: изменился только способ заливки (объём, блики, тени).
 */

// ---------- Котик ----------

internal fun DrawScope.drawCatAvatar(style: ClayAvatarStyle) {
    val fur = clayShade(Color(0xFFFFB74D), lightAmount = 0.36f, darkAmount = 0.34f)
    val innerEar = clayShade(Color(0xFFFFA183), lightAmount = 0.30f, darkAmount = 0.28f)
    val noseShade = clayShade(Color(0xFFF06292), lightAmount = 0.34f, darkAmount = 0.26f)

    // Лапки — на «облаке», под головой (голова рисуется поверх).
    drawClayPaw(Offset(33f, 82f), 6.6f, fur, style)
    drawClayPaw(Offset(67f, 82f), 6.6f, fur, style)

    // Уши: объёмные конусы с подсветкой изнутри.
    drawClayCone(28f, 43f, 22f, 13f, 47f, 30f, fur, style.outline, style.strokeWidth)
    drawClayCone(72f, 43f, 78f, 13f, 53f, 30f, fur, style.outline, style.strokeWidth)
    drawClayCone(31f, 36f, 27f, 21f, 42f, 31f, innerEar, style.outline, style.thin(0.5f))
    drawClayCone(69f, 36f, 73f, 21f, 58f, 31f, innerEar, style.outline, style.thin(0.5f))
    // Блики на кончиках ушей — только на крупных размерах.
    if (style.showTactileDetails) {
        drawGloss(Offset(24.5f, 20f), 1.8f, 2.8f, 0.45f)
        drawGloss(Offset(75.5f, 20f), 1.8f, 2.8f, 0.45f)
    }

    // Голова: сфера с бликом сверху-слева и подсветкой контура.
    drawClaySphere(Offset(50f, 56f), 26f, fur, style.outline, style.strokeWidth, detail = style.detail)
    drawGloss(Offset(38f, 44f), 8.8f, 5.8f, 0.55f * style.glossBoost)

    // AO: уши «входят» в голову, лапы — под голову. Без этого детали
    // выглядят наклеенными на сферу.
    drawClayOcclusion(Offset(28f, 43f), 7f)
    drawClayOcclusion(Offset(72f, 43f), 7f)
    drawClayOcclusion(Offset(33f, 82f), 6.6f)
    drawClayOcclusion(Offset(67f, 82f), 6.6f)
    drawAccentRim(Offset(50f, 56f), 26f, style)

    drawClayEyes(style, centerY = 52f)

    // Нос-капля с глянцевой точкой.
    val nose = Path().apply {
        moveTo(46.6f, 59.4f)
        lineTo(53.4f, 59.4f)
        lineTo(50f, 64.2f)
        close()
    }
    drawClayPath(nose, noseShade, style.outline, style.thin(0.5f), Offset(50f, 58.4f), Offset(50f, 64.2f))
    drawGloss(Offset(48.8f, 60.6f), 1.5f, 1.0f, 0.75f)

    // Рот: две дуги от носа.
    drawLine(style.outline, Offset(50f, 64.2f), Offset(50f, 67f), strokeWidth = style.thin(0.6f))
    drawClaySmile(Offset(50f, 67f), Offset(45f, 71f), Offset(45f, 70f), style, scale = 0.55f)
    drawClaySmile(Offset(50f, 67f), Offset(55f, 71f), Offset(55f, 70f), style, scale = 0.55f)

    // Усы — только на крупных размерах (на 24 dp это «каша»).
    if (style.showFineDetails) {
        listOf(42f, 48f, 54f).forEach { y ->
            drawLine(
                color = style.outline.copy(alpha = 0.55f),
                start = Offset(16f, y + 4f),
                end = Offset(32f, y + 2f),
                strokeWidth = style.thin(0.45f)
            )
            drawLine(
                color = style.outline.copy(alpha = 0.55f),
                start = Offset(84f, y + 4f),
                end = Offset(68f, y + 2f),
                strokeWidth = style.thin(0.45f)
            )
        }
    }
}

// ---------- Панда ----------

internal fun DrawScope.drawPandaAvatar(style: ClayAvatarStyle) {
    val white = ClayShade(
        light = Color.White,
        base = Color(0xFFF1F5F9),
        dark = Color(0xFFB9C6D4)
    )
    val black = clayShade(Color(0xFF37474F), lightAmount = 0.22f, darkAmount = 0.32f)

    drawClayPaw(Offset(32f, 82f), 6.4f, black, style)
    drawClayPaw(Offset(68f, 82f), 6.4f, black, style)

    // Уши-шары с бликом.
    drawClaySphere(Offset(31f, 32f), 10f, black, style.outline, style.strokeWidth)
    drawClaySphere(Offset(69f, 32f), 10f, black, style.outline, style.strokeWidth)
    drawGloss(Offset(27.6f, 28f), 3.2f, 2.2f, 0.5f * style.glossBoost)
    drawGloss(Offset(65.6f, 28f), 3.2f, 2.2f, 0.5f * style.glossBoost)

    // Голова: белая глина с холодной тенью снизу.
    drawClaySphere(Offset(50f, 56f), 26f, white, style.outline, style.strokeWidth, detail = style.detail)
    drawGloss(Offset(37f, 43f), 9f, 5.6f, 0.5f * style.glossBoost)

    // AO под ушами-помпонами и лапами.
    drawClayOcclusion(Offset(31f, 32f), 10f)
    drawClayOcclusion(Offset(69f, 32f), 10f)
    drawClayOcclusion(Offset(32f, 82f), 6.4f)
    drawClayOcclusion(Offset(68f, 82f), 6.4f)
    drawAccentRim(Offset(50f, 56f), 26f, style)

    // Пятна вокруг глаз — объёмные «нашлёпки».
    drawClayEllipse(
        topLeft = Offset(30f, 43f),
        size = Size(19f, 21f),
        shade = black,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        rimLight = false
    )
    drawClayEllipse(
        topLeft = Offset(51f, 43f),
        size = Size(19f, 21f),
        shade = black,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        rimLight = false
    )

    // Глаза: белый шарик + зрачок + двойной блик; HAPPY — прищур-дуга.
    listOf(40f, 60.5f).forEach { x ->
        if (style.expression == ClayAvatarExpression.HAPPY) {
            drawHappyEye(Offset(x, 53f), 4.4f, style)
        } else {
            drawClaySphere(
                center = Offset(x, 53f),
                radius = 4.4f,
                shade = ClayShade(Color.White, Color(0xFFF1F5F9), Color(0xFFB0BEC5)),
                outline = style.outline,
                strokeWidth = style.thin(0.45f),
                rimLight = false
            )
            drawClaySphere(
                center = Offset(x, 53f),
                radius = 2.1f,
                shade = clayShade(style.outline, 0.12f, 0.24f),
                outline = style.outline,
                strokeWidth = style.thin(0.3f),
                rimLight = false
            )
            drawCatchlight(Offset(x + 1.2f, 51.6f), 1.3f, style.glossBoost)
        }
    }
    drawExcitedSparkles(style, eyeY = 53f, dx = 10.25f, radius = 4.4f)

    // Нос и улыбка.
    drawClayEllipse(
        topLeft = Offset(46f, 62f),
        size = Size(8f, 6.4f),
        shade = black,
        outline = style.outline,
        strokeWidth = style.thin(0.45f),
        rimLight = false
    )
    drawGloss(Offset(48.2f, 63.4f), 1.4f, 0.9f, 0.7f)
    drawLine(style.outline, Offset(50f, 68.2f), Offset(50f, 69.6f), strokeWidth = style.thin(0.55f))
    drawClaySmile(Offset(50f, 69.6f), Offset(45f, 73f), Offset(45.4f, 72f), style, scale = 0.55f)
    drawClaySmile(Offset(50f, 69.6f), Offset(55f, 73f), Offset(54.6f, 72f), style, scale = 0.55f)
}

// ---------- Пришелец ----------

internal fun DrawScope.drawAlienAvatar(style: ClayAvatarStyle) {
    val skin = clayShade(Color(0xFF81C784), lightAmount = 0.34f, darkAmount = 0.36f)
    val bulb = clayShade(Color(0xFFFFD54F), lightAmount = 0.40f, darkAmount = 0.28f)
    val eyeShade = ClayShade(Color(0xFF3B4A63), Color(0xFF1E293B), Color(0xFF0B1220))

    drawClayPaw(Offset(32f, 82f), 6.2f, skin, style)
    drawClayPaw(Offset(68f, 82f), 6.2f, skin, style)

    // Антенна: стержень с бликом + глянцевая лампочка со свечением.
    drawLine(skin.dark, Offset(50f, 32f), Offset(50f, 18f), strokeWidth = style.thin(1.1f))
    drawLine(
        color = skin.light.copy(alpha = 0.75f),
        start = Offset(49.2f, 31f),
        end = Offset(49.2f, 19f),
        strokeWidth = style.thin(0.45f)
    )
    drawGlow(Offset(50f, 13f), 9f, Color(0xFFFFE082), alpha = 0.45f)
    drawClaySphere(Offset(50f, 13f), 5.2f, bulb, style.outline, style.thin(0.8f))
    drawGloss(Offset(48.3f, 11.3f), 1.8f, 1.3f, 0.85f)

    // Вытянутая голова: овал с подсветкой контура.
    drawClayEllipse(Offset(24f, 29f), Size(52f, 57f), skin, style.outline, style.strokeWidth)
    drawGloss(Offset(36f, 42f), 9.5f, 7f, 0.42f * style.glossBoost)

    // AO у основания антенны и лап.
    drawClayOcclusion(Offset(50f, 32f), 3f)
    drawClayOcclusion(Offset(32f, 82f), 6.2f)
    drawClayOcclusion(Offset(68f, 82f), 6.2f)
    drawAccentRim(Offset(50f, 57f), 26f, style)

    // Большие глаза-«стекло» с сильным бликом; HAPPY — прищур-дуга.
    listOf(Offset(33f, 44f), Offset(54f, 44f)).forEach { topLeft ->
        if (style.expression == ClayAvatarExpression.HAPPY) {
            drawHappyEye(
                center = Offset(topLeft.x + 6.5f, topLeft.y + 8.5f),
                radius = 6f,
                style = style
            )
        } else {
            drawClayEllipse(
                topLeft = topLeft,
                size = Size(13f, 17f),
                shade = eyeShade,
                outline = style.outline,
                strokeWidth = style.thin(0.6f),
                rimLight = false
            )
            drawGloss(Offset(topLeft.x + 4.4f, topLeft.y + 5.2f), 3.2f, 2.4f, 0.85f)
            drawCatchlight(Offset(topLeft.x + 9f, topLeft.y + 12.4f), 1.4f, style.glossBoost)
        }
    }
    drawExcitedSparkles(style, eyeY = 52.5f, dx = 10.5f, radius = 6f)

    // Улыбка.
    drawClaySmile(Offset(44f, 72f), Offset(50f, 76f), Offset(56f, 72f), style, scale = 0.75f)
}

// ---------- Единорог ----------

internal fun DrawScope.drawUnicornAvatar(style: ClayAvatarStyle) {
    val hide = ClayShade(Color(0xFFFDF7FF), Color(0xFFF3E5F5), Color(0xFFCDB6DE))
    val gold = clayShade(Color(0xFFFFC94D), lightAmount = 0.42f, darkAmount = 0.26f)
    val mane = clayShade(Color(0xFFEC407A), lightAmount = 0.32f, darkAmount = 0.28f)
    val muzzle = ClayShade(Color(0xFFFFF5F8), Color(0xFFFCE4EC), Color(0xFFE3BECE))

    // Рог: конус с блик-полосой и витками (витки — только на крупном размере).
    drawClayCone(44f, 34f, 50f, 5f, 56f, 34f, gold, style.outline, style.strokeWidth)
    if (style.showFineDetails) {
        drawLine(
            color = Color.White.copy(alpha = 0.6f),
            start = Offset(47.4f, 27f),
            end = Offset(52.6f, 25f),
            strokeWidth = style.thin(0.45f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.5f),
            start = Offset(48.4f, 18.5f),
            end = Offset(51.6f, 17f),
            strokeWidth = style.thin(0.4f)
        )
    }
    drawGloss(Offset(47.8f, 14f), 1.7f, 3.6f, 0.7f)

    // Грива: объёмные «капли» вдоль правой стороны головы.
    listOf(30f, 40f, 50f, 60f).forEach { y ->
        val c = Offset(76f, y + 8f)
        drawClaySphere(c, 5.4f, mane, style.outline, style.thin(0.6f), rimLight = false)
        drawGloss(Offset(c.x - 1.6f, c.y - 1.9f), 1.9f, 1.4f, 0.6f * style.glossBoost)
    }

    // Голова.
    drawClaySphere(Offset(50f, 56f), 26f, hide, style.outline, style.strokeWidth, detail = style.detail)
    drawGloss(Offset(37f, 43f), 9f, 5.6f, 0.5f * style.glossBoost)

    // AO у основания рога: он должен «прорастать», а не парить.
    drawClayOcclusion(Offset(50f, 34f), 6f)
    drawAccentRim(Offset(50f, 56f), 26f, style)
    drawClayEyes(style, centerY = 50f)

    // Морда-плитка с объёмом и глянцем.
    drawClayRoundRect(Offset(37f, 59f), Size(26f, 17f), 8f, muzzle, style.outline, style.thin(0.7f))
    drawGloss(Offset(43f, 62.5f), 5f, 2.2f, 0.5f)

    // Ноздри и улыбка.
    drawClaySphere(Offset(45.6f, 65f), 2.1f, clayShade(Color(0xFFEC407A), 0.3f, 0.24f), style.outline, style.thin(0.3f), rimLight = false)
    drawClaySphere(Offset(54.4f, 65f), 2.1f, clayShade(Color(0xFFEC407A), 0.3f, 0.24f), style.outline, style.thin(0.3f), rimLight = false)
    drawLine(style.outline, Offset(50f, 67f), Offset(50f, 69.4f), strokeWidth = style.thin(0.55f))
    drawClaySmile(Offset(50f, 69.4f), Offset(46f, 72.6f), Offset(46.4f, 72f), style, scale = 0.5f)
    drawClaySmile(Offset(50f, 69.4f), Offset(54f, 72.6f), Offset(53.6f, 72f), style, scale = 0.5f)

    // Звёздочка-искра.
    drawSparkle(Offset(78f, 24f), 5.5f, alpha = 0.85f)
}

// ---------- Дракончик ----------

internal fun DrawScope.drawDragonAvatar(style: ClayAvatarStyle) {
    val skin = clayShade(Color(0xFF66BB6A), lightAmount = 0.34f, darkAmount = 0.36f)
    val horn = ClayShade(Color(0xFFFFFDE7), Color(0xFFFFF9C4), Color(0xFFE2D49B))
    val belly = ClayShade(Color(0xFFF1F8E9), Color(0xFFC8E6C9), Color(0xFF95C79A))

    drawClayPaw(Offset(32f, 83f), 6.4f, skin, style)
    drawClayPaw(Offset(68f, 83f), 6.4f, skin, style)

    // Рога и шипы: конусы с градиентом от вершины.
    drawClayCone(34f, 36f, 28f, 12f, 46f, 30f, horn, style.outline, style.strokeWidth)
    drawClayCone(66f, 36f, 72f, 12f, 54f, 30f, horn, style.outline, style.strokeWidth)
    drawClayCone(44f, 30f, 47f, 17f, 50f, 30f, horn, style.outline, style.thin(0.7f))
    drawClayCone(50f, 30f, 53f, 17f, 56f, 30f, horn, style.outline, style.thin(0.7f))
    drawGloss(Offset(30.6f, 19f), 1.4f, 3f, 0.6f)
    drawGloss(Offset(69.4f, 19f), 1.4f, 3f, 0.6f)

    // Голова.
    drawClaySphere(Offset(50f, 56f), 26f, skin, style.outline, style.strokeWidth, detail = style.detail)
    drawGloss(Offset(37f, 44f), 9f, 5.6f, 0.48f * style.glossBoost)

    // AO под рогами: корона должна «сидеть» на голове.
    drawClayOcclusion(Offset(34f, 36f), 8f)
    drawClayOcclusion(Offset(66f, 36f), 8f)
    drawAccentRim(Offset(50f, 56f), 26f, style)
    drawClayEyes(style, centerY = 50f)

    // Морда-плитка и ноздри.
    drawClayRoundRect(Offset(36f, 58f), Size(28f, 16f), 7f, belly, style.outline, style.thin(0.7f))
    drawGloss(Offset(42f, 61.4f), 5.4f, 2.2f, 0.45f)
    drawClaySphere(Offset(44f, 64.4f), 2.1f, clayShade(style.outline, 0.14f, 0.3f), style.outline, style.thin(0.3f), rimLight = false)
    drawClaySphere(Offset(56f, 64.4f), 2.1f, clayShade(style.outline, 0.14f, 0.3f), style.outline, style.thin(0.3f), rimLight = false)

    // Рот и «усики» от морды.
    drawLine(style.outline, Offset(50f, 66.6f), Offset(50f, 69f), strokeWidth = style.thin(0.5f))
    drawClaySmile(Offset(50f, 69f), Offset(46f, 72.4f), Offset(46.4f, 71.8f), style, scale = 0.5f)
    drawClaySmile(Offset(50f, 69f), Offset(54f, 72.4f), Offset(53.6f, 71.8f), style, scale = 0.5f)
    if (style.showFineDetails) {
        drawLine(
            color = style.outline.copy(alpha = 0.5f),
            start = Offset(37f, 62f),
            end = Offset(31f, 60f),
            strokeWidth = style.thin(0.45f)
        )
        drawLine(
            color = style.outline.copy(alpha = 0.5f),
            start = Offset(63f, 62f),
            end = Offset(69f, 60f),
            strokeWidth = style.thin(0.45f)
        )
    }
}
