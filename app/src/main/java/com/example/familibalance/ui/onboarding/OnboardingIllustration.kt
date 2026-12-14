package com.example.familibalance.ui.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.icons.ClayIcon
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.rememberDeviceTilt
import com.example.familibalance.ui.theme.rememberReducedMotion
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Единый размер плитки орбитальной иконки. */
private val PARTICLE_TILE_SIZE = 40.dp

/** Единый размер самой иконки на орбите — от него зависит детализация. */
private val PARTICLE_ICON_SIZE = 24.dp

/** Размер декоративных искр (одинаковый у обеих). */
private val SPARK_SIZE = 18.dp

/**
 * Живая сцена онбординга: пульсирующие кольца, парящая иконка
 * и orbiting-частицы вокруг неё.
 *
 * Слои двигаются с разной скоростью (кольца → шар → частицы), из-за чего
 * при пролистывании возникает глубина: раньше все три слоя смещались
 * одинаково и сцена выглядела плоской наклейкой. Дополнительно шар
 * наклоняется за устройством — псевдо-3D без 3D-движка.
 *
 * [pageOffset] читается внутри `graphicsLayer`/`offset`-лямбд, поэтому
 * скролл pager не вызывает рекомпозицию сцены на каждом кадре.
 */
@Composable
fun OnboardingScene(
    slide: OnboardingSlide,
    pageOffset: () -> Float,
    modifier: Modifier = Modifier
) {
    val localDensity = LocalDensity.current
    val particleBackground = GlassBackground
    val reduced = rememberReducedMotion()
    val tilt = rememberDeviceTilt(maxPitchDegrees = 7f, maxRollDegrees = 9f)
    val infinite = rememberInfiniteTransition(label = "onboardingScene")

    // Амплитуда движения: при «Убрать анимации» слои замирают на месте.
    val amplitude = if (reduced) 0f else 1f

    val floatOffset by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sceneFloat"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scenePulse"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = LinearEasing)
        ),
        label = "sceneOrbit"
    )

    Box(
        modifier = modifier
            .size(260.dp)
            .graphicsLayer {
                // Общая непрозрачность сцены при уходе страницы.
                alpha = (1f - pageOffset().coerceIn(-1f, 1f).absoluteValue * 0.35f)
                    .coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.Center
    ) {
        // Дальний план: расходящиеся кольца — «дыхание» сцены.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = pageOffset().coerceIn(-1f, 1f) * 6.dp.toPx() * amplitude
                    rotationZ = tilt.roll.value * 0.35f * amplitude
                }
        ) {
            val baseRadius = size.minDimension * 0.33f
            repeat(3) { index ->
                val progress = (pulse + index * 0.33f) % 1f
                drawCircle(
                    color = slide.accent.copy(alpha = (1f - progress) * 0.20f),
                    radius = baseRadius + progress * size.minDimension * 0.17f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        // Средний план: светящийся шар с иконкой, наклоняется за устройством.
        Box(
            modifier = Modifier
                .size(176.dp)
                .graphicsLayer {
                    translationY = pageOffset().coerceIn(-1f, 1f) * 24.dp.toPx() * amplitude
                    rotationX = tilt.pitch.value * amplitude
                    rotationY = tilt.roll.value * amplitude
                    cameraDistance = 14f * density
                }
                .shadow(
                    elevation = 26.dp,
                    shape = CircleShape,
                    ambientColor = slide.accent,
                    spotColor = slide.accent
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            slide.accent.copy(alpha = 0.40f),
                            slide.accent.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
                .border(2.dp, slide.accent.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            GameIcon(
                icon = slide.icon,
                tint = slide.accent,
                size = 74.dp,
                modifier = Modifier.offset { IntOffset(0, floatOffset.dp.roundToPx()) }
            )
        }

        // Ближний план: орбитальные частицы на эллиптической орбите.
        // Все иконки орбиты одного размера и одного материала (акцент слайда):
        // раньше они отличались детализацией и тоном и читались как
        // случайные значки, а не как один набор.
        slide.particles.take(3).forEachIndexed { index, particle ->
            val angleDegrees = orbitAngle + index * 120f
            val radiusPx = with(localDensity) { 116.dp.toPx() }
            val angleRadians = Math.toRadians(angleDegrees.toDouble())
            val x = cos(angleRadians).toFloat() * radiusPx
            val y = sin(angleRadians).toFloat() * radiusPx * 0.78f
            // Ближний слой отвечает на наклон сильнее остальных.
            val depthX = tilt.roll.value * amplitude * 1.6f
            val depthY = -tilt.pitch.value * amplitude * 1.2f

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (x + with(localDensity) { depthX.dp.toPx() }).roundToInt(),
                            (y + with(localDensity) { depthY.dp.toPx() }).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        translationY = pageOffset().coerceIn(-1f, 1f) * 46.dp.toPx() * amplitude
                    }
                    .size(PARTICLE_TILE_SIZE)
                    .clip(CircleShape)
                    .background(particleBackground.copy(alpha = 0.92f))
                    .border(1.dp, slide.accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ClayIcon(
                    type = particle,
                    size = PARTICLE_ICON_SIZE,
                    baseColor = slide.accent
                )
            }
        }

        // Две одинаковые искры — тот же материал и толщина штриха,
        // что у орбитальных иконок.
        ClayIcon(
            type = CloudIconType.STAR,
            size = SPARK_SIZE,
            baseColor = slide.accent,
            modifier = Modifier.offset(x = (-96).dp, y = (-72).dp)
        )
        ClayIcon(
            type = CloudIconType.STAR,
            size = SPARK_SIZE,
            baseColor = slide.accent,
            modifier = Modifier.offset(x = 88.dp, y = 76.dp)
        )
    }
}
