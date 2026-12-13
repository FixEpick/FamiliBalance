package com.example.familibalance.ui.theme.design

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Пружина как данные: [dampingRatio] и [stiffness] — чистые Float,
 * поэтому тайминги и «упругость» проверяются юнит-тестами без Compose-рантайма.
 */
data class SpringSpec(
    val dampingRatio: Float,
    val stiffness: Float
) {
    /** Превращение в настоящую пружину Compose нужного типа. */
    fun <T> asSpec(): AnimationSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
}

/**
 * Единые тайминги интерфейса.
 *
 * Правило: всё интерактивное — на пружинах (даёт «глиняную» упругость),
 * всё фоновое (цвета, паттерны, затемнения) — ровными tween-кривыми.
 * Смешивать нельзя: пружина на цвете фона выглядит как «дрожание» экрана.
 */
object MotionTokens {

    // ---------- Пружины ----------

    /** Нажатие на карточку: быстро вниз, быстро обратно. */
    val TAP = SpringSpec(dampingRatio = 0.60f, stiffness = 900f)

    /** Выбор карточки: мягкий подъём до [SELECTED_SCALE] с лёгким отскоком. */
    val SELECT = SpringSpec(dampingRatio = 0.55f, stiffness = 380f)

    /** Появление галочки в углу карточки. */
    val BADGE = SpringSpec(dampingRatio = 0.45f, stiffness = 700f)

    /** Смена маскота на карточке баланса. */
    val MASCOT_SWAP = SpringSpec(dampingRatio = 0.60f, stiffness = 500f)

    /** Появление чипа «Предпросмотр». */
    val PREVIEW_BADGE = SpringSpec(dampingRatio = 0.50f, stiffness = 700f)

    /** Выезд шторки снизу («Новая цель», магазин стиля). */
    val SHEET = SpringSpec(dampingRatio = 0.82f, stiffness = 320f)

    // ---------- Длительности (мс) ----------

    /** Фон, карточки, обводки при смене темы. */
    const val THEME_COLOR_MS = 320

    /** Акцент, иконки, rim — быстрее фона, чтобы «догонять» его. */
    const val THEME_ACCENT_MS = 220

    /** Перекрещивание фонового паттерна. */
    const val PATTERN_FADE_MS = 400

    /** Волна-ореол вокруг выбранной карточки. */
    const val RIPPLE_MS = 420

    /** Появление/исчезновение маскота на карточке баланса. */
    const val MASCOT_FADE_MS = 260

    /** Один проход блика по чипу «Предпросмотр». */
    const val SHIMMER_MS = 700

    /** Затемнение фона модалки. */
    const val SCRIM_MS = 200

    /** Закрытие модалок — быстрее открытия. */
    const val EXIT_MS = 160

    /** Каскад полей формы. */
    const val STAGGER_MS = 28
    const val STAGGER_STEPS = 6

    /** «Отказ»: карточка дёргается, если не хватает монет. */
    const val SHAKE_MS = 240

    /** Моргание маскота: закрытие / открытие. */
    const val BLINK_CLOSE_MS = 120
    const val BLINK_OPEN_MS = 90

    /** Смена темы при включённом reduced motion — без «телепорта». */
    const val REDUCED_FADE_MS = 160

    // ---------- Масштабы и амплитуды ----------

    /** Сжатие карточки при нажатии. */
    const val TAP_SCALE = 0.96f

    /** Закрытая карточка «не нажимается» — сжимаем мягче. */
    const val TAP_SCALE_LOCKED = 0.98f

    /** Насколько выбранная карточка крупнее остальных. */
    const val SELECTED_SCALE = 1.06f

    /** Ореол выбора: от какого и до какого масштаба растёт. */
    const val RIPPLE_SCALE_FROM = 0.70f
    const val RIPPLE_SCALE_TO = 1.15f

    /** Стартовая непрозрачность ореола. */
    const val RIPPLE_ALPHA = 0.45f

    /** Амплитуда «отказа» в dp. */
    const val SHAKE_DP = 3f

    // ---------- Кривые ----------

    /** Основная кривая для цветов и фонов. */
    val EASE_STANDARD: Easing = FastOutSlowInEasing

    /** Затемнение снизу — приход в движение. */
    val EASE_IN: Easing = LinearOutSlowInEasing

    /** Уход: быстро покидаем экран. */
    val EASE_OUT: Easing = FastOutLinearInEasing

    /** Равномерный проход блика. */
    val EASE_LINEAR: Easing = LinearEasing
}

/** Tween нужного типа с кривой из [MotionTokens]. */
fun <T> motionTween(durationMs: Int, easing: Easing = MotionTokens.EASE_STANDARD): TweenSpec<T> =
    tween(durationMillis = durationMs, easing = easing)
