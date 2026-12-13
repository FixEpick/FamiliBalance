package com.example.familibalance.feature.child.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.util.*
import com.example.familibalance.ui.components.EmojiIcon
import com.example.familibalance.ui.theme.*

/**
 * Компактная карточка стрика: заголовок «Серия без штрафов: X/7 дн»,
 * мини-шкала из 7 огоньков, бейдж бонуса и кнопка чек-ина —
 * всё в 1–2 строки вместо полноразмерного календаря.
 */
@Composable
fun StreakFlameCard(
    streakDays: Int,
    lastStreakDate: String,
    onCheckIn: () -> Unit
) {
    val activeFlames = if (streakDays == 0) 0 else ((streakDays - 1) % 7) + 1
    val checkedToday = lastStreakDate.isNotBlank() &&
        lastStreakDate == java.time.LocalDate.now().toString()

    val theme = LocalAppTheme.current
    val checkInDescription = stringResource(R.string.child_streak_checkin)
    // Индекс сегодняшнего дня в цикле 7 дней: если сегодня ещё не отмечено —
    // это первый свободный квадратик.
    val todayIndex = if (checkedToday) activeFlames else activeFlames + 1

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
                // Иконка серии: огонёк в акцентной плашке вместо иконки персонажа.
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🔥", fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(10.dp))
                // Заголовок со счётчиком — всегда одной строкой.
                Text(
                    text = stringResource(R.string.child_streak_compact, streakDays),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Семь интерактивных квадратиков вместо мелких иконок.
            // Пройденные — с галочкой, сегодняшний пустой — по тапу
            // отмечается, счётчик серии обновляется.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (day in 1..7) {
                    StreakDayBox(
                        isDone = day <= activeFlames,
                        isToday = !checkedToday && day == todayIndex,
                        accent = theme.accent,
                        onCheckMarkColor = theme.onAccentText,
                        checkInDescription = checkInDescription,
                        onCheckIn = onCheckIn
                    )
                }
            }
        }
    }
}

/**
 * Один день серии: залитый квадратик с галочкой (пройден),
 * активный пустой (сегодня, тап = отметка) или приглушённый (впереди).
 */
@Composable
private fun RowScope.StreakDayBox(
    isDone: Boolean,
    isToday: Boolean,
    accent: Color,
    onCheckMarkColor: Color,
    checkInDescription: String,
    onCheckIn: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val background = when {
        isDone -> accent
        isToday -> accent.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val border = when {
        isDone -> accent
        isToday -> accent.copy(alpha = 0.65f)
        else -> TextMuted.copy(alpha = 0.3f)
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .height(34.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .then(
                if (isToday) {
                    Modifier
                        .clickable(onClick = onCheckIn)
                        .semantics { contentDescription = checkInDescription }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isDone) {
            Text(
                text = "✓",
                color = onCheckMarkColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Баннер бонуса за стрик с кнопкой скрытия. */
@Composable
fun StreakBonusBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LocalAppPalette.current.primaryNeon.copy(alpha = 0.15f)),
        border = BorderStroke(1.5.dp, LocalAppPalette.current.primaryNeon)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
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
