package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.drawClayCone
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * «Сокровища»: монета, звезда и кубок.
 *
 * Металл берём из вторичного материала (`style.accent`): в теме он
 * отделён по яркости от основного, поэтому монета не сливается с
 * карточкой. Когда цвет задан явно (`ClayCoinIcon(tint = GoldBright)`,
 * `GameIcon(Coin, tint = AccentColor)`), металл выводится из него —
 * так награда всегда совпадает по цвету с капсулой, рядом с которой стоит.
 */

/** Монета: диск, ободок и тиснение внутри на крупном размере. */
internal fun DrawScope.drawCoinIcon(style: ClayIconStyle) {
    drawClayCoin(
        center = Offset(50f, 52f),
        radius = 36f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        showInnerRing = style.showFineDetails
    )
    if (style.showFineDetails) {
        // Тиснение: маленькая звезда в центре — «награда», а не «кружок».
        drawClayStar(
            center = Offset(50f, 52f),
            outerRadius = 16f,
            innerRadius = 7f,
            shade = clayShade(style.accent.light),
            outline = style.outline,
            strokeWidth = style.thin(0.5f)
        )
    }
}

/** Звезда награды: пять лучей, один смотрит строго вверх. */
internal fun DrawScope.drawStarIcon(style: ClayIconStyle) {
    drawClayStar(
        center = Offset(50f, 52f),
        outerRadius = 40f,
        innerRadius = 17f,
        shade = style.accent,
        outline = style.outline,
        strokeWidth = style.strokeWidth,
        points = 5
    )
}

/** Кубок: чаша-конус, две ручки, ножка и основание. */
internal fun DrawScope.drawTrophyIcon(style: ClayIconStyle) {
    // Ручки — за чашей, иначе их внутренние края «висят» поверх металла.
    drawClayRing(Offset(20f, 34f), 13f, 5f, style.accent, style.outline)
    drawClayRing(Offset(80f, 34f), 13f, 5f, style.accent, style.outline)
    drawClayCone(22f, 20f, 50f, 68f, 78f, 20f, style.accent, style.outline, style.strokeWidth)
    drawClayCapsule(Offset(46.5f, 64f), Size(7f, 18f), style.shadeDark)
    drawClayRoundRect(
        topLeft = Offset(31f, 80f),
        size = Size(38f, 13f),
        cornerRadius = 6f,
        shade = style.shade,
        outline = style.outline,
        strokeWidth = style.thin(0.8f)
    )
    if (style.showGloss) {
        drawGloss(Offset(38f, 28f), 9f * style.glossBoost, 6f, alpha = 0.28f)
    }
}
