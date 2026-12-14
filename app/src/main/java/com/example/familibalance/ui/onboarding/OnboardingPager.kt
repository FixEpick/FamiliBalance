package com.example.familibalance.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.ConfettiOverlay
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** Пауза между «Начать» и переходом: конфетти успевает появиться. */
private const val FINISH_CELEBRATION_MS = 420L

/**
 * Pager слайдов онбординга: анимированный индикатор шагов,
 * сцена с параллаксом и заметная кнопка «Начать» на последнем слайде.
 *
 * Индикатор и кнопка вынесены в OnboardingControls.kt — файл держим
 * компактным, а элементы переиспользуются.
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
    val reduced = rememberReducedMotion()

    var confettiTrigger by remember { mutableIntStateOf(0) }
    var finishing by remember { mutableStateOf(false) }

    fun goBack() {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else if (onFirstPageBack != null) {
            onFirstPageBack()
        } else {
            onExitRequest()
        }
    }

    /**
     * Финальный переход. Сначала запускаем конфетти, потом уходим на экран
     * входа: без короткой паузы пользователь не успевает увидеть салют.
     * При «Убрать анимации» уходим сразу и без частиц.
     */
    fun finishWithCelebration() {
        if (finishing) return
        finishing = true
        if (reduced) {
            onFinish()
            return
        }
        confettiTrigger += 1
        scope.launch {
            delay(FINISH_CELEBRATION_MS)
            onFinish()
        }
    }

    BackHandler { goBack() }

    Box(modifier = Modifier.fillMaxSize()) {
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
                    // «Пропустить» — чистое текстовое действие без рамки и
                    // подложки: лишний контейнер делал его тяжелее обычной
                    // ссылки. Зона нажатия при этом не меньше 48 dp.
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onFinish() }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            color = TextSecondary,
                            fontSize = 14.sp,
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
                            finishWithCelebration()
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

        // Салют на финальном «Начать». Оверлей не перехватывает касания.
        ConfettiOverlay(
            trigger = confettiTrigger,
            modifier = Modifier.fillMaxSize()
        )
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
