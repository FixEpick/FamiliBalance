package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.familibalance.ui.theme.design.ClayGeometry
import com.example.familibalance.ui.theme.design.ClayLighting
import kotlin.math.max

/**
 * Объёмные «глиняные» формы (claymorphism) в юнитах 100×100.
 *
 * Персонаж рисуется в собственной системе координат 100×100 и затем
 * масштабируется под нужный размер, поэтому одна и та же геометрия
 * работает и на 24 dp, и на 132 dp.
 *
 * Источник света всегда сверху-слева (см. [ClayLighting]). Объём
 * строится из слоёв:
 * 1. радиальный градиент с центром, смещённым к свету;
 * 2. линейный «терминатор» — мягкая тень снизу-справа;
 * 3. rim-light по верхне-левой кромке (подсветка контура);
 * 4. глянцевый блик и внешний контур для читаемости на мелком размере.
 *
 * Блики, тени и фактура живут в `ClayEffects.kt`, детали лиц —
 * в `ClayFace.kt`: файл разделён, чтобы не превышать лимит 300–400 строк.
 */

/** Настроение персонажа — влияет на глаза и ширину улыбки. */
enum class ClayAvatarExpression {
    /** Обычное лицо (по умолчанию). */
    NEUTRAL,

    /** Довольное: прищуренные глаза-дуги и более широкая улыбка. */
    HAPPY,

    /** Восторг: обычные глаза с усиленным бликом и звёздочки-искры рядом. */
    EXCITED,

    /**
     * Закрытый аватар: лицо остаётся спокойным (без «агрессии»),
     * но весь персонаж обесцвечивается и приглушается на уровне
     * композиции — см. `CloudAvatar`.
     */
    LOCKED
}

/**
 * Параметры рендера персонажа.
 *
 * [detail] — 0 при крошечной иконке (≈24–32 dp) и 1 на крупном превью:
 * тонкие штрихи (усы, витки рога, решётка рта) на малом размере
 * превращаются в «кашу», поэтому они отключаются, а блик усиливается.
 *
 * [accent] — цвет темы для правого контрастного rim-light. Прозрачный
 * по умолчанию: если тема не передана, отсвет просто не рисуется.
 */
data class ClayAvatarStyle(
    val outline: Color,
    val strokeWidth: Float = ClayGeometry.OUTLINE_STROKE,
    val detail: Float = 1f,
    val expression: ClayAvatarExpression = ClayAvatarExpression.NEUTRAL,
    val accent: Color = Color.Transparent
) {
    /** Тонкие штрихи рисуем только там, где они физически различимы. */
    val showFineDetails: Boolean get() = detail >= 0.45f

    /** Фактура и отражения — только на крупных размерах (от 76 dp). */
    val showTactileDetails: Boolean get() = detail >= 0.80f

    /** На мелких размерах блик делаем ярче — иначе объём «схлопывается». */
    val glossBoost: Float get() = 1f + (1f - detail) * 0.35f

    /** Улыбка шире, когда персонаж радуется (HAPPY). */
    val smileWiden: Float get() = if (expression == ClayAvatarExpression.HAPPY) 1.18f else 1f

    /** Закрытый аватар: композиция обесцвечивает его целиком. */
    val isLocked: Boolean get() = expression == ClayAvatarExpression.LOCKED

    /** Толщина линии с коэффициентом (штрихи лица — доли контура). */
    fun thin(scale: Float): Float = strokeWidth * scale
}

/** Центр источника света для формы с центром [center] и радиусом [radius]. */
private fun lightPoint(center: Offset, radius: Float): Offset =
    Offset(center.x - radius * ClayLighting.BIAS_X, center.y - radius * ClayLighting.BIAS_Y)

// ---------- Базовые объёмные формы ----------

/** Объёмная сфера: голова, ухо-шар, глаз, лампочка, ноздря. */
internal fun DrawScope.drawClaySphere(
    center: Offset,
    radius: Float,
    shade: ClayShade,
    outline: Color,
    strokeWidth: Float = ClayGeometry.OUTLINE_STROKE,
    rimLight: Boolean = true,
    detail: Float = 1f
) {
    val light = lightPoint(center, radius)
    val stops = ClayLighting.GRADIENT_STOPS
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                stops[0] to shade.light,
                stops[1] to shade.base,
                stops[2] to shade.base,
                stops[3] to shade.dark
            ),
            center = light,
            radius = radius * ClayLighting.GRADIENT_RADIUS_FACTOR
        ),
        radius = radius,
        center = center
    )
    // Мягкий «терминатор» снизу-справа: глина, а не плоский круг.
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, shade.dark.copy(alpha = ClayLighting.TERMINATOR_ALPHA)),
            start = Offset(center.x - radius * 0.45f, center.y - radius * 0.35f),
            end = Offset(center.x + radius * 0.9f, center.y + radius)
        ),
        radius = radius,
        center = center
    )
    if (rimLight) {
        drawArc(
            color = Color.White.copy(
                alpha = ClayLighting.RIM_KEY_ALPHA + (1f - detail) * ClayLighting.RIM_KEY_ALPHA_TINY_BOOST
            ),
            startAngle = ClayLighting.RIM_KEY_START_ANGLE,
            sweepAngle = ClayLighting.RIM_KEY_SWEEP_ANGLE,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.93f, center.y - radius * 0.93f),
            size = Size(radius * 1.86f, radius * 1.86f),
            style = Stroke(width = radius * ClayLighting.RIM_KEY_WIDTH_FACTOR, cap = StrokeCap.Round)
        )
    }
    drawCircle(outline, radius, center, style = Stroke(strokeWidth))
}

/** Объёмный овал: вытянутые головы, пятна, носы, мордочки, глаза-стекло. */
internal fun DrawScope.drawClayEllipse(
    topLeft: Offset,
    size: Size,
    shade: ClayShade,
    outline: Color,
    strokeWidth: Float = ClayGeometry.OUTLINE_STROKE,
    rimLight: Boolean = true
) {
    val center = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
    val light = Offset(
        center.x - size.width * 0.18f,
        center.y - size.height * 0.26f
    )
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to shade.light,
                0.45f to shade.base,
                1.0f to shade.dark
            ),
            center = light,
            radius = max(size.width, size.height) * 0.85f
        ),
        topLeft = topLeft,
        size = size
    )
    if (rimLight) {
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                start = Offset(topLeft.x, topLeft.y),
                end = Offset(topLeft.x + size.width * 0.75f, topLeft.y + size.height * 0.95f)
            ),
            topLeft = Offset(topLeft.x + size.width * 0.07f, topLeft.y + size.height * 0.07f),
            size = Size(size.width * 0.86f, size.height * 0.86f)
        )
    }
    drawOval(outline, topLeft, size, style = Stroke(strokeWidth))
}

/** Объёмная «глиняная плитка»: визоры, повязки, морды, корпус робота. */
internal fun DrawScope.drawClayRoundRect(
    topLeft: Offset,
    size: Size,
    cornerRadius: Float,
    shade: ClayShade,
    outline: Color,
    strokeWidth: Float = ClayGeometry.OUTLINE_STROKE,
    bevel: Boolean = true
) {
    val corner = CornerRadius(cornerRadius)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(shade.light, shade.base, shade.dark),
            start = Offset(topLeft.x + size.width * 0.15f, topLeft.y),
            end = Offset(topLeft.x + size.width * 0.85f, topLeft.y + size.height * 1.1f)
        ),
        topLeft = topLeft,
        size = size,
        cornerRadius = corner
    )
    if (bevel) {
        // Светлая верхняя кромка — «фаска» глиняной плитки.
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
            ),
            topLeft = Offset(topLeft.x + size.width * 0.08f, topLeft.y + size.height * 0.07f),
            size = Size(size.width * 0.84f, size.height * 0.30f),
            cornerRadius = CornerRadius(cornerRadius * 0.8f)
        )
    }
    drawRoundRect(outline, topLeft, size, cornerRadius = corner, style = Stroke(strokeWidth))
}

/**
 * Объёмный конус/треугольник: уши, рога, шипы, хвосты повязки.
 * Градиент идёт от вершины ([x2],[y2]) к основанию — вершина светлее.
 */
internal fun DrawScope.drawClayCone(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    x3: Float,
    y3: Float,
    shade: ClayShade,
    outline: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(x1, y1)
        lineTo(x2, y2)
        lineTo(x3, y3)
        close()
    }
    drawPath(
        brush = Brush.linearGradient(
            colors = listOf(shade.light, shade.base, shade.dark),
            start = Offset(x2, y2),
            end = Offset((x1 + x3) / 2f, (y1 + y3) / 2f)
        ),
        path = path
    )
    drawPath(path, outline, style = Stroke(strokeWidth))
}

/** Объёмный путь с направлением света [start] → [end] (узлы, ленты, звёзды). */
internal fun DrawScope.drawClayPath(
    path: Path,
    shade: ClayShade,
    outline: Color,
    strokeWidth: Float,
    start: Offset,
    end: Offset
) {
    drawPath(
        brush = Brush.linearGradient(
            colors = listOf(shade.light, shade.base, shade.dark),
            start = start,
            end = end
        ),
        path = path
    )
    drawPath(path, outline, style = Stroke(strokeWidth))
}
