package com.example.familibalance.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.GameButton
import com.example.familibalance.ui.components.GameButtonVariant
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.util.FeedbackManager
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/**
 * Pager слайдов онбординга: анимированный индикатор шагов,
 * сцена с параллаксом и заметная кнопка «Начать» на последнем слайде.
 */
@Composable
fun OnboardingPager(
    slides: List<OnboardingSlide>,
    onFinish: () -> Unit,
    onFirstPageBack: (() -> Unit)? = null,
    onExitRequest: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == slides.lastIndex

    fun goBack() {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (onFirstPageBack != null) {
            onFirstPageBack()
        } else {
            onExitRequest()
        }
    }

    BackHandler { goBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp, bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnboardingStepIndicator(
                pageCount = slides.size,
                currentPage = pagerState.currentPage,
                modifier = Modifier.weight(1f)
            )
            AnimatedVisibility(
                visible = !isLastPage,
                enter = fadeIn(tween(200)) + expandHorizontally(tween(200)),
                exit = fadeOut(tween(150)) + shrinkHorizontally(tween(150))
            ) {
                TextButton(onClick = onFinish) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = 1
        ) { page ->
            OnboardingSlidePage(
                slide = slides[page],
                pageOffset = {
                    ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .absoluteValue
                        .coerceIn(0f, 1f)
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = !isLastPage,
                enter = fadeIn(tween(200)) + expandHorizontally(tween(200)),
                exit = fadeOut(tween(150)) + shrinkHorizontally(tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                        .clickable { goBack() }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_back),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            OnboardingCtaButton(
                isLastPage = isLastPage,
                onClick = {
                    if (isLastPage) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Анимированный индикатор шагов: активная «пилюля» плавно расширяется. */
@Composable
fun OnboardingStepIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    val accent = AccentColor
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val active = index == currentPage
            val completed = index < currentPage
            val width by animateDpAsState(
                targetValue = if (active) 30.dp else 8.dp,
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                label = "stepWidth"
            )
            val color by animateColorAsState(
                targetValue = if (active || completed) accent else GlassStroke,
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                label = "stepColor"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

/** Слайд: сцена с иконкой, короткий заголовок и пояснение. */
@Composable
private fun OnboardingSlidePage(
    slide: OnboardingSlide,
    pageOffset: () -> Float
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .graphicsLayer {
                val offset = pageOffset()
                scaleX = 1f - offset * 0.06f
                scaleY = 1f - offset * 0.06f
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OnboardingScene(
            slide = slide,
            pageOffset = pageOffset
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(slide.titleRes),
            color = slide.accent,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .graphicsLayer {
                    val offset = pageOffset()
                    alpha = 1f - offset * 0.8f
                    translationY = offset * 12.dp.toPx()
                }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(slide.descRes),
            color = TextPrimary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .graphicsLayer {
                    val offset = pageOffset()
                    alpha = 1f - offset
                    translationY = offset * 6.dp.toPx()
                }
        )
    }
}

/**
 * Кнопка «Далее» / «Начать». На последнем слайде получает мягкое
 * пульсирующее свечение вокруг акцентной кнопки.
 */
@Composable
private fun OnboardingCtaButton(
    isLastPage: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val accent = AccentColor

    val glow by rememberInfiniteTransition(label = "ctaGlow").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ctaGlowValue"
    )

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
