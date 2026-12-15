package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.darkenColor
import com.example.familibalance.ui.theme.avatar.drawClayPath
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawClaySphere
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * «Глиняные» иконки, которые ещё используются игровым набором
 * (`ClayGameIcon`): дневник и подарок, плюс геометрия пламени для
 * ячеек стрика (`ClayIconsStreakDay.kt`).
 *
 * Стрик, копилка, гардероб и комната перешли на растровый набор
 * и удалены — см. `ui/components/FixIcon.kt`.
 *
 * Геометрия — та же сетка 100×100 и тот же свет сверху-слева, что
 * у навигационных иконок (`ClayIconsNavigation.kt`).
 */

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
