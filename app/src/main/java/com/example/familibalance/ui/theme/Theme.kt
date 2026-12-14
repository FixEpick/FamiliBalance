package com.example.familibalance.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

data class AppThemePalette(
    val id: String,
    val primaryNeon: Color,
    val secondaryNeon: Color
)

private fun paletteForTheme(config: AppThemeConfig) = AppThemePalette(
    id = config.id,
    primaryNeon = config.accent,
    // Это реальный второй цвет темы, а не тот же акцент с прозрачностью:
    // от него зависят конфетти, взрывы частиц и hero-градиент.
    secondaryNeon = config.accentSecondary
)

/**
 * Легаси-палитра неоновых акцентов для компонентов, которые ещё
 * используют LocalAppPalette. Строится из AppThemeConfig: primary —
 * акцент темы, secondary — его приглушённая версия.
 */
val LocalAppPalette = compositionLocalOf { paletteForTheme(AllAppThemes.first()) }

/** Длительность перекраски палитры при смене темы (мс). */
private const val THEME_COLOR_ANIM_MS = 220

@Composable
fun FamiliBalanceTheme(
    themeId: String = "COSMIC_BLUE",
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Отключаем динамические цвета, чтобы не ломать нашу тему
    content: @Composable () -> Unit
) {
    val baseConfig = getThemeById(themeId)
    // Фактическая тёмность определяется темой, а не системной настройкой.
    val useDark = baseConfig.isDark

    // Плавно перекрашиваем поверхности и акцент. Текст оставляем целевым
    // сразу: промежуточный серый текст на сером фоне был бы нечитаемым.
    // Длительность одна для всех цветов: палитра меняется целиком,
    // поэтому все вкладки перерисовываются одновременно, без «отстающих».
    val animatedBackground by animateColorAsState(
        targetValue = baseConfig.background,
        animationSpec = tween(THEME_COLOR_ANIM_MS),
        label = "themeBackground"
    )
    val animatedBackgroundEnd by animateColorAsState(
        targetValue = baseConfig.backgroundGradientEnd,
        animationSpec = tween(THEME_COLOR_ANIM_MS),
        label = "themeBackgroundEnd"
    )
    val animatedCardBackground by animateColorAsState(
        targetValue = baseConfig.cardBackground,
        animationSpec = tween(THEME_COLOR_ANIM_MS),
        label = "themeCardBackground"
    )
    val animatedCardBorder by animateColorAsState(
        targetValue = baseConfig.cardBorder,
        animationSpec = tween(THEME_COLOR_ANIM_MS),
        label = "themeCardBorder"
    )
    val animatedAccent by animateColorAsState(
        targetValue = baseConfig.accent,
        animationSpec = tween(THEME_COLOR_ANIM_MS),
        label = "themeAccent"
    )
    // Второй акцент раньше переключался мгновенно — hero-градиент,
    // конфетти и фоновые пятна отставали от остальной темы.
    val animatedAccentSecondary by animateColorAsState(
        targetValue = baseConfig.accentSecondary,
        animationSpec = tween(THEME_COLOR_ANIM_MS),
        label = "themeAccentSecondary"
    )
    val config = baseConfig.copy(
        background = animatedBackground,
        backgroundGradientEnd = animatedBackgroundEnd,
        cardBackground = animatedCardBackground,
        cardBorder = animatedCardBorder,
        accent = animatedAccent,
        accentSecondary = animatedAccentSecondary
    )

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = config.accent,
            onPrimary = config.onAccentText,
            secondary = config.accent,
            tertiary = config.backgroundGradientEnd,
            background = config.background,
            surface = config.cardBackground
        )
    } else {
        lightColorScheme(
            primary = config.accent,
            onPrimary = config.onAccentText,
            secondary = config.accent,
            tertiary = config.backgroundGradientEnd,
            background = config.background,
            surface = config.cardBackground
        )
    }

    // Иконки системных баров должны контрастировать с фоном.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                // SystemStatusBarScrim теперь берёт цвет из темы: в тёмных
                // темах он тёмно-синий (светлые иконки), в светлых — цвет
                // шапки (тёмные иконки). Флаг должен следовать за темой,
                // иначе часы и батарея пропадают.
                isAppearanceLightStatusBars = !config.isDark
                // Навигационная панель прозрачная — там ориентируемся на тему.
                isAppearanceLightNavigationBars = !config.isDark
            }
            // API < 35: красим системный статус-бар в цвет шапки темы, иначе
            // между полосой системы и верхней панелью виден шов чужого цвета
            // (а на светлой теме белые часы на светлом фоне не читались).
            // На API 35+ значение игнорируется — там полосу рисует SystemStatusBarScrim().
            @Suppress("DEPRECATION")
            window.statusBarColor = config.statusBarColor.toArgb()
        }
    }

    CompositionLocalProvider(
        LocalAppTheme provides config,
        LocalAppPalette provides paletteForTheme(config)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
