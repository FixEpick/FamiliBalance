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
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.theme.GlassBackground
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Живая сцена онбординга: пульсирующие кольца, парящая иконка
 * и orbiting-частицы вокруг неё.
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
    val density = LocalDensity.current
    val particleBackground = GlassBackground
    val infinite = rememberInfiniteTransition(label = "onboardingScene")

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
                val offset = pageOffset().coerceIn(-1f, 1f)
                translationY = offset * 28.dp.toPx()
                alpha = (1f - offset.absoluteValue * 0.35f).coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.Center
    ) {
        // Мягкие расходящиеся кольца — «дыхание» сцены.
        Canvas(modifier = Modifier.fillMaxSize()) {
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

        // Центральный светящийся шар с иконкой.
        Box(
            modifier = Modifier
                .size(176.dp)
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

        // Орбитальные частицы: три эмодзи на эллиптической орбите.
        slide.particles.take(3).forEachIndexed { index, emoji ->
            val angleDegrees = orbitAngle + index * 120f
            val radiusPx = with(density) { 116.dp.toPx() }
            val angleRadians = Math.toRadians(angleDegrees.toDouble())
            val x = cos(angleRadians).toFloat() * radiusPx
            val y = sin(angleRadians).toFloat() * radiusPx * 0.78f

            Box(
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(particleBackground.copy(alpha = 0.92f))
                    .border(1.dp, slide.accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 16.sp)
            }
        }

        // Две маленькие искры для дополнительной живости.
        Text(
            text = "✨",
            fontSize = 18.sp,
            modifier = Modifier.offset(x = (-96).dp, y = (-72).dp)
        )
        Text(
            text = "✨",
            fontSize = 13.sp,
            modifier = Modifier.offset(x = 88.dp, y = 76.dp)
        )
    }
}
