package com.example.familibalance.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.familibalance.R

enum class BackgroundPattern { STARS, CYBER_GRID, CLOUDS, PIXELS, CANDY, DRAGON_SCALES, SUN_RAYS, PLANETS }

/**
 * Правило разблокировки темы в «Магазине тем».
 * Достижения матчатся по заголовку: id достижений генерируются
 * случайным UUID при создании профиля и не являются стабильным ключом.
 */
sealed interface ThemeUnlockRule {
    /** Доступна сразу, без условий. */
    data object Free : ThemeUnlockRule
    /** Покупка за монеты с баланса ребёнка. */
    data class Paid(val price: Int) : ThemeUnlockRule
    /** Открывается автоматически при заявке (isClaimed) достижения с таким заголовком. */
    data class Achievement(val achievementTitle: String, @StringRes val titleRes: Int) : ThemeUnlockRule
    /** Открывается автоматически при достижении минимального уровня. */
    data class Level(val minLevel: Int) : ThemeUnlockRule
}

/**
 * Полное описание темы.
 *
 * Помимо цветов тема задаёт *характер*:
 * [accentSecondary] — второй оттенок для градиентов и свечений (без него
 * все темы выглядели монохромными);
 * [patternAlpha] — плотность фонового узора (0 — авто по тёмности);
 * [cornerScale] — характер скруглений (пиксельные темы — строгие,
 * «пузырьковые» — круглее). Ноль новых ассетов: только токены.
 */
data class AppThemeConfig(
    val id: String,
    val title: String,
    @StringRes val titleRes: Int = 0,
    val isDark: Boolean,
    val background: Color,
    val backgroundGradientEnd: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    /** Второй акцент: середина градиентов, второе световое пятно, конфетти. */
    val accentSecondary: Color = accent,
    val onAccentText: Color,
    val pattern: BackgroundPattern,
    /** Плотность узора фона; 0 — взять [resolvedPatternAlpha] по тёмности. */
    val patternAlpha: Float = 0f,
    /** Множитель радиуса скруглений: 0.42 — почти прямые углы, 1.25 — «пузыри». */
    val cornerScale: Float = 1f,
    val unlockRule: ThemeUnlockRule = ThemeUnlockRule.Free
)

/**
 * Второй уровень поверхности: нижние шторки и вложенные блоки.
 *
 * Раньше шторки рисовались тем же цветом, что и фон экрана, и «прилипали»
 * к нему. Теперь поверхность чуть отличена от фона: в тёмных темах светлее
 * (ближе к источнику света), в светлых — наоборот, чуть темнее.
 */
val AppThemeConfig.surfaceElevated: Color
    get() = if (isDark) {
        lerp(background, Color.White, 0.06f)
    } else {
        lerp(background, Color.Black, 0.03f)
    }

/** Итоговая плотность узора: явное значение темы или авто по тёмности. */
val AppThemeConfig.resolvedPatternAlpha: Float
    get() = if (patternAlpha > 0f) patternAlpha else if (isDark) 0.10f else 0.07f

val AllAppThemes = listOf(
    AppThemeConfig(
        id = "COSMIC_BLUE",
        title = "Космический синий",
        titleRes = R.string.theme_name_cosmic_blue,
        isDark = true,
        background = Color(0xFF0B0F19),
        backgroundGradientEnd = Color(0xFF161D36),
        cardBackground = Color(0xFF131B33),
        cardBorder = Color(0xFF2A3A5F),
        primaryText = Color(0xFFF1F5F9),
        secondaryText = Color(0xFF94A3B8),
        accent = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF818CF8),
        onAccentText = Color(0xFF090D16),
        pattern = BackgroundPattern.STARS,
        unlockRule = ThemeUnlockRule.Free
    ),
    AppThemeConfig(
        id = "CYBER_NEON",
        title = "Кибер-неон",
        titleRes = R.string.theme_name_cyber_neon,
        isDark = true,
        background = Color(0xFF090D16),
        backgroundGradientEnd = Color(0xFF131B2E),
        cardBackground = Color(0xFF101828),
        cardBorder = Color(0xFF1E3A4A),
        primaryText = Color(0xFFE2E8F0),
        secondaryText = Color(0xFF7DD3FC),
        accent = Color(0xFF00F5D4),
        accentSecondary = Color(0xFFFF2E93),
        onAccentText = Color(0xFF090D16),
        pattern = BackgroundPattern.CYBER_GRID,
        patternAlpha = 0.11f,
        // Техно: скругления острее, узор плотнее.
        cornerScale = 0.75f,
        unlockRule = ThemeUnlockRule.Paid(price = 150)
    ),
    AppThemeConfig(
        id = "GALAXY_SUNSET",
        title = "Галактический закат",
        titleRes = R.string.theme_name_galaxy_sunset,
        isDark = true,
        background = Color(0xFF1A0B2E),
        backgroundGradientEnd = Color(0xFF2E1042),
        cardBackground = Color(0xD926123D),
        // Рамка была #581C87 — контраст к карточке ~1.5, граница не читалась.
        cardBorder = Color(0xFF7E22CE),
        primaryText = Color(0xFFFAF5FF),
        secondaryText = Color(0xFFD8B4FE),
        accent = Color(0xFFF43F5E),
        accentSecondary = Color(0xFFA855F7),
        onAccentText = Color(0xFF1A0B2E),
        pattern = BackgroundPattern.PLANETS,
        unlockRule = ThemeUnlockRule.Paid(price = 250)
    ),
    AppThemeConfig(
        id = "GOLDEN_DRAGON",
        title = "Золотой дракон",
        titleRes = R.string.theme_name_golden_dragon,
        isDark = true,
        background = Color(0xFF18120B),
        backgroundGradientEnd = Color(0xFF291D10),
        cardBackground = Color(0xD9241A10),
        cardBorder = Color(0xFF78350F),
        primaryText = Color(0xFFFFFBEB),
        secondaryText = Color(0xFFD6C7B2),
        accent = Color(0xFFF59E0B),
        accentSecondary = Color(0xFFEF4444),
        onAccentText = Color(0xFF18120B),
        pattern = BackgroundPattern.DRAGON_SCALES,
        unlockRule = ThemeUnlockRule.Achievement(
            achievementTitle = "Босс Первой Парты",
            titleRes = R.string.sys_ach_diary_10_title
        )
    ),
    AppThemeConfig(
        id = "CLOUD_LIGHT",
        title = "Облачный день",
        titleRes = R.string.theme_name_cloud_light,
        isDark = false,
        background = Color(0xFFEFF6FF),
        backgroundGradientEnd = Color(0xFFDBEAFE),
        cardBackground = Color(0xFFFFFFFF),
        cardBorder = Color(0xFFBFDBFE),
        primaryText = Color(0xFF0F172A),
        secondaryText = Color(0xFF475569),
        accent = Color(0xFF2563EB),
        accentSecondary = Color(0xFF7DD3FC),
        onAccentText = Color(0xFFFFFFFF),
        pattern = BackgroundPattern.CLOUDS,
        unlockRule = ThemeUnlockRule.Free
    ),
    AppThemeConfig(
        id = "PIXEL_CRAFT",
        title = "Пиксель-крафт",
        titleRes = R.string.theme_name_pixel_craft,
        isDark = false,
        background = Color(0xFFECFDF5),
        backgroundGradientEnd = Color(0xFFD1FAE5),
        // Светлые темы раньше все были с белыми карточками — теперь у каждой свой тон.
        cardBackground = Color(0xFFF5FEF9),
        // #A7F3D0 давал контраст 1.25 к карточке — граница не читалась.
        cardBorder = Color(0xFF6EE7B7),
        primaryText = Color(0xFF064E3B),
        secondaryText = Color(0xFF047857),
        accent = Color(0xFF10B981),
        accentSecondary = Color(0xFF06B6D4),
        onAccentText = Color(0xFF052E22),
        pattern = BackgroundPattern.PIXELS,
        patternAlpha = 0.08f,
        // Пиксель-стиль: почти прямые углы.
        cornerScale = 0.42f,
        unlockRule = ThemeUnlockRule.Paid(price = 150)
    ),
    AppThemeConfig(
        id = "BUBBLE_GUM",
        title = "Бабл-гам",
        titleRes = R.string.theme_name_bubble_gum,
        isDark = false,
        background = Color(0xFFFDF2F8),
        backgroundGradientEnd = Color(0xFFFCE7F3),
        cardBackground = Color(0xFFFFF7FB),
        cardBorder = Color(0xFFF9A8D4),
        primaryText = Color(0xFF500724),
        secondaryText = Color(0xFF831843),
        accent = Color(0xFFEC4899),
        accentSecondary = Color(0xFFA855F7),
        onAccentText = Color(0xFF2A0011),
        pattern = BackgroundPattern.CANDY,
        patternAlpha = 0.08f,
        // «Пузырьки»: всё максимально круглое.
        cornerScale = 1.25f,
        unlockRule = ThemeUnlockRule.Paid(price = 200)
    ),
    AppThemeConfig(
        id = "SUNNY_CITRUS",
        title = "Солнечный цитрус",
        titleRes = R.string.theme_name_sunny_citrus,
        isDark = false,
        background = Color(0xFFFFFBEB),
        backgroundGradientEnd = Color(0xFFFEF3C7),
        cardBackground = Color(0xFFFFFDF2),
        cardBorder = Color(0xFFFCD34D),
        primaryText = Color(0xFF451A03),
        secondaryText = Color(0xFF78350F),
        accent = Color(0xFFEA580C),
        accentSecondary = Color(0xFFFACC15),
        onAccentText = Color(0xFF2A0F02),
        pattern = BackgroundPattern.SUN_RAYS,
        unlockRule = ThemeUnlockRule.Achievement(
            achievementTitle = "Архитектор Уюта",
            titleRes = R.string.sys_ach_room_10_title
        )
    )
)

/** ID тем, доступных бесплатно по умолчанию (по одной в каждой группе). */
val DefaultUnlockedThemeIds: List<String> =
    AllAppThemes.filter { it.unlockRule is ThemeUnlockRule.Free }.map { it.id }

/**
 * Доступна ли тема профилю: бесплатная, уже купленная/выданная
 * (id в unlockedThemes) или привязанное достижение заявлено.
 */
fun AppThemeConfig.isThemeUnlocked(
    unlockedThemes: List<String>,
    claimedAchievementTitles: Set<String>
): Boolean {
    if (unlockRule is ThemeUnlockRule.Free) return true
    if (id in unlockedThemes) return true
    val ach = unlockRule as? ThemeUnlockRule.Achievement ?: return false
    return ach.achievementTitle in claimedAchievementTitles
}

/** ID тем, которые открываются заявленными (isClaimed) достижениями. */
fun achievementThemeIds(claimedAchievementTitles: Set<String>): Set<String> =
    AllAppThemes.mapNotNull { theme ->
        val rule = theme.unlockRule as? ThemeUnlockRule.Achievement ?: return@mapNotNull null
        if (rule.achievementTitle in claimedAchievementTitles) theme.id else null
    }.toSet()

/**
 * Цвет системной полосы статус-бара для темы: совпадает с верхней
 * панелью приложения (cardBackground), а если карточки темы
 * полупрозрачные — с фоном экрана.
 *
 * Один и тот же цвет ставят и SystemStatusBarScrim (Compose), и
 * FamiliBalanceTheme через window.statusBarColor (API < 35), поэтому
 * между системной полосой и шапкой нет шва из чужого цвета.
 */
val AppThemeConfig.statusBarColor: Color
    get() = if (cardBackground.alpha >= 1f) cardBackground else background

val LocalAppTheme = staticCompositionLocalOf { AllAppThemes.first() }

fun getThemeById(id: String?): AppThemeConfig =
    AllAppThemes.firstOrNull { it.id == id } ?: AllAppThemes.first()
