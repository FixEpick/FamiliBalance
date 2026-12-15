package com.example.familibalance.feature.child.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.StatusGreen
import com.example.familibalance.ui.theme.StatusYellow
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.feature.child.streakUiState
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.ui.theme.icons.ClayIcon
import com.example.familibalance.ui.theme.icons.ClayStreakCellState
import com.example.familibalance.ui.theme.icons.ClayStreakDayCell
import com.example.familibalance.ui.theme.icons.FireAmber
import com.example.familibalance.ui.theme.icons.FireOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Карточка серии «Серия без штрафов»: заголовок со счётчиком и 7 ячеек-дней.
 *
 * Переработана под общий «глиняный» стиль (см. `ClayStreakDayCell`):
 * раньше ячейки были плоскими — жёсткий бордер, линейный оранжевый
 * градиент и `shadow`-свечение, — и на фоне объёмных карточек выглядели
 * как элементы другого приложения.
 *
 * Состояния ячеек:
 * - пройденный день — тёплый глиняный медальон с пламенем;
 * - сегодняшний (ещё не засчитан) — пустая плитка с акцентной кромкой
 *   и подсказкой «Жми», по тапу — виброотклик, пружина и чек-ин;
 * - будущие — тихие плитки без блика, чтобы не спорить с активными днями.
 *
 * При 7/7 блок коротко «вспыхивает» и под ячейками появляется бейдж;
 * со следующего дня шкала начинается заново.
 */
@Composable
fun StreakFlameCard(
    streakDays: Int,
    lastStreakDate: String,
    onCheckIn: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    // Единый снимок состояния серии: из него рисуются счётчик, ячейки,
    // свечение и плашка статуса — расхождение между ними невозможно.
    val streak = streakUiState(streakDays, lastStreakDate)
    val activeDays = streak.activeDays
    val checkedToday = streak.checkedToday
    val todayIndex = streak.todayIndex
    val weekDone = streak.weekDone

    val checkInDescription = stringResource(R.string.child_streak_checkin)
    val tapHint = stringResource(R.string.child_streak_tap_hint)
    val weekDoneText = stringResource(R.string.child_streak_week_done)

    // Мягкая анимация числа в заголовке: 0/7 → 1/7 происходит пружинкой.
    val animatedCount by animateFloatAsState(
        targetValue = activeDays.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "streakCount"
    )

    // Праздничная вспышка на 7/7.
    var celebration by remember { mutableStateOf(false) }
    LaunchedEffect(weekDone) {
        if (weekDone) {
            celebration = true
            delay(1600)
            celebration = false
        }
    }
    val glowAlpha by animateFloatAsState(
        targetValue = if (celebration) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "streakCelebration"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Иллюстрация вместо эмодзи: растровая иконка набора
                // fix_all_icons_complete.
                FixIcon(
                    type = FixIconType.RATE_STREAK_FIRE,
                    size = 36.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(
                        R.string.child_streak_compact,
                        animatedCount.roundToInt()
                    ),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (day in 1..7) {
                    FireDayCell(
                        isDone = day <= activeDays,
                        isToday = !checkedToday && day == todayIndex,
                        // Лямбда: вспышка читается в Draw-фазе, без рекомпозиции.
                        glowAlpha = { if (day <= activeDays) glowAlpha else 0f },
                        tapHint = tapHint,
                        checkInDescription = checkInDescription,
                        onCheckIn = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCheckIn()
                        }
                    )
                }
            }

            if (streakDays > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                // Плашка статуса — тот же снимок streakUiState, что и ячейки.
                Text(
                    text = stringResource(
                        when {
                            !streak.isAlive -> R.string.child_streak_status_broken
                            streak.willBreakToday -> R.string.child_streak_status_breaking
                            else -> R.string.child_streak_status_alive
                        }
                    ),
                    color = when {
                        !streak.isAlive -> TextSecondary
                        streak.willBreakToday -> StatusYellow
                        else -> StatusGreen
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2
                )
            }

            if (weekDone) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FireAmber.copy(alpha = 0.14f))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Праздник недели — иконка «идеального дня» из набора.
                        FixIcon(
                            type = FixIconType.RATE_PERFECT_DAY,
                            size = 20.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = weekDoneText,
                            color = FireAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Одна ячейка дня: вся «глина» — в [ClayStreakDayCell], здесь остаётся
 * только поведение (тап, виброотклик, пружина) и подсказка «+ / Жми».
 */
@Composable
private fun RowScope.FireDayCell(
    isDone: Boolean,
    isToday: Boolean,
    glowAlpha: () -> Float,
    tapHint: String,
    checkInDescription: String,
    onCheckIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val state = when {
        isDone -> ClayStreakCellState.DONE
        isToday -> ClayStreakCellState.TODAY
        else -> ClayStreakCellState.FUTURE
    }

    ClayStreakDayCell(
        state = state,
        // Сегодняшняя ячейка мягко светится всегда — это «приглашение».
        glowAlpha = { if (isDone) glowAlpha() else if (isToday) 0.35f else 0f },
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .then(
                if (isToday) {
                    Modifier
                        .clickable {
                            scope.launch {
                                // Лёгкое сжатие и «выпрыгивание» при чек-ине.
                                scale.animateTo(
                                    targetValue = 0.88f,
                                    animationSpec = spring(stiffness = Spring.StiffnessHigh)
                                )
                                scale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioHighBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                            onCheckIn()
                        }
                        .semantics { contentDescription = checkInDescription }
                } else {
                    Modifier
                }
            )
    ) {
        if (isToday) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "+",
                    color = FireOrange,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tapHint,
                    color = FireOrange.copy(alpha = 0.85f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/** Баннер бонуса за стрик с кнопкой скрытия. */
@Composable
fun StreakBonusBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LocalAppPalette.current.primaryNeon.copy(alpha = 0.15f)),
        border = BorderStroke(1.5.dp, LocalAppPalette.current.primaryNeon)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                color = LocalAppPalette.current.primaryNeon,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(40.dp)
            ) {
                val closeDesc = stringResource(R.string.a11y_close_button)
                // Крестик теперь из общего глиняного набора: та же толщина
                // и объём, что у остальных иконок, а не текстовый глиф.
                ClayIcon(
                    type = CloudIconType.CROSS,
                    size = 18.dp,
                    baseColor = LocalAppPalette.current.primaryNeon,
                    contentDescription = closeDesc
                )
            }
        }
    }
}
