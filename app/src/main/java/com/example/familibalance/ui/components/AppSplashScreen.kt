package com.example.familibalance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.BuildConfig
import com.example.familibalance.R
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.motionAmplitude
import com.example.familibalance.ui.theme.rememberDeviceTilt
import com.example.familibalance.ui.theme.rememberReducedMotion
import com.example.familibalance.ui.theme.shimmerSweep

/** Диаметр вращающегося кольца вокруг логотипа. */
private val RING_SIZE = 208.dp

/** Размер иконки логотипа. */
private val LOGO_SIZE = 96.dp

/**
 * Стартовый экран: «живой» градиентный фон, пружинное появление логотипа,
 * вращающееся кольцо и блик по названию приложения.
 *
 * Цвета берутся из активной темы (LocalAppTheme), а не из констант
 * COSMIC-палитры. Иначе у ребёнка со светлой темой заставка была тёмной
 * и после загрузки профиля экран резко «прыгал» в белый.
 *
 * Логотип наклоняется за устройством (псевдо-3D): на экране загрузки
 * это единственный элемент, и лёгкий отклик на наклон заметно оживляет
 * ожидание. При включённой настройке «Убрать анимации» движение отключено.
 */
@Composable
fun AppSplashScreen() {
    val theme = LocalAppTheme.current
    val reduced = rememberReducedMotion()
    val tilt = rememberDeviceTilt(maxPitchDegrees = 9f, maxRollDegrees = 11f)
    val transition = rememberInfiniteTransition(label = "splash")

    val floatOffset by transition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashFloat"
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashGlow"
    )
    val ringAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashRing"
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashShimmer"
    )

    // Пружинное появление логотипа: «выпрыгивает» с лёгким овершутом.
    val entry = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) entry.snapTo(1f) else entry.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 240f))
    }

    val amplitude = motionAmplitude(1f, reduced)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedMeshBackground(
            baseColors = listOf(theme.background, theme.backgroundGradientEnd),
            blobs = listOf(theme.accent, theme.accent, Color.White)
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Мягкое свечение под логотипом.
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .graphicsLayer { alpha = glowAlpha }
                        .shadow(
                            elevation = 40.dp,
                            shape = CircleShape,
                            ambientColor = theme.accent,
                            spotColor = theme.accent
                        )
                )

                // Незамкнутое кольцо: вращается и читается как «загрузка»,
                // не будучи индикатором прогресса (прогресса у нас нет).
                Canvas(modifier = Modifier.size(RING_SIZE)) {
                    val stroke = 3.dp.toPx()
                    drawArc(
                        color = theme.accent.copy(alpha = 0.85f),
                        startAngle = ringAngle,
                        sweepAngle = 78f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = theme.accent.copy(alpha = 0.30f),
                        startAngle = ringAngle + 180f,
                        sweepAngle = 44f,
                        useCenter = false,
                        style = Stroke(width = stroke * 0.7f, cap = StrokeCap.Round)
                    )
                }

                GameIcon(
                    icon = GameIconType.Family,
                    tint = theme.accent,
                    size = LOGO_SIZE,
                    modifier = Modifier.graphicsLayer {
                        val scale = entry.value
                        scaleX = scale
                        scaleY = scale
                        alpha = scale.coerceIn(0f, 1f)
                        // Псевдо-3D: наклон за устройством + медленное «дыхание».
                        rotationX = tilt.pitch.value * amplitude + floatOffset * 0.22f * amplitude
                        rotationY = tilt.roll.value * amplitude
                        cameraDistance = 14f * density
                    }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.app_name),
                color = theme.primaryText,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier
                    .graphicsLayer { alpha = entry.value.coerceIn(0f, 1f) }
                    .shimmerSweep(progress = { shimmer })
            )
        }

        // Debug-сборка: маленькая плашка вместо Toast поверх старта.
        // В release-сборке этот блок не компилируется в UI-элемент.
        if (BuildConfig.DEBUG) {
            val debugLabel = stringResource(R.string.debug_build_toast)
            val chipShape = RoundedCornerShape(8.dp)
            Text(
                text = "DEBUG",
                color = theme.primaryText.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
                    .clip(chipShape)
                    .background(theme.accent.copy(alpha = 0.18f))
                    .border(1.dp, theme.accent.copy(alpha = 0.55f), chipShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .semantics { contentDescription = debugLabel }
            )
        }
    }
}
