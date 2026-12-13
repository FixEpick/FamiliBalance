package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.darkenColor
import com.example.familibalance.ui.theme.avatar.drawClayPath
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawClaySphere
import com.example.familibalance.ui.theme.avatar.drawGloss
import com.example.familibalance.ui.theme.avatar.drawGlow
import com.example.familibalance.ui.theme.avatar.lightenColor

/**
 * «Глиняные» иконки «жизни» ребёнка: стрик, копилка, гардероб, комната,
 * дневник, подарок.
 *
 * Геометрия — та же сетка 100×100 и тот же свет сверху-слева, что
 * у навигационных иконок (`ClayIconsNavigation.kt`). Файл разделён
 * по смыслу, чтобы не превышать лимит 300–400 строк (см. `AGENTS.md` §3).
 */

/** Стрик: пламя с внутренним языком и мягким свечением. */
internal fun DrawScope.drawStreakIcon(style: ClayIconStyle) {
    // Единственный «неон» у иконки — ореол вокруг пламени.
    drawGlow(Offset(50f, 60f), 42f, style.accent.base, alpha = 0.22f)
    drawClayPath(
        path = flamePath(),
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        start = Offset(30f, 26f),
        end = Offset(70f, 92f)
    )
    // Внутренний язык светлее — «температура» пламени.
    drawClayPath(
        path = innerFlamePath(),
        shade = clayShade(lightenColor(style.accent.light, 0.38f)),
        outline = Color.Transparent,
        strokeWidth = 0f,
        start = Offset(42f, 52f),
        end = Offset(58f, 86f)
    )
    drawGloss(Offset(38f, 44f), 7f * style.glossBoost, 11f, alpha = 0.3f)
}

/** Копилка: кошелёк с клапаном, застёжкой и выглядывающей монетой. */
internal fun DrawScope.drawBankIcon(style: ClayIconStyle) {
    // Монета за кошельком: виден только верх — этого достаточно, чтобы
    // прочитать «деньги», даже когда детали отключены.
    drawClayCoin(
        center = Offset(66f, 28f),
        radius = 14f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f),
        showInnerRing = style.showFineDetails
    )
    drawClayRoundRect(
        topLeft = Offset(8f, 34f),
        size = Size(84f, 54f),
        cornerRadius = 16f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Клапан кармана — контрастная полоса по центру.
    drawClayRoundRect(
        topLeft = Offset(14f, 46f),
        size = Size(72f, 20f),
        cornerRadius = 10f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f),
        bevel = false
    )
    drawClaySphere(
        center = Offset(76f, 66f),
        radius = 6.5f,
        shade = style.accentLight,
        outline = style.outline,
        strokeWidth = style.thin(0.7f),
        detail = style.detail
    )
    drawGloss(Offset(24f, 36f), 12f * style.glossBoost, 5f, alpha = 0.3f)
}

/** Гардероб: футболка — цельный силуэт с рукавами и воротом. */
internal fun DrawScope.drawClosetIcon(style: ClayIconStyle) {
    val shirt = Path().apply {
        moveTo(38f, 14f)
        lineTo(24f, 21f)
        lineTo(8f, 40f)
        lineTo(22f, 53f)
        lineTo(29f, 44f)
        lineTo(29f, 88f)
        lineTo(71f, 88f)
        lineTo(71f, 44f)
        lineTo(78f, 53f)
        lineTo(92f, 40f)
        lineTo(76f, 21f)
        lineTo(62f, 14f)
        cubicTo(58f, 26f, 42f, 26f, 38f, 14f)
        close()
    }
    drawClayPath(
        path = shirt,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        start = Offset(26f, 20f),
        end = Offset(74f, 88f)
    )
    if (style.showFineDetails) {
        // Планка-застёжка: тонкая акцентная полоса вниз от ворота.
        drawClayCapsule(Offset(48.4f, 26f), Size(3.2f, 34f), style.accentLight)
    }
    drawGloss(Offset(36f, 40f), 9f * style.glossBoost, 13f, alpha = 0.26f)
}

/** Комната: кровать — спинка, матрас, подушка и одеяло. */
internal fun DrawScope.drawRoomIcon(style: ClayIconStyle) {
    // Спинка кровати слева.
    drawClayRoundRect(
        topLeft = Offset(7f, 38f),
        size = Size(14f, 46f),
        cornerRadius = 7f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f)
    )
    // Матрас-основание.
    drawClayRoundRect(
        topLeft = Offset(13f, 62f),
        size = Size(80f, 24f),
        cornerRadius = 10f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Подушка светлее матраса — «мягкость».
    drawClayRoundRect(
        topLeft = Offset(19f, 47f),
        size = Size(29f, 17f),
        cornerRadius = 8f,
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.thin(0.8f)
    )
    // Одеяло акцентом — читается как «застеленная кровать».
    drawClayRoundRect(
        topLeft = Offset(50f, 50f),
        size = Size(43f, 36f),
        cornerRadius = 10f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.85f)
    )
    if (style.showFineDetails) {
        // Ножки кровати.
        drawClayCapsule(Offset(16f, 84f), Size(10f, 8f), style.shadeDark)
        drawClayCapsule(Offset(74f, 84f), Size(10f, 8f), style.shadeDark)
    }
    drawGloss(Offset(30f, 52f), 9f * style.glossBoost, 6f, alpha = 0.3f)
}

/** Дневник: обложка, светлые страницы, корешок и закладка. */
internal fun DrawScope.drawDiaryIcon(style: ClayIconStyle) {
    drawClayRoundRect(
        topLeft = Offset(14f, 10f),
        size = Size(72f, 80f),
        cornerRadius = 12f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Страницы: светлая плитка внутри обложки.
    drawClayRoundRect(
        topLeft = Offset(31f, 17f),
        size = Size(48f, 66f),
        cornerRadius = 7f,
        shade = style.shadeLight,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        bevel = false
    )
    if (style.showFineDetails) {
        // Строки текста — только на крупном размере.
        val lineShade = clayShade(darkenColor(style.shade.light, 0.14f))
        listOf(38f, 48f, 58f).forEach { y ->
            drawClayCapsule(Offset(38f, y), Size(33f, 3.4f), lineShade)
        }
    }
    // Корешок поверх страниц: держит силуэт книги.
    drawClayRoundRect(
        topLeft = Offset(14f, 10f),
        size = Size(16f, 80f),
        cornerRadius = 10f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f)
    )
    val bookmark = Path().apply {
        moveTo(62f, 16f)
        lineTo(74f, 16f)
        lineTo(74f, 46f)
        lineTo(68f, 39f)
        lineTo(62f, 46f)
        close()
    }
    drawClayPath(
        path = bookmark,
        shade = style.accentLight,
        outline = style.outline,
        strokeWidth = style.thin(0.6f),
        start = Offset(62f, 16f),
        end = Offset(74f, 46f)
    )
    drawGloss(Offset(36f, 26f), 9f * style.glossBoost, 7f, alpha = 0.24f)
}

/** Подарок: коробка, крышка, лента и бант. */
internal fun DrawScope.drawGiftIcon(style: ClayIconStyle) {
    drawClayRoundRect(
        topLeft = Offset(16f, 38f),
        size = Size(68f, 52f),
        cornerRadius = 10f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.strokeWidth
    )
    // Вертикальная лента — акцент, без контура: он «резал» бы коробку.
    drawClayCapsule(Offset(43f, 38f), Size(14f, 52f), style.accent)
    // Крышка шире коробки: тот же приём, что у настоящей упаковки.
    drawClayRoundRect(
        topLeft = Offset(10f, 24f),
        size = Size(80f, 18f),
        cornerRadius = 9f,
        shade = style.accentLight,
        outline = style.outline,
        strokeWidth = style.thin(0.9f)
    )
    // Бант: две петли и узел.
    drawClaySphere(
        center = Offset(36f, 18f),
        radius = 12f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f),
        detail = style.detail
    )
    drawClaySphere(
        center = Offset(64f, 18f),
        radius = 12f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.thin(0.8f),
        detail = style.detail
    )
    drawClaySphere(
        center = Offset(50f, 21f),
        radius = 7f,
        shade = style.shadeDark,
        outline = style.outline,
        strokeWidth = style.thin(0.7f),
        detail = style.detail
    )
    drawGloss(Offset(28f, 46f), 10f * style.glossBoost, 6f, alpha = 0.28f)
}

// ---------- Геометрия пламени ----------

/** Внешний контур пламени: вершина сверху, широкое «тело» снизу. */
internal fun flamePath(): Path = Path().apply {
    moveTo(52f, 4f)
    cubicTo(70f, 28f, 86f, 46f, 76f, 68f)
    cubicTo(69f, 86f, 58f, 94f, 50f, 94f)
    cubicTo(41f, 94f, 30f, 86f, 24f, 68f)
    cubicTo(15f, 45f, 32f, 30f, 52f, 4f)
    close()
}

/** Внутренний язык: та же форма, суженная и опущенная к низу. */
internal fun innerFlamePath(): Path = Path().apply {
    moveTo(51f, 46f)
    cubicTo(60f, 60f, 64f, 70f, 58f, 82f)
    cubicTo(55f, 88f, 52f, 90f, 50f, 90f)
    cubicTo(47f, 90f, 43f, 87f, 41f, 80f)
    cubicTo(37f, 68f, 44f, 58f, 51f, 46f)
    close()
}
