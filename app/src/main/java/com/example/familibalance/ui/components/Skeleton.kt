package com.example.familibalance.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.rememberReducedMotion

/**
 * Скелетон-заглушка на время загрузки данных.
 *
 * Раньше на холодном старте вместо контента появлялся текст «Нет данных» —
 * пользователь не понимал, это ошибка или ещё грузится. Скелетон показывает
 * форму будущего контента и мягко пульсирует.
 *
 * Пульсация — единственная анимация: при «Убрать анимации» блок просто
 * замирает на средней прозрачности.
 */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    height: Dp = 16.dp
) {
    val theme = LocalAppTheme.current
    val reduced = rememberReducedMotion()
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonPulse"
    )
    val base = GlassStroke.copy(alpha = if (reduced) 0.6f else pulse)
        .compositeOver(theme.cardBackground)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(base)
    )
}

/**
 * Скелетон главного экрана ребёнка: hero-карточка, полоса стрика
 * и два блока списка. Повторяет ритм настоящего экрана, чтобы при
 * загрузке не «прыгала» вёрстка.
 */
@Composable
fun ChildHomeSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SkeletonBlock(height = 180.dp, shape = RoundedCornerShape(24.dp))
        SkeletonBlock(height = 96.dp, shape = RoundedCornerShape(24.dp))
        SkeletonBlock(height = 28.dp, shape = RoundedCornerShape(8.dp))
        SkeletonBlock(height = 88.dp, shape = RoundedCornerShape(20.dp))
        SkeletonBlock(height = 88.dp, shape = RoundedCornerShape(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
    }
}
