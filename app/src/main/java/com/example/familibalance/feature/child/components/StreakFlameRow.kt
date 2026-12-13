package com.example.familibalance.feature.child.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.familibalance.ui.components.EmojiIcon
import com.example.familibalance.ui.theme.CloudGlyph
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.CloudStyleIcon
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.glassCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Тёплая «огненная» палитра — одинакова в тёмной и светлой темах. */
private val FireOrange = Color(0xFFFF8A3D)
private val FireAmber = Color(0xFFFFC64D)
private val FireDeep = Color(0xFFFF6B1A)

/**
 * Карточка серии «Огненные карточки»: заголовок со счётчиком и 7 ячеек-дней.
 *
 * Состояния ячеек:
 * - пройденный день — тёплый градиент, тёплая рамка и яркий огонёк;
 * - сегодняшний (ещё не засчитан) — светящаяся рамка и подсказка «Жми»,
 *   по тапу — виброотклик, пружинная анимация и чек-ин;
 * - будущие — полупрозрачные с тонкой обводкой.
 *
 * При 7/7 блок коротко «вспыхивает» и под ячейками появляется
 * поздравительный бейдж; со следующего дня шкала начинается заново.
 */
@Composable
fun StreakFlameCard(
    streakDays: Int,
    lastStreakDate: String,
    onCheckIn: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val activeDays = if (streakDays == 0) 0 else ((streakDays - 1) % 7) + 1
    val checkedToday = lastStreakDate.isNotBlank() &&
        lastStreakDate == java.time.LocalDate.now().toString()
    val todayIndex = if (checkedToday) activeDays else activeDays + 1
    val weekDone = checkedToday && activeDays == 7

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
                // Иллюстрация вместо эмодзи: тот же набор, что в навигации
                // и карточках заданий.
                CloudStyleIcon(
                    type = CloudIconType.STREAK,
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
                        glowAlpha = if (day <= activeDays) glowAlpha else 0f,
                        tapHint = tapHint,
                        checkInDescription = checkInDescription,
                        onCheckIn = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCheckIn()
                        }
                    )
                }
            }

            if (weekDone) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(FireOrange.copy(alpha = 0.22f), FireAmber.copy(alpha = 0.22f))
                            )
                        )
                        .border(1.dp, FireAmber.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🎉 $weekDoneText",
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

/**
 * Одна «огненная» ячейка дня: пройденная — тёплый градиент с огоньком,
 * сегодняшняя — светящаяся рамка с подсказкой, будущая — полупрозрачная.
 */
@Composable
private fun RowScope.FireDayCell(
    isDone: Boolean,
    isToday: Boolean,
    glowAlpha: Float,
    tapHint: String,
    checkInDescription: String,
    onCheckIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val shape = RoundedCornerShape(12.dp)

    val borderColor = when {
        isDone -> FireAmber.copy(alpha = 0.85f)
        isToday -> FireOrange
        else -> TextMuted.copy(alpha = 0.3f)
    }
    val backgroundBrush: Brush = when {
        isDone -> Brush.linearGradient(listOf(FireDeep, FireAmber))
        isToday -> Brush.linearGradient(
            listOf(FireOrange.copy(alpha = 0.12f), FireAmber.copy(alpha = 0.06f))
        )
        else -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(shape)
            .background(backgroundBrush)
            .border(if (isToday) 2.dp else 1.dp, borderColor, shape)
            .shadow(
                elevation = (10f * glowAlpha).dp,
                shape = shape,
                ambientColor = FireAmber,
                spotColor = FireAmber
            )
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
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            isDone -> CloudGlyph(
                type = CloudIconType.STREAK,
                size = 20.dp,
                tint = FireOrange
            )
            isToday -> Column(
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
            else -> Unit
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
                EmojiIcon(
                    emoji = "✕",
                    size = 22.dp,
                    color = LocalAppPalette.current.primaryNeon,
                    fontWeight = FontWeight.Bold,
                    contentDescription = closeDesc
                )
            }
        }
    }
}
