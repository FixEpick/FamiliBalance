package com.example.familibalance.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.familibalance.R
import com.example.familibalance.ui.components.GameButton
import com.example.familibalance.ui.components.GameButtonVariant
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.rememberReducedMotion
import com.example.familibalance.util.FeedbackManager

/** Размер точки индикатора шагов. */
private val DOT_SIZE = 8.dp

/** Расстояние между точками индикатора. */
private val DOT_GAP = 6.dp

/**
 * Индикатор шагов онбординга.
 *
 * Раньше каждая точка расширялась независимо — при переходе экран мигал
 * четырьмя одновременными анимациями. Теперь акцентная «пилюля» физически
 * переезжает на позицию активного шага: движение читается как одно событие,
 * а точки под ней плавно меняют цвет (пройденные — приглушённый акцент).
 */
@Composable
fun OnboardingStepIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    val accent = AccentColor
    val pillOffset by animateDpAsState(
        targetValue = (DOT_SIZE + DOT_GAP) * currentPage.toFloat(),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "stepPillOffset"
    )

    Box(modifier = modifier.height(DOT_SIZE)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DOT_GAP),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { index ->
                val completed = index < currentPage
                val color by animateColorAsState(
                    targetValue = when {
                        // Активная точка скрыта: её место занимает пилюля.
                        index == currentPage -> Color.Transparent
                        completed -> accent.copy(alpha = 0.55f)
                        else -> GlassStroke
                    },
                    animationSpec = tween(durationMillis = 240),
                    label = "stepDotColor"
                )
                Box(
                    modifier = Modifier
                        .size(DOT_SIZE)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }

        // Пилюля рисуется поверх дорожки и переезжает пружиной-твином.
        Box(
            modifier = Modifier
                // Смещение — в Layout-фазе: анимация не пересобирает композицию.
                .offset { IntOffset(pillOffset.roundToPx(), 0) }
                .size(DOT_SIZE)
                .shadow(6.dp, CircleShape, ambientColor = accent, spotColor = accent)
                .clip(CircleShape)
                .background(accent)
        )
    }
}

/**
 * Кнопка «Далее» / «Начать». На последнем слайде получает мягкое
 * пульсирующее свечение вокруг акцентной кнопки.
 */
@Composable
fun OnboardingCtaButton(
    isLastPage: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val accent = AccentColor
    val reduced = rememberReducedMotion()

    val pulse by rememberInfiniteTransition(label = "ctaGlow").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ctaGlowValue"
    )
    // При «Убрать анимации» свечение фиксируется на среднем уровне:
    // кнопка остаётся заметной, но не мигает.
    val glow = if (reduced) 0.6f else pulse

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isLastPage) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = accent.copy(alpha = glow),
                        spotColor = accent.copy(alpha = glow)
                    )
            )
        }
        GameButton(
            text = stringResource(
                if (isLastPage) R.string.onboarding_start else R.string.onboarding_next
            ),
            icon = if (isLastPage) GameIconType.Rocket else GameIconType.ArrowForward,
            variant = GameButtonVariant.Lime,
            onClick = {
                FeedbackManager.playClick(context, haptic)
                onClick()
            },
            height = if (isLastPage) 58.dp else 52.dp
        )
    }
}
