package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.GoldBright
import com.example.familibalance.ui.theme.avatar.ClayShade
import com.example.familibalance.ui.theme.avatar.avatarOutlineColor
import com.example.familibalance.ui.theme.avatar.blendColor
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.ensureContrast
import com.example.familibalance.ui.theme.avatar.perceivedLuminance
import com.example.familibalance.ui.theme.design.ClayGeometry
import com.example.familibalance.ui.theme.design.ClayMaterials
import kotlin.math.abs

/**
 * Стиль «глиняных» иконок разделов — тот же материал и тот же свет,
 * что у аватаров (claymorphism), но применимый к любому цвету-основе.
 *
 * Зачем отдельный слой: раньше иконки интерфейса были Material-глифами
 * на плоской акцентной плашке, и рядом с объёмными маскотами выглядели
 * как «наклейки из другой игры». Теперь иконка рисуется объёмом и
 * красится из темы, поэтому:
 * 1. свет всегда сверху-слева — иконка и аватар читаются как один набор;
 * 2. цвет-основа параметризован: навигация передаёт цвет выбранной/
 *    невыбранной вкладки, магазин — акцент темы;
 * 3. детализация зависит от dp, а не от плотности экрана (как у аватаров).
 *
 * Вся математика ниже — чистые функции над [Color]/[AppThemeConfig],
 * поэтому покрывается обычными JVM-тестами (`ClayIconStyleTest`).
 */

/** Порог, с которого тонкие штрихи иконки различимы на экране. */
const val ICON_FINE_DETAIL = 0.45f

/** Порог «тактильной» фактуры: фаски, контактные тени, двойные блики. */
const val ICON_TACTILE_DETAIL = 0.80f

/**
 * Минимальный контраст материала иконки к карточке.
 * Ниже этого иконка «проваливается» на светлых темах (историческая
 * проблема набора: пастельная заливка на белой карточке).
 */
const val ICON_BASE_MIN_CONTRAST = 1.35f

/** Минимальная разница яркости основного и вторичного материала иконки. */
const val ICON_ACCENT_MIN_DELTA = 0.12f

/**
 * Параметры рендера одной иконки.
 *
 * [shade] — основной материал (корпус, книга, коробка),
 * [accent] — второй материал (крыша, лента, пламя, ободок).
 * Оба — [ClayShade], то есть тройка «блик / основной тон / тень».
 */
data class ClayIconStyle(
    val shade: ClayShade,
    val accent: ClayShade,
    val outline: Color,
    val detail: Float = 1f,
    val strokeWidth: Float = ClayGeometry.OUTLINE_STROKE,
    /**
     * Глянцевый блик. Выключается у утилитарных иконок (стрелки, глаз,
     * «обновить», «язык»): в поле ввода на 14–18 dp блеск превращает
     * орган управления в «леденец» и мешает узнаваемости.
     */
    val showGloss: Boolean = true
) {
    /** Тонкие штрихи (галочки, строки текста, усы) — только на крупном размере. */
    val showFineDetails: Boolean get() = detail >= ICON_FINE_DETAIL

    /** Фактура: фаски и контактные тени — только на крупных карточках. */
    val showTactileDetails: Boolean get() = detail >= ICON_TACTILE_DETAIL

    /** На мелких размерах блик ярче: иначе объём «схлопывается» в пятно. */
    val glossBoost: Float get() = 1f + (1f - detail) * 0.35f

    /** Толщина линии с коэффициентом — для внутренних штрихов. */
    fun thin(scale: Float): Float = strokeWidth * scale

    /** Затемнённый вариант основного материала (дверь, скважина, ножки). */
    val shadeDark: ClayShade get() = clayShade(shade.dark)

    /** Осветлённый материал (страницы книги, подушка, циферблат). */
    val shadeLight: ClayShade get() = clayShade(shade.light)

    /** Осветлённый вторичный материал (блики, песок, шарик на древке). */
    val accentLight: ClayShade get() = clayShade(accent.light)
}

/**
 * Степень детализации по размеру в dp — та же шкала, что у аватаров
 * (`ClayGeometry.DETAIL_MIN_DP` … `DETAIL_RANGE_DP`).
 */
fun clayIconDetail(sizeDp: Float): Float =
    ((sizeDp - ClayGeometry.DETAIL_MIN_DP) / ClayGeometry.DETAIL_RANGE_DP).coerceIn(0f, 1f)

/**
 * Основной цвет иконки из темы.
 *
 * На светлых темах чистый акцент на белой карточке слишком бледный,
 * поэтому подмешиваем цвет текста — ровно как делал прежний `CloudStyleIcon`.
 */
fun clayIconBaseColor(theme: AppThemeConfig): Color {
    val base = if (theme.isDark) theme.accent else lerp(theme.accent, theme.primaryText, 0.25f)
    return ensureContrast(base, theme.cardBackground, ICON_BASE_MIN_CONTRAST)
}

/**
 * Вторичный цвет иконки из темы.
 *
 * Если второй акцент совпал по яркости с основным (в части тем
 * `accentSecondary` равен `accent`), объём «слипается»: крыша дома
 * и стены становятся одним пятном. В этом случае сдвигаем второй
 * материал к золотому — он читается на любой палитре.
 */
fun clayIconAccentColor(theme: AppThemeConfig): Color {
    val base = clayIconBaseColor(theme)
    val secondary = theme.accentSecondary
    val separated = if (abs(perceivedLuminance(secondary) - perceivedLuminance(base)) < ICON_ACCENT_MIN_DELTA) {
        blendColor(secondary, GoldBright, 0.55f)
    } else {
        secondary
    }
    return ensureContrast(separated, theme.cardBackground, ICON_BASE_MIN_CONTRAST)
}

/** Материал из одного цвета: блик и тень выводятся из профиля глины. */
fun clayIconShade(base: Color): ClayShade =
    clayShade(base, ClayMaterials.BASE.lightAmount, ClayMaterials.BASE.darkAmount)

/**
 * Полный стиль иконки для темы и размера.
 *
 * [baseColor] = [Color.Unspecified] — взять цвет из темы (обычный случай).
 * Явный цвет передают навигация (цвет выбранной/невыбранной вкладки)
 * и места, где иконка обязана быть приглушённой (`CloudGlyph(tint = ...)`).
 * В этом случае второй материал выводится из того же цвета: чужой
 * акцент рядом с серым замком смотрелся бы как дефект.
 */
fun clayIconStyle(
    theme: AppThemeConfig,
    baseColor: Color = Color.Unspecified,
    sizeDp: Float = 48f,
    showGloss: Boolean = true
): ClayIconStyle {
    val custom = baseColor != Color.Unspecified
    val base = if (custom) baseColor else clayIconBaseColor(theme)
    val accent = if (custom) {
        clayIconShade(lerp(base, Color.White, 0.42f))
    } else {
        clayIconShade(clayIconAccentColor(theme))
    }
    return ClayIconStyle(
        shade = clayIconShade(base),
        accent = accent,
        outline = avatarOutlineColor(theme),
        detail = clayIconDetail(sizeDp),
        showGloss = showGloss
    )
}
