package com.example.familibalance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.familibalance.ui.theme.rememberReducedMotion
import kotlin.math.max

/** Длительность «волны» смены темы. */
private const val WAVE_MS = 650

/**
 * Вспышка-волна при смене темы.
 *
 * Палитра и так перетекает за 320 мс (`FamiliBalanceTheme`), но переход
 * читался как «просто перекрасилось». Волна от центра экрана в цвете нового
 * акцента даёт понятный момент «тема применилась».
 *
 * Оверлей чисто визуальный: касаний не перехватывает, при включённой
 * настройке «Убрать анимации» не показывается.
 */
@Composable
fun ThemeChangeWave(
    themeId: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val reduced = rememberReducedMotion()
    // Стартовое значение равно текущему: при первом показе волны нет.
    var previousId by remember { mutableStateOf(themeId) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(themeId) {
        if (themeId != previousId) {
            previousId = themeId
            if (!reduced) {
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = WAVE_MS, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val radius = max(size.width, size.height) * 1.15f * p
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = (1f - p) * 0.30f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}
