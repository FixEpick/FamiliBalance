package com.example.familibalance.feature.child.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.theme.icons.ClayIcon
import com.example.familibalance.util.*
import java.time.LocalDate
import java.util.Locale

/**
 * Единая «Карточка ранга» с гибридным подходом:
 * - Тёмная тема: акцентный градиент, белый текст, золотой бейдж, светлая кнопка.
 * - Светлая тема: плотный белый фон, контрастный темный текст, обводка, акцентная кнопка.
 */
@Composable
fun UnifiedStreakCard(
    streakDays: Int,
    lastStreakDate: String,
    perfectDaysStreak: Int,
    onCheckIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val activeFlames = if (streakDays == 0) 0 else ((streakDays - 1) % 7) + 1
    val checkedToday = lastStreakDate.isNotBlank() &&
            lastStreakDate == LocalDate.now().toString()
    val multiplier = GamificationEngine.streakMultiplier(streakDays)
    val multiplierText = String.format(Locale.US, "x%.2f", multiplier)

    val xpBonus = GamificationEngine.perfectDayXpBonus(perfectDaysStreak)
    val bonusPercent = (xpBonus * 100).toInt()

    val cardShape = RoundedCornerShape(24.dp)
    val isDark = theme.isDark

    val cardModifier = if (isDark) {
        val cardBrush = Brush.linearGradient(
            colors = listOf(
                theme.accent,
                theme.backgroundGradientEnd
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
        modifier
            .fillMaxWidth()
            .glassCard()
            .clip(cardShape)
            .background(cardBrush)
    } else {
        modifier
            .fillMaxWidth()
            .glassCard()
            .clip(cardShape)
            .background(Color.White)
    }

    Box(
        modifier = cardModifier
    ) {
        if (isDark) {
            // Светлый блик сверху-слева для объема на темной теме
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = 450f
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Верхняя часть: Иконка огня + Текст дней + Бейдж с множителем
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDark) Color.White.copy(alpha = 0.22f) else theme.accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    ClayIcon(type = CloudIconType.STREAK, size = 38.dp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.child_streak_compact, streakDays),
                        color = if (isDark) Color.White else TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.child_streak_bonus),
                        color = if (isDark) Color.White.copy(alpha = 0.85f) else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Бейдж с множителем — акцентный цвет темы
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.accent)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = multiplierText,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Средняя часть: Полоса прогресса на 7 дней
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (day in 1..7) {
                    val isActive = day <= activeFlames
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isActive) {
                                        if (isDark) Color.White.copy(alpha = 0.95f) else theme.accent
                                    } else {
                                        if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFE5E7EB)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            CloudStyleIcon(
                                type = CloudIconType.STREAK,
                                size = 20.dp,
                                modifier = Modifier.alpha(if (isActive) 1f else 0.4f)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$day",
                            color = if (isDark) {
                                Color.White.copy(alpha = if (isActive) 1f else 0.6f)
                            } else {
                                if (isActive) theme.accent else TextSecondary
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(
                color = if (isDark) Color.White.copy(alpha = 0.2f) else TextSecondary.copy(alpha = 0.15f),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Нижняя часть: Идеальные дни + Кнопка чек-ина
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClayIcon(type = CloudIconType.STAR, size = 14.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.child_perfect_days_title),
                            color = if (isDark) Color.White else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (perfectDaysStreak > 0) {
                            pluralStringResource(R.plurals.child_perfect_days_streak, perfectDaysStreak, perfectDaysStreak) +
                                    if (bonusPercent > 0) " (+$bonusPercent% XP)" else ""
                        } else {
                            stringResource(R.string.child_perfect_days_hint)
                        },
                        color = if (isDark) Color.White.copy(alpha = 0.9f) else TextSecondary,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (checkedToday) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color.White.copy(alpha = 0.25f) else StatusGreen.copy(alpha = 0.15f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        ClayIcon(
                            type = CloudIconType.CHECK,
                            size = 13.dp,
                            baseColor = if (isDark) Color.White else StatusGreen
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.child_streak_checked_short),
                            color = if (isDark) Color.White else StatusGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            FeedbackManager.playCoin(context, haptic)
                            onCheckIn()
                        },
                        modifier = Modifier
                            .height(36.dp)
                            .bounceClick(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color.White else theme.accent,
                            contentColor = if (isDark) theme.accent else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClayIcon(
                                type = CloudIconType.STREAK,
                                size = 14.dp,
                                baseColor = if (isDark) theme.accent else Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.child_streak_checkin),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
