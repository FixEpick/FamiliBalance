package com.example.familibalance.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.example.familibalance.ui.theme.design.MotionTokens

/**
 * Псевдо-3D для «глиняного» интерфейса: наклон в перспективе, продавливание
 * при нажатии и бегущий блик. Настоящего 3D-движка нет — всё на `graphicsLayer`
 * и `drawWithContent`, поэтому работает на API 24 без единой зависимости.
 *
 * `cameraDistance` задаётся в пикселях: без него Compose «сплющивает»
 * перспективу и наклон выглядит как растяжение.
 */

/** Наклон плоскости в перспективе. Углы в градусах. */
fun Modifier.tilt3d(
    pitchDegrees: Float = 0f,
    rollDegrees: Float = 0f,
    cameraDistanceFactor: Float = 8f
): Modifier = graphicsLayer {
    rotationX = pitchDegrees
    rotationY = rollDegrees
    cameraDistance = cameraDistanceFactor * density
}

/**
 * «Продавливание» карточки при нажатии: сжатие + лёгкий наклон верхней кромки.
 *
 * Отличие от [bounceClick]: тот только масштабирует, а этот добавляет
 * наклон — карточка реагирует как физическая кнопка. Индикация нажатия
 * отключена у вызывающего `clickable`, поэтому interactionSource
 * нужно передавать один и тот же.
 */
@Composable
fun Modifier.press3d(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    scaleDown: Float = MotionTokens.TAP_SCALE,
    pressTiltDegrees: Float = 4.5f
): Modifier {
    val reduced = rememberReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val active = pressed && enabled

    val scale by animateFloatAsState(
        targetValue = if (active) scaleDown else 1f,
        animationSpec = MotionTokens.TAP.asSpec<Float>(),
        label = "press3dScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (active) motionAmplitude(pressTiltDegrees, reduced) else 0f,
        animationSpec = MotionTokens.TAP.asSpec<Float>(),
        label = "press3dTilt"
    )

    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        rotationX = tilt
        cameraDistance = 8f * density
    }
}

/**
 * Бегущий блик поверх содержимого (заголовок, логотип).
 *
 * [progress] читается в фазе отрисовки, поэтому проход блика не вызывает
 * рекомпозицию. `CompositingStrategy.Offscreen` + `BlendMode.SrcAtop`
 * нужны, чтобы блик лёг только на нарисованные пиксели, а не прямоугольником
 * по всему размеру элемента.
 */
fun Modifier.shimmerSweep(
    progress: () -> Float,
    highlight: Color = Color.White,
    peakAlpha: Float = 0.5f,
    bandFraction: Float = 0.45f
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val p = progress()
        if (p <= 0f || p >= 1f) return@drawWithContent
        val band = size.width * bandFraction
        val x = -band + p * (size.width + band * 2f)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    highlight.copy(alpha = peakAlpha),
                    Color.Transparent
                ),
                start = Offset(x, 0f),
                end = Offset(x + band, size.height * 0.35f)
            ),
            blendMode = BlendMode.SrcAtop
        )
    }
