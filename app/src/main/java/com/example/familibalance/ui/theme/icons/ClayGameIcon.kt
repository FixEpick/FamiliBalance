package com.example.familibalance.ui.theme.icons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.LocalAppTheme

/**
 * «Глиняный» набор для игровых и служебных иконок (`GameIconType`).
 *
 * Раньше здесь были Material Symbols: единый контурный стиль, но рядом
 * с объёмными маскотами и иконками разделов они выглядели как тонкие
 * пиктограммы из системного шрифта. Теперь оба набора рисуются одним
 * движком (`ClayIconCanvas`), поэтому онбординг, авторизация, кнопки
 * и карточки выглядят как одна игра.
 *
 * Часть типов переиспользует готовые рисунки разделов (`Book` → дневник,
 * `Gift` → подарок, `Palette` → палитра, `Lock` → замок, `Settings` →
 * шестерёнка, `Hourglass` → песочные часы, `Schedule` → часы): один
 * смысл — один рисунок, иначе набор «расползается» по стилю.
 */

/**
 * Утилитарные типы: органы управления в полях и кнопках (14–24 dp).
 * Рисуются без глянцевого блика — плотный силуэт с контуром читаемее.
 */
internal fun GameIconType.isUtilityGlyph(): Boolean = when (this) {
    GameIconType.ArrowBack,
    GameIconType.ArrowForward,
    GameIconType.Eye,
    GameIconType.EyeOff,
    GameIconType.Refresh,
    GameIconType.Language,
    GameIconType.Warning,
    GameIconType.List -> true
    else -> false
}

/** Диспетчер: тип игровой иконки → «глиняная» реализация. */
internal fun DrawScope.drawClayGameIcon(type: GameIconType, style: ClayIconStyle) {
    when (type) {
        GameIconType.Rocket -> drawRocketIcon(style)
        GameIconType.List -> drawListIcon(style)
        GameIconType.Gamepad -> drawGamepadIcon(style)
        GameIconType.Family -> drawFamilyIcon(style)
        GameIconType.Coin -> drawCoinIcon(style)
        GameIconType.Trophy -> drawTrophyIcon(style)
        GameIconType.Book -> drawDiaryIcon(style)
        GameIconType.Gift -> drawGiftIcon(style)
        GameIconType.Palette -> drawShopThemesIcon(style)
        GameIconType.Phone -> drawPhoneIcon(style)
        GameIconType.Lock -> drawLockIcon(style)
        GameIconType.Schedule -> drawHistoryIcon(style)
        GameIconType.ArrowBack -> drawArrowIcon(style, forward = false)
        GameIconType.ArrowForward -> drawArrowIcon(style, forward = true)
        GameIconType.Language -> drawGlobeIcon(style)
        GameIconType.Star -> drawStarIcon(style)
        GameIconType.Hourglass -> drawScreenTimeIcon(style)
        GameIconType.Person -> drawPersonIcon(style)
        GameIconType.Settings -> drawSettingsIcon(style)
        GameIconType.Eye -> drawEyeIcon(style, crossedOut = false)
        GameIconType.EyeOff -> drawEyeIcon(style, crossedOut = true)
        GameIconType.Warning -> drawWarningIcon(style)
        GameIconType.Refresh -> drawRefreshIcon(style)
    }
}

/**
 * Объёмная игровая иконка.
 *
 * [tint] = [Color.Unspecified] — цвет из темы. Явный цвет передают
 * кнопки и капсулы награды (например, монета в цвет акцента), поэтому
 * иконка остаётся «своей» внутри акцентной плашки.
 */
@Composable
fun ClayGameIcon(
    type: GameIconType,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val theme = LocalAppTheme.current
    val style = remember(theme, tint, size, type) {
        clayIconStyle(
            theme = theme,
            baseColor = tint,
            sizeDp = size.value,
            showGloss = !type.isUtilityGlyph()
        )
    }
    ClayIconCanvas(
        modifier = modifier,
        size = size,
        contentDescription = contentDescription
    ) {
        drawClayGameIcon(type, style)
    }
}
