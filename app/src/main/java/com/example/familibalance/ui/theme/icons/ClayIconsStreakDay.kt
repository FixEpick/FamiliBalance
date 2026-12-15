package com.example.familibalance.ui.theme.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.avatar.ClayShade
import com.example.familibalance.ui.theme.avatar.blendColor
import com.example.familibalance.ui.theme.avatar.clayShade
import com.example.familibalance.ui.theme.avatar.darkenColor
import com.example.familibalance.ui.theme.avatar.drawClayPath
import com.example.familibalance.ui.theme.avatar.drawClayRoundRect
import com.example.familibalance.ui.theme.avatar.drawGloss

/**
 * Ячейка дня в блоке «Серия без штрафов».
 *
 * Раньше ячейки были плоскими: жёсткий бордер 1–2 dp, линейный
 * оранжевый градиент и `shadow`-свечение. Рядом с глиняными карточками
 * это читалось как элемент из другого приложения.
 *
 * Теперь ячейка — тот же материал, что у аватаров и иконок разделов:
 * 1. **пройденный день** — тёплый глиняный медальон с фаской, бликом
 *    сверху-слева и контуром; внутри горит глиняное пламя;
 * 2. **сегодня** — «пустая» приподнятая плитка: приглушённый тёплый
 *    материал, акцентная кромка и мягкий ореол вместо тени;
 * 3. **будущее** — тихая плитка без блика и фаски: только еле заметный
 *    контур, чтобы ряд сохранял ритм, но не спорил с активными днями.
 *
 * Тёплая палитра сохранена: серия остаётся «огненной» в любой теме —
 * это единственный блок со своим характером, и его не нужно растворять
 * в акценте темы.
 */

/** Тёплая «огненная» палитра блока серии — одинакова в тёмной и светлой темах. */
val FireOrange = Color(0xFFFF8A3D)
val FireAmber = Color(0xFFFFC64D)
val FireDeep = Color(0xFFFF6B1A)

/** Минимальный контраст пройденного дня к карточке. */
const val STREAK_DONE_MIN_CONTRAST = 1.4f

/**
 * Минимальный контраст «сегодняшней» ячейки — она нарочно тише пройденных.
 * Порог низкий осознанно: на светлой теме пустая плитка почти сливается
 * с карточкой, а узнаваемость держат акцентная кромка и ореол.
 */
const val STREAK_TODAY_MIN_CONTRAST = 1.1f

/** Состояние ячейки дня. */
enum class ClayStreakCellState {
    /** День засчитан: медальон с пламенем. */
    DONE,

    /** Сегодня, но чек-ина ещё нет: пустая плитка с акцентной кромкой. */
    TODAY,

    /** Будущий день: тихая плитка. */
    FUTURE
}

/**
 * Материал ячейки: чистый тёплый цвет у пройденного дня и всё более
 * разбавленный фоном карточки — у сегодняшнего и будущего.
 *
 * Функция чистая (тема + состояние), поэтому покрыта JVM-тестами
 * (`ClayStreakCellTest`): контраст пройденного дня к карточке
 * не должен «проваливаться» ни на светлой, ни на тёмной теме.
 */
fun clayStreakCellShade(theme: AppThemeConfig, state: ClayStreakCellState): ClayShade =
    when (state) {
        ClayStreakCellState.DONE -> clayShade(FireOrange, lightAmount = 0.34f, darkAmount = 0.44f)
        ClayStreakCellState.TODAY -> clayShade(
            base = blendColor(theme.cardBackground, FireOrange, 0.38f),
            lightAmount = 0.30f,
            darkAmount = 0.34f,
        )
        ClayStreakCellState.FUTURE -> clayShade(
            base = blendColor(theme.cardBackground, FireOrange, 0.10f),
            lightAmount = 0.16f,
            darkAmount = 0.20f,
        )
    }

/**
 * Контур ячейки: у пройденного дня — тёмный огненный, у «сегодня» —
 * насыщенный оранжевый, у будущего — цвет вторичного текста темы.
 */
fun clayStreakCellOutline(theme: AppThemeConfig, state: ClayStreakCellState): Color =
    when (state) {
        ClayStreakCellState.DONE -> darkenColor(FireDeep, 0.45f).copy(alpha = 0.85f)
        ClayStreakCellState.TODAY -> FireDeep.copy(alpha = 0.9f)
        ClayStreakCellState.FUTURE -> theme.secondaryText.copy(alpha = 0.35f)
    }

/**
 * Ячейка дня. Рисует только фон-медальон; содержимое (подсказку «+»
 * у сегодняшнего дня) передаёт вызывающий экран через [content].
 *
 * [glowAlpha] — мягкий ореол: раньше это была тень `shadow`, теперь
 * радиальный градиент, который не даёт «мыла» на светлой теме.
 * Передаётся лямбдой: значение читается в Draw-фазе, поэтому анимация
 * вспышки не пересобирает композицию ячейки.
 */
@Composable
fun ClayStreakDayCell(
    state: ClayStreakCellState,
    modifier: Modifier = Modifier,
    glowAlpha: () -> Float = { 0f },
    content: @Composable BoxScope.() -> Unit = {}
) {
    val theme = LocalAppTheme.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawClayStreakCell(theme = theme, state = state, glowAlpha = glowAlpha())
        }
        content()
    }
}

/** Отрисовка одной ячейки в текущем размере (нет сетки 100×100 — ячейка не квадратная). */
private fun DrawScope.drawClayStreakCell(
    theme: AppThemeConfig,
    state: ClayStreakCellState,
    glowAlpha: Float
) {
    val shade = clayStreakCellShade(theme, state)
    val outline = clayStreakCellOutline(theme, state)
    val inset = 1.5f
    val corner = size.minDimension * 0.30f

    if (glowAlpha > 0f) {
        val radius = size.maxDimension * 0.8f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(FireAmber.copy(alpha = 0.40f * glowAlpha), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }

    drawClayRoundRect(
        topLeft = Offset(inset, inset),
        size = Size(size.width - (inset * 2f), size.height - (inset * 2f)),
        cornerRadius = corner,
        shade = shade,
        outline = outline,
        strokeWidth = 1.6f,
        bevel = state != ClayStreakCellState.FUTURE
    )

    when (state) {
        ClayStreakCellState.DONE -> drawStreakFlameGlyph()
        ClayStreakCellState.TODAY -> {
            // Акцентная кромка по правому нижнему краю — «сюда можно нажать».
            drawArc(
                color = FireAmber.copy(alpha = 0.55f),
                startAngle = 10f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - (inset * 2f), size.height - (inset * 2f)),
                style = Stroke(width = size.minDimension * 0.10f, cap = StrokeCap.Round)
            )
        }
        ClayStreakCellState.FUTURE -> Unit
    }

    if (state != ClayStreakCellState.FUTURE) {
        drawGloss(
            center = Offset(size.width * 0.34f, size.height * 0.30f),
            radiusX = size.width * 0.22f,
            radiusY = size.height * 0.16f,
            alpha = if (state == ClayStreakCellState.DONE) 0.55f else 0.28f
        )
    }
}

/** Пламя внутри пройденного дня: та же форма, что у иконки серии. */
private fun DrawScope.drawStreakFlameGlyph() {
    val height = size.height * 0.62f
    val unit = height / 100f
    withTransform(
        transformBlock = {
            translate(center.x - (50f * unit), center.y - (50f * unit))
            scale(unit, unit, Offset.Zero)
        }
    ) {
        drawClayPath(
            path = flamePath(),
            shade = clayShade(FireAmber, lightAmount = 0.30f, darkAmount = 0.34f),
            outline = darkenColor(FireDeep, 0.35f).copy(alpha = 0.8f),
            strokeWidth = 1.4f,
            start = Offset(32f, 30f),
            end = Offset(68f, 92f)
        )
        drawClayPath(
            path = innerFlamePath(),
            shade = clayShade(Color(0xFFFFF1C9), lightAmount = 0.20f, darkAmount = 0.24f),
            outline = Color.Transparent,
            strokeWidth = 0f,
            start = Offset(44f, 56f),
            end = Offset(56f, 88f)
        )
    }
}
