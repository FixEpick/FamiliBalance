package com.example.familibalance.ui.theme.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.fixIconFor
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.avatar.blendColor

/**
 * Единая точка входа для «глиняных» иконок.
 *
 * Здесь диспетчер, общий холст и composable-обёртки: сама геометрия живёт
 * в `ClayIconsNavigation.kt`, `ClayIconsLife.kt`, `ClayIconsMarks.kt`,
 * `ClayIconsUtility.kt`, `ClayIconsPlay.kt` и `ClayIconsTreasure.kt`
 * (по 6–7 иконок на файл — лимит 300–400 строк из `AGENTS.md` §3).
 *
 * Все иконки рисуются в собственной системе координат 100×100 и затем
 * масштабируются под нужный размер — как персонажи в `CloudAvatars.kt`.
 */

/**
 * Утилитарные типы: стрелки, «глаз», «обновить». Рисуются без блика —
 * в поле ввода на 16 dp блеск мешает узнаваемости.
 */
internal fun CloudIconType.isUtilityGlyph(): Boolean = when (this) {
    CloudIconType.EYE,
    CloudIconType.INFO,
    CloudIconType.PENCIL,
    CloudIconType.TRASH -> true
    else -> false
}

/** Диспетчер набора разделов: тип иконки → её «глиняная» реализация. */
internal fun DrawScope.drawClayIcon(type: CloudIconType, style: ClayIconStyle) {
    when (type) {
        CloudIconType.HOME -> drawHomeIcon(style)
        CloudIconType.TASKS -> drawTasksIcon(style)
        CloudIconType.ACHIEVEMENTS -> drawAchievementsIcon(style)
        CloudIconType.HISTORY -> drawHistoryIcon(style)
        CloudIconType.GOAL -> drawGoalIcon(style)
        CloudIconType.SCREEN_TIME -> drawScreenTimeIcon(style)
        CloudIconType.STREAK -> drawStreakIcon(style)
        CloudIconType.BANK -> drawBankIcon(style)
        CloudIconType.CLOSET -> drawClosetIcon(style)
        CloudIconType.ROOM -> drawRoomIcon(style)
        CloudIconType.DIARY -> drawDiaryIcon(style)
        CloudIconType.GIFT -> drawGiftIcon(style)
        CloudIconType.SETTINGS -> drawSettingsIcon(style)
        CloudIconType.SHOP_THEMES -> drawShopThemesIcon(style)
        CloudIconType.HONEST_CAT -> drawHonestCatIcon(style)
        CloudIconType.COIN -> drawCoinIcon(style)
        CloudIconType.STAR -> drawStarIcon(style)
        CloudIconType.TROPHY -> drawTrophyIcon(style)
        CloudIconType.CAMERA -> drawCameraIcon(style)
        CloudIconType.EYE -> drawEyeIcon(style, crossedOut = false)
        CloudIconType.INFO -> drawInfoIcon(style)
        CloudIconType.PENCIL -> drawPencilIcon(style)
        CloudIconType.TRASH -> drawTrashIcon(style)
        CloudIconType.LOCK -> drawLockIcon(style)
        CloudIconType.CHECK -> drawCheckIcon(style)
        CloudIconType.CROSS -> drawCrossIcon(style)
        CloudIconType.CELEBRATION -> drawCelebrationIcon(style)
    }
}

/**
 * Общий холст иконки: центрирует сетку 100×100 и масштабирует её
 * под размер слота. Вынесено, чтобы `ClayIcon` и `ClayGameIcon`
 * не дублировали математику масштаба.
 */
@Composable
internal fun ClayIconCanvas(
    modifier: Modifier = Modifier,
    size: Dp,
    contentDescription: String? = null,
    draw: DrawScope.() -> Unit
) {
    val semantic = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.then(semantic).size(size)) {
        val unit = this.size.minDimension / 100f
        val dx = (this.size.width - 100f * unit) / 2f
        val dy = (this.size.height - 100f * unit) / 2f
        withTransform({
            translate(dx, dy)
            scale(unit, unit, Offset.Zero)
        }) {
            draw()
        }
    }
}

/**
 * Объёмная иконка раздела.
 *
 * Сначала пробуем растровый набор (`fix_missing_icons` /
 * `fix_all_icons_complete`): если для типа есть иконка, рисуем её —
 * это основной путь для всего UI. Векторная отрисовка осталась
 * fallback-ом для типов без растра (`CELEBRATION`) и для случаев,
 * когда градиентная иконка обязана быть перекрашена в `baseColor`.
 *
 * [baseColor] = [Color.Unspecified] — цвет берётся из темы. Явный цвет
 * передают `CloudGlyph(tint = ...)` и другие места, где иконка обязана
 * совпадать по цвету с текстом: для моно-версий он применяется через
 * `ColorFilter.tint`, для цветных — игнорируется.
 */
@Composable
fun ClayIcon(
    type: CloudIconType,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    baseColor: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val fixType = fixIconFor(type)
    if (fixType != null) {
        FixIcon(
            type = fixType,
            modifier = modifier,
            size = size,
            tint = baseColor,
            contentDescription = contentDescription
        )
        return
    }

    val theme = LocalAppTheme.current
    // Стиль зависит только от темы, цвета и размера — пересчитываем
    // его при изменении любого из них, а не на каждый кадр.
    val style = remember(theme, baseColor, size, type) {
        clayIconStyle(
            theme = theme,
            baseColor = baseColor,
            sizeDp = size.value,
            showGloss = !type.isUtilityGlyph()
        )
    }
    ClayIconCanvas(
        modifier = modifier,
        size = size,
        contentDescription = contentDescription
    ) {
        drawClayIcon(type, style)
    }
}

/**
 * Плашка под иконку: приподнятая «глиняная» плитка вместо прежней
 * плоской заливки акцентом с прозрачностью.
 *
 * Основа — смесь фона карточки и акцента темы: плашка держит иконку
 * на любом фоне, но не превращается во второе цветовое пятно.
 */
@Composable
internal fun ClayIconPlate(
    theme: AppThemeConfig,
    modifier: Modifier = Modifier
) {
    val base = blendColor(
        from = theme.cardBackground,
        to = theme.accent,
        fraction = if (theme.isDark) 0.22f else 0.14f
    )
    val shade = clayIconShade(base)
    val outline = theme.accent.copy(alpha = 0.30f)
    Canvas(modifier = modifier) {
        drawClayPlate(shade = shade, outline = outline)
    }
}
