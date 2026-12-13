package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.contrastRatio

/**
 * Контур и подложка-облако аватара, выведенные из темы приложения.
 *
 * Раньше цвет контура был константой (`#090D16` для тёмных тем и
 * `#1E293B` для светлых), а подложка — акцентом с alpha 0.22. На части
 * тем маскот «пропадал»: тёмный контур на тёмной карточке и почти
 * прозрачное облако не давали силуэту отделиться от фона.
 *
 * Теперь оба цвета считаются функцией от темы с гарантией минимального
 * контраста (см. [ensureContrast]), поэтому правило проверяемо тестом
 * на всех темах сразу, без разглядывания скриншотов.
 */

/** Минимальный контраст подложки-облака к карточке: силуэт не сливается с фоном. */
const val AVATAR_BACKDROP_MIN_CONTRAST = 1.18f

/** Минимальный контраст контура к подложке облака: черты лица читаются. */
const val AVATAR_OUTLINE_MIN_CONTRAST = 1.6f

private val CloudBackdropLight = Color(0xFFBFEAF5)
private val AvatarOutlineLight = Color(0xFF1E293B)
private val AvatarOutlineDark = Color(0xFF090D16)

/** Подложка-облако под персонажем: на тёмных темах — акцентная, на светлых — голубая. */
fun avatarCloudBackdrop(theme: AppThemeConfig): Color {
    val base = if (theme.isDark) {
        blendColor(theme.cardBackground, theme.accent, 0.26f)
    } else {
        CloudBackdropLight
    }
    // Карточки некоторых тем полупрозрачные — облако должно быть плотным,
    // иначе контраст «плывёт» от содержимого под карточкой.
    return ensureContrast(base, theme.cardBackground, AVATAR_BACKDROP_MIN_CONTRAST)
        .copy(alpha = 1f)
}

/** Контур персонажа с гарантированным контрастом к подложке облака. */
fun avatarOutlineColor(theme: AppThemeConfig): Color =
    ensureContrast(
        color = if (theme.isDark) AvatarOutlineDark else AvatarOutlineLight,
        against = avatarCloudBackdrop(theme),
        minRatio = AVATAR_OUTLINE_MIN_CONTRAST
    )

/** Нужен ли светлый ореол вокруг облака (только на тёмных темах). */
fun avatarCloudHaloAlpha(theme: AppThemeConfig): Float = if (theme.isDark) 0.07f else 0f

/** Выполняется ли инвариант читаемости маскота на теме. Используется в тестах и превью. */
fun isAvatarReadableOnTheme(theme: AppThemeConfig): Boolean {
    val backdrop = avatarCloudBackdrop(theme)
    return contrastRatio(backdrop, theme.cardBackground) >= AVATAR_BACKDROP_MIN_CONTRAST &&
        contrastRatio(avatarOutlineColor(theme), backdrop) >= AVATAR_OUTLINE_MIN_CONTRAST
}

/**
 * Подтягивает контраст [color] к [against] минимум до [minRatio],
 * сдвигая цвет к белому (если фон тёмный) или к чёрному (если светлый).
 *
 * Восемь шагов по 1/8 — компромисс: гарантирует результат и при этом
 * не уводит цвет далеко от исходного художественного тона.
 */
fun ensureContrast(color: Color, against: Color, minRatio: Float): Color {
    if (contrastRatio(color, against) >= minRatio) return color
    val target = if (against.luminance() > 0.5f) Color.Black else Color.White
    var candidate = color
    for (step in 1..8) {
        candidate = blendColor(color, target, step / 8f)
        if (contrastRatio(candidate, against) >= minRatio) return candidate
    }
    return candidate
}
