package com.example.familibalance.ui.components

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import com.example.familibalance.ui.theme.rememberReducedMotion
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Радиус «блоба» как доля меньшей стороны экрана.
 *
 * Радиальная градиентная заливка — дорогая операция: каждый блоб
 * закрывает ~0.5 млн пикселей. Больше 0.46 брать не стоит — на слабых GPU
 * экран загрузки начинает пропускать кадры.
 */
private const val BLOB_RADIUS_FRACTION = 0.46f

/** Статичные позиции при включённой настройке «Убрать анимации». */
private const val FROZEN_PHASE = 0.22f

private const val TWO_PI = (2.0 * Math.PI).toFloat()

/**
 * «Живой» градиентный фон: три медленно плывущих цветных пятна поверх
 * базового вертикального градиента.
 *
 * Радиальные градиенты в Canvas дешевле настоящего blur: нет ни
 * RenderEffect (API 31+), ни RenderScript. Базовый градиент рисуется
 * фоном Box — он композитится один раз и не перерисовывается каждый кадр
 * вместе с движущимися пятнами.
 *
 * Движение отключается системной настройкой «Убрать анимации» —
 * тогда пятна замирают в фиксированных позициях.
 */
@Composable
fun AnimatedMeshBackground(
    baseColors: List<Color>,
    blobs: List<Color>,
    modifier: Modifier = Modifier
) {
    val reduced = rememberReducedMotion()
    val transition = rememberInfiniteTransition(label = "meshBackground")

    // Три независимых «часов» на три пятна. Разные периоды и фазы —
    // рисунок не повторяется и не выглядит механическим.
    val phaseA by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meshPhaseA"
    )
    val phaseB by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 17_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meshPhaseB"
    )
    val phaseC by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 21_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meshPhaseC"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = baseColors))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.99f }
        ) {
            val a = if (reduced) FROZEN_PHASE else phaseA
            val b = if (reduced) FROZEN_PHASE else phaseB
            val c = if (reduced) FROZEN_PHASE else phaseC

            val w = size.width
            val h = size.height
            val radius = min(w, h) * BLOB_RADIUS_FRACTION

            drawBlob(
                color = blobs.getOrElse(0) { Color.White },
                center = Offset(
                    x = (0.24f + 0.18f * sin(TWO_PI * a)) * w,
                    y = (0.20f + 0.12f * cos(TWO_PI * a)) * h
                ),
                radius = radius,
                alpha = 0.34f
            )
            drawBlob(
                color = blobs.getOrElse(1) { Color.White },
                center = Offset(
                    x = (0.78f + 0.14f * sin(TWO_PI * b + 2.1f)) * w,
                    y = (0.62f + 0.16f * cos(TWO_PI * b + 1.2f)) * h
                ),
                radius = radius * 0.85f,
                alpha = 0.26f
            )
            drawBlob(
                color = blobs.getOrElse(2) { Color.White },
                center = Offset(
                    x = (0.48f + 0.26f * sin(TWO_PI * c + 4.0f)) * w,
                    y = (0.92f + 0.08f * cos(TWO_PI * c + 0.6f)) * h
                ),
                radius = radius * 0.7f,
                alpha = 0.18f
            )
        }
    }
}

private fun DrawScope.drawBlob(
    color: Color,
    center: Offset,
    radius: Float,
    alpha: Float
) {
    if (radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
