package com.example.familibalance.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Единый набор иллюстративных иконок детского раздела.
 *
 * Раньше здесь рисовались собственные «облачные» картинки на Canvas.
 * На мелких размерах (26 dp в навигации) они превращались в кашу, а на
 * светлых темах пастельные заливки сливались с карточкой — иконки
 * «исчезали». Набор переработан: теперь это контурные векторные глифы
 * на акцентной плашке, цвет которой выводится из темы. Такие иконки
 * одинаково читаются в светлой и тёмной теме и не зависят от размера.
 */
enum class CloudIconType {
    HOME, TASKS, ACHIEVEMENTS, HISTORY, GOAL, SCREEN_TIME,
    STREAK, BANK, SHOP_THEMES, SETTINGS, HONEST_CAT,
    CLOSET, ROOM, DIARY, GIFT,
    // Служебные глифы для статусов и пустых состояний.
    LOCK, CHECK, CELEBRATION
}

/** Векторный глиф для типа иконки. */
private fun vectorFor(type: CloudIconType): ImageVector = when (type) {
    CloudIconType.HOME -> Icons.Filled.Home
    CloudIconType.TASKS -> Icons.Filled.Checklist
    CloudIconType.ACHIEVEMENTS -> Icons.Filled.EmojiEvents
    CloudIconType.HISTORY -> Icons.Filled.History
    CloudIconType.GOAL -> Icons.Filled.Flag
    CloudIconType.SCREEN_TIME -> Icons.Filled.HourglassEmpty
    CloudIconType.STREAK -> Icons.Filled.LocalFireDepartment
    CloudIconType.BANK -> Icons.Filled.Savings
    CloudIconType.SHOP_THEMES -> Icons.Filled.Palette
    CloudIconType.SETTINGS -> Icons.Filled.Settings
    CloudIconType.HONEST_CAT -> Icons.Filled.Pets
    CloudIconType.CLOSET -> Icons.Filled.Checkroom
    CloudIconType.ROOM -> Icons.Filled.Bed
    CloudIconType.DIARY -> Icons.Filled.Book
    CloudIconType.GIFT -> Icons.Filled.CardGiftcard
    CloudIconType.LOCK -> Icons.Filled.Lock
    CloudIconType.CHECK -> Icons.Filled.Check
    CloudIconType.CELEBRATION -> Icons.Filled.Celebration
}

/**
 * Иконка раздела или задания.
 *
 * [compact] — вариант для нижней навигации: без собственной плашки
 * (её роль играет индикатор `NavigationBarItem`) и с цветом из
 * `LocalContentColor`, который задаёт сама панель. Так выбранная и
 * невыбранная вкладки автоматически получают контрастные цвета темы.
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
    // На светлых темах акцент подмешиваем к цвету текста: чистый акцент
    // (например, изумрудный) на белой карточке слишком бледный для глифа.
    val glyphColor = if (theme.isDark) {
        theme.accent
    } else {
        lerp(theme.accent, theme.primaryText, 0.25f)
    }
    val plateColor = theme.accent.copy(alpha = if (theme.isDark) 0.18f else 0.12f)
    val semantic = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(semantic)
            .then(
                if (compact) {
                    Modifier
                } else {
                    Modifier
                        .clip(RoundedCornerShape(size * 0.30f))
                        .background(plateColor)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vectorFor(type),
            contentDescription = null,
            // Unspecified — берём цвет из панели (выбранная/невыбранная вкладка).
            tint = if (compact) Color.Unspecified else glyphColor,
            modifier = Modifier.size(size * if (compact) 0.94f else 0.62f)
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
    val color = if (tint == Color.Unspecified) {
        if (theme.isDark) theme.accent else lerp(theme.accent, theme.primaryText, 0.25f)
    } else {
        tint
    }
    Icon(
        imageVector = vectorFor(type),
        contentDescription = contentDescription,
        tint = color,
        modifier = modifier.size(size)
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
