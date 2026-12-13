package com.example.familibalance.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.rememberReducedMotion
import kotlin.math.min

private val CyberBgStart = Color(0xFF1E1B4B)
private val CyberBgEnd = Color(0xFF020617)
private val CyberGridColor = Color(0x123B82F6)
private val CyberGlowAccent = Color(0xFF3B82F6)

/**
 * Тёмный киберпанк-фон для auth-экранов: радиальный градиент
 * (#1E1B4B -> #020617), тонкая сетка и два медленно дышащих пятна света.
 *
 * Сетка дрейфует по диагонали на один шаг за цикл, поэтому движение
 * бесшовное (шаг сетки повторяется), а экран не выглядит статичной
 * картинкой. [accent] перекрашивает пятна: например, зелёный при успешном
 * входе или красный при ошибке.
 *
 * При включённой настройке «Убрать анимации» сетка и пятна замирают.
 */
@Composable
fun CyberBackground(
    modifier: Modifier = Modifier,
    accent: Color? = null
) {
    val reduced = rememberReducedMotion()
    val glow = accent ?: CyberGlowAccent
    val transition = rememberInfiniteTransition(label = "cyberBackground")

    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cyberDrift"
    )
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cyberBreathe"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(CyberBgStart, CyberBgEnd),
                        radius = 1400f
                    )
                )
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Слой изолирует сетку: перерисовывается только она.
                .graphicsLayer { alpha = 0.99f }
        ) {
            val step = 48.dp.toPx()
            val shift = if (reduced) 0f else drift * step

            var x = -step + shift
            while (x < size.width + step) {
                drawLine(CyberGridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = -step + shift
            while (y < size.height + step) {
                drawLine(CyberGridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }

            // Два источника света: читаются как «подсветка сцены».
            val b = if (reduced) 0.5f else breathe
            // Радиусы держим умеренными: радиальная заливка — самая
            // дорогая операция кадра, а фон работает на всех auth-экранах.
            val topRadius = size.minDimension * 0.50f
            val topCenter = Offset(size.width * 0.22f, size.height * 0.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.10f + b * 0.09f), Color.Transparent),
                    center = topCenter,
                    radius = topRadius
                ),
                radius = topRadius,
                center = topCenter
            )
            val bottomRadius = min(size.width, size.height) * 0.40f
            val bottomCenter = Offset(size.width * 0.85f, size.height * 0.88f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glow.copy(alpha = 0.06f + (1f - b) * 0.07f),
                        Color.Transparent
                    ),
                    center = bottomCenter,
                    radius = bottomRadius
                ),
                radius = bottomRadius,
                center = bottomCenter
            )
        }
    }
}
