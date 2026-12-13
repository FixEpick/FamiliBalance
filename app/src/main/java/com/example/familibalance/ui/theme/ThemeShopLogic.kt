package com.example.familibalance.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/** Тема по умолчанию — первая бесплатная тема приложения. */
const val DEFAULT_THEME_ID = "COSMIC_BLUE"

/**
 * Коэффициент контраста по WCAG: 1..21.
 * 4.5 — минимум для обычного текста, 3.0 — для крупного.
 */
fun contrastRatio(foreground: Color, background: Color): Float {
    val lighter = max(foreground.luminance(), background.luminance())
    val darker = min(foreground.luminance(), background.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

/** Контраст основного текста на карточке темы. */
fun AppThemeConfig.primaryTextContrast(): Float =
    contrastRatio(primaryText, cardBackground)

/** Контраст вторичного текста на карточке темы. */
fun AppThemeConfig.secondaryTextContrast(): Float =
    contrastRatio(secondaryText, cardBackground)

/** Контраст текста на акцентной кнопке. */
fun AppThemeConfig.accentTextContrast(): Float =
    contrastRatio(onAccentText, accent)

/** Контраст основного текста на фоне темы. */
fun AppThemeConfig.backgroundTextContrast(): Float =
    contrastRatio(primaryText, background)

/** Контраст вторичного текста на фоне темы. */
fun AppThemeConfig.secondaryBackgroundContrast(): Float =
    contrastRatio(secondaryText, background)

/** Тема по умолчанию. */
fun defaultAppTheme(): AppThemeConfig = getThemeById(DEFAULT_THEME_ID)

/** Совпадает ли тема с темой по умолчанию. */
fun isDefaultTheme(themeId: String?): Boolean = themeId == DEFAULT_THEME_ID
