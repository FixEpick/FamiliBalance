package com.example.familibalance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.GoldBright
import com.example.familibalance.ui.theme.LocalAppPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Сколько частиц в одном «взрыве». */
const val PARTICLE_BURST_COUNT = 24

private const val PARTICLE_BURST_DURATION_MS = 760

/** Описание одной частицы: направление, скорость, размер и цвет палитры. */
internal data class BurstParticleSpec(
    val angleRad: Float,
    val speed: Float,
    val size: Float,
    val colorIndex: Int
)

/**
 * Детерминированно строит частицы для тестов и для Canvas.
 * Все параметры ограничены, чтобы эффект не «разлетался» за экран.
 */
internal fun buildBurstParticles(
    count: Int = PARTICLE_BURST_COUNT,
    colorCount: Int = 4,
    random: Random = Random(0)
): List<BurstParticleSpec> {
    if (count <= 0) return emptyList()
    val safeColorCount = colorCount.coerceAtLeast(1)
    return List(count) { index ->
        val baseAngle = (index.toFloat() / count) * 2f * PI.toFloat()
        val jitter = (random.nextFloat() - 0.5f) * 0.32f
        val twoPi = 2f * PI.toFloat()
        // Нормализуем угол в 0..2π, чтобы частицы всегда летели вперёд.
        val angle = ((baseAngle + jitter) % twoPi + twoPi) % twoPi
        BurstParticleSpec(
            angleRad = angle,
            speed = 0.22f + random.nextFloat() * 0.68f,
            size = 1.2f + random.nextFloat() * 2.2f,
            colorIndex = random.nextInt(safeColorCount)
        )
    }
}

/**
 * Лёгкий одноразовый «взрыв» частиц на Canvas.
 *
 * Все вычисления выполняются в draw-фазе, состояние частиц создаётся
 * один раз на [trigger], поэтому анимация не вызывает рекомпозицию кадра.
 * Не перехватывает касания и не вибрирует сам — haptic даёт вызывающий экран.
 */
@Composable
fun ParticleBurstOverlay(
    trigger: Int,
    modifier: Modifier = Modifier,
    colors: List<Color>? = null,
    originX: Float = 0.5f,
    originY: Float = 0.30f
) {
    val palette = LocalAppPalette.current
    val burstColors = colors ?: remember(palette) {
        listOf(
            palette.primaryNeon,
            GoldBright,
            Color.White,
            palette.secondaryNeon
        )
    }
    val progress = remember { Animatable(0f) }
    val particles = remember(trigger, burstColors.size) {
        buildBurstParticles(
            colorCount = burstColors.size,
            random = Random(trigger.toLong())
        )
    }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = PARTICLE_BURST_DURATION_MS,
                    easing = LinearEasing
                )
            )
        }
    }

    Canvas(modifier = modifier) {
        if (trigger <= 0) return@Canvas
        val t = progress.value
        if (t >= 1f) return@Canvas

        val cx = size.width * originX
        val cy = size.height * originY
        val baseDistance = size.minDimension
        val gravity = 42.dp.toPx()

        particles.forEach { particle ->
            val distance = particle.speed * baseDistance * t
            val x = cx + cos(particle.angleRad) * distance
            val y = cy + sin(particle.angleRad) * distance + gravity * t * t
            val alpha = (1f - t).coerceIn(0f, 1f)
            drawCircle(
                color = burstColors[particle.colorIndex % burstColors.size].copy(alpha = alpha),
                radius = particle.size.dp.toPx() * (1f - t * 0.4f),
                center = Offset(x, y)
            )
        }
    }
}
