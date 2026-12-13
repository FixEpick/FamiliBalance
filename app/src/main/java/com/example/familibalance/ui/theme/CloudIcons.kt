package com.example.familibalance.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.icons.ClayIcon
import com.example.familibalance.ui.theme.icons.ClayIconPlate
import com.example.familibalance.ui.theme.icons.clayIconBaseColor

/**
 * Единый набор иллюстративных иконок детского раздела.
 *
 * История набора: сначала здесь рисовались «облачные» картинки на Canvas,
 * на 26 dp они превращались в кашу. Затем — контурные Material-глифы
 * на акцентной плашке: читаемо, но рядом с объёмными «глиняными»
 * маскотами выглядело как наклейка из другой игры.
 *
 * Теперь глифы заменены на объёмные иконки (`ui.theme.icons`): тот же
 * материал, тот же свет сверху-слева и тот же контур, что у аватаров.
 * Публичный API (`CloudStyleIcon`, `CloudGlyph`, `CloudBadge`) сохранён,
 * поэтому 30+ мест вызова менять не пришлось.
 */
enum class CloudIconType {
    HOME, TASKS, ACHIEVEMENTS, HISTORY, GOAL, SCREEN_TIME,
    STREAK, BANK, SHOP_THEMES, SETTINGS, HONEST_CAT,
    CLOSET, ROOM, DIARY, GIFT,
    // Награды: монета, звезда, кубок — общие для магазина и капсул награды.
    COIN, STAR, TROPHY,
    // Иллюстрации экранов: камера доставки квеста и «предпросмотр» темы.
    CAMERA, EYE,
    // Утилитарные действия: подсказка, редактирование, удаление.
    INFO, PENCIL, TRASH,
    // Служебные глифы для статусов, закрытия и пустых состояний.
    LOCK, CHECK, CROSS, CELEBRATION
}

/**
 * Иконка раздела или задания.
 *
 * [compact] — вариант для нижней навигации: без собственной плашки
 * (её роль играет индикатор `NavigationBarItem`) и с цветом из
 * `LocalContentColor`, который задаёт сама панель. Так выбранная и
 * невыбранная вкладки автоматически получают контрастные цвета темы —
 * иконка остаётся объёмной, но меняет материал.
 */
@Composable
fun CloudStyleIcon(
    type: CloudIconType,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = null,
    compact: Boolean = false
) {
    val theme = LocalAppTheme.current
    val semantic = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(semantic),
        contentAlignment = Alignment.Center
    ) {
        if (!compact) {
            ClayIconPlate(theme = theme, modifier = Modifier.matchParentSize())
        }
        ClayIcon(
            type = type,
            size = size * if (compact) 0.94f else 0.68f,
            // Unspecified в compact-режиме означает «цвет панели по умолчанию»:
            // ClayIcon сам подставит акцент темы.
            baseColor = if (compact) LocalContentColor.current else clayIconBaseColor(theme)
        )
    }
}

/**
 * Глиф без плашки — для мест, где фон уже задан (бейджи, кружки дней,
 * заголовки с собственным акцентом). Цвет по умолчанию — тот же, что у
 * [CloudStyleIcon]: акцент, подмешанный к тексту на светлых темах.
 */
@Composable
fun CloudGlyph(
    type: CloudIconType,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val theme = LocalAppTheme.current
    val base = if (tint == Color.Unspecified) clayIconBaseColor(theme) else tint
    ClayIcon(
        type = type,
        modifier = modifier,
        size = size,
        baseColor = base,
        contentDescription = contentDescription
    )
}

/**
 * Капсула-«бейдж» для карточек и заголовков шторок детского раздела.
 * Плашку рисует сам [CloudStyleIcon], поэтому здесь задаётся только размер.
 */
@Composable
fun CloudBadge(
    type: CloudIconType,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    CloudStyleIcon(type = type, modifier = modifier, size = size)
}

// --- Облачные подложки для аватаров -------------------------------------
// Эти две функции остались от прежнего набора: их использует
// CloudAvatars для «облака» за маскотом.

private val CloudMiniFill = Color(0xFFFFFFFF)

/**
 * Пышное облако из пересекающихся кругов и «подушки» снизу
 * (координаты в сетке 0..100).
 */
internal fun DrawScope.drawCloudUnit(cx: Float, cy: Float, r: Float, fill: Color) {
    drawCircle(fill, r, Offset(cx, cy))
    drawCircle(fill, r * 0.72f, Offset(cx - r * 0.85f, cy + r * 0.28f))
    drawCircle(fill, r * 0.72f, Offset(cx + r * 0.85f, cy + r * 0.28f))
    drawRoundRect(
        color = fill,
        topLeft = Offset(cx - r * 1.15f, cy - r * 0.1f),
        size = Size(r * 2.3f, r * 1.05f),
        cornerRadius = CornerRadius(r * 0.55f)
    )
}

/** Маленькое облачко у нижнего края большой иконки. */
internal fun DrawScope.drawMiniCloudUnit(cx: Float, cy: Float, r: Float, outline: Color) {
    val fill = CloudMiniFill
    drawCircle(fill, r, Offset(cx, cy))
    drawCircle(fill, r * 0.7f, Offset(cx - r * 0.8f, cy + r * 0.3f))
    drawCircle(fill, r * 0.7f, Offset(cx + r * 0.8f, cy + r * 0.3f))
    drawRoundRect(
        color = fill,
        topLeft = Offset(cx - r * 1.1f, cy - r * 0.05f),
        size = Size(r * 2.2f, r * 0.95f),
        cornerRadius = CornerRadius(r * 0.5f),
        style = Stroke(width = 1.1f)
    )
    // Тонкий контур облачка
    drawCircle(outline.copy(alpha = 0.35f), r * 1.02f, Offset(cx, cy), style = Stroke(width = 0.8f))
}
