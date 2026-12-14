package com.example.familibalance.ui.theme.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.familibalance.ui.theme.AvatarFrameType
import kotlin.math.cos
import kotlin.math.sin

/** Радиус кольца рамки по умолчанию (векторный режим, 100×100). */
internal const val DEFAULT_FRAME_RADIUS = 43f

/** Центр кольца по умолчанию — центр головы векторного персонажа. */
internal val DEFAULT_FRAME_CENTER = Offset(50f, 52f)

/**
 * Рамки аватара в координатах 100×100.
 *
 * Кольцо радиусом ~43 лежит снаружи головы персонажа, поэтому объёмное
 * лицо и блики не перекрываются. Под каждым кольцом — мягкое цветное
 * свечение: оно «сажает» рамку на объёмный (clay) аватар и не спорит с ним.
 *
 * @param pulse фаза «дыхания» 0..1: пульсирует только яркость свечения
 *   (для FIRE — заметнее), геометрия кольца не меняется.
 * @param spin угол поворота блика в градусах: медленно вращает градиент
 *   кольца и звёздные искры. При `0f` рамка статична, как раньше —
 *   так рисуются все мелкие иконки в сетке.
 * @param center центр кольца в координатах 100×100. По умолчанию — центр
 *   головы векторного персонажа (50, 52); растровый режим передаёт ровный
 *   центр контейнера.
 * @param ringRadius радиус кольца. По умолчанию [DEFAULT_FRAME_RADIUS]:
 *   свечение занимает ещё 7 единиц, поэтому более широкое кольцо вышло бы
 *   за пределы холста 100×100.
 */
internal fun DrawScope.drawAvatarFrame(
    type: AvatarFrameType,
    pulse: Float = 0f,
    spin: Float = 0f,
    center: Offset = DEFAULT_FRAME_CENTER,
    ringRadius: Float = DEFAULT_FRAME_RADIUS
) {
    // 0.85..1.15 — «дыхание» без мигания.
    val glow = 0.85f + pulse.coerceIn(0f, 1f) * 0.30f
    when (type) {
        // Без рамки — ничего не рисуем: лицо и блики остаются нетронутыми.
        AvatarFrameType.NONE -> Unit

        AvatarFrameType.NEON -> {
            drawFrameGlow(center, ringRadius, Color(0xFF00E5FF), alpha = 0.30f * glow)
            rotate(spin, center) {
                drawCircle(Color(0xFF00E5FF), ringRadius, center, style = Stroke(3.5f))
                drawCircle(Color.White.copy(alpha = 0.85f), ringRadius, center, style = Stroke(1.2f))
                // Блик на кольце сверху-слева: кольцо тоже «объёмное».
                drawCircle(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.52f to Color.White.copy(alpha = 0.85f),
                            0.75f to Color.Transparent,
                            1.0f to Color.Transparent
                        ),
                        center = center
                    ),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(2f)
                )
            }
        }

        AvatarFrameType.FIRE -> {
            drawFrameGlow(center, ringRadius, Color(0xFFFF6D00), alpha = 0.32f * glow)
            rotate(spin, center) {
                val brush = Brush.sweepGradient(
                    listOf(Color(0xFFFF9100), Color(0xFFFF1744), Color(0xFFFF9100)),
                    center = center
                )
                drawCircle(brush, ringRadius, center, style = Stroke(4f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f * glow),
                    radius = ringRadius - 1f,
                    center = center,
                    style = Stroke(1.2f)
                )
            }
        }

        AvatarFrameType.GUARDIAN -> {
            drawFrameGlow(center, ringRadius, Color(0xFF90A4AE), alpha = 0.26f * glow)
            rotate(spin, center) {
                val brush = Brush.sweepGradient(
                    listOf(Color(0xFFF1F5F9), Color(0xFF455A64), Color(0xFFF1F5F9)),
                    center = center
                )
                drawCircle(brush, ringRadius, center, style = Stroke(3.5f))
            }
        }

        AvatarFrameType.ROYAL_GOLD -> {
            drawFrameGlow(center, ringRadius, Color(0xFFFFD700), alpha = 0.32f * glow)
            rotate(spin, center) {
                val brush = Brush.sweepGradient(
                    listOf(Color(0xFFFFF176), Color(0xFFB8860B), Color(0xFFFFF176)),
                    center = center
                )
                drawCircle(brush, ringRadius, center, style = Stroke(4f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f * glow),
                    radius = ringRadius - 1f,
                    center = center,
                    style = Stroke(1.2f)
                )
            }
        }

        AvatarFrameType.STAR_LEGEND -> {
            drawFrameGlow(center, ringRadius, Color(0xFF7C4DFF), alpha = 0.32f * glow)
            rotate(spin, center) {
                val brush = Brush.sweepGradient(
                    listOf(Color(0xFFB388FF), Color(0xFF311B92), Color(0xFFB388FF)),
                    center = center
                )
                drawCircle(brush, ringRadius, center, style = Stroke(4f))
                // Звёздные искры на кольце.
                for (i in 0 until 5) {
                    val angle = Math.toRadians((i * 72 + 18).toDouble())
                    val sx = center.x + (ringRadius + 1f) * cos(angle).toFloat()
                    val sy = center.y + (ringRadius + 1f) * sin(angle).toFloat()
                    drawCircle(Color.White.copy(alpha = 0.9f), 1.6f, Offset(sx, sy))
                }
            }
        }
    }
}

/** Мягкое свечение под кольцом рамки (два слоя разной плотности). */
private fun DrawScope.drawFrameGlow(
    center: Offset,
    ringRadius: Float,
    color: Color,
    alpha: Float
) {
    val safeAlpha = alpha.coerceIn(0f, 1f)
    // Слои подобраны так, чтобы свечение не выходило за холст 100×100
    // (иначе Compose обрезал бы его по краю канваса).
    drawCircle(color.copy(alpha = safeAlpha * 0.55f), ringRadius + 3f, center, style = Stroke(8f))
    drawCircle(color.copy(alpha = safeAlpha), ringRadius + 1f, center, style = Stroke(5f))
}
