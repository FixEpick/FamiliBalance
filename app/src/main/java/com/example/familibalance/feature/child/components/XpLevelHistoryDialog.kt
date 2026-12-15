package com.example.familibalance.feature.child.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.HistoryType
import com.example.familibalance.feature.child.screens.localizedHistoryTitle
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.util.GamificationEngine

/** «+28 XP» в arg записи REWARD_MULTIPLIER («×1.25 (…) • +28 XP»). */
private val XP_ARG_REGEX = Regex("""\+(\d+)\s*XP""")

private data class XpHistoryEntry(
    /** Уникальный ключ строки: sortKey + индекс (время может совпадать). */
    val id: String,
    val item: HistoryData,
    /** Начисленный XP; null у LEVEL_UP (уровень без прямой XP-записи). */
    val xpGain: Int?,
    val isLevelUp: Boolean,
    /** Ключ хронологической сортировки (yyyyMMddHHmm). */
    val sortKey: String
)

/** «dd.MM.yyyy» + «HH:mm» → «yyyyMMddHHmm»; битые значения — в конец. */
private fun historySortKey(item: HistoryData): String {
    val d = item.date.split(".")
    val t = item.time.split(":")
    return if (d.size == 3 && t.size >= 2) {
        "${d[2]}${d[1]}${d[0]}${t[0].padStart(2, '0')}${t[1].padStart(2, '0')}"
    } else {
        "99999999${item.date}${item.time}"
    }
}

/**
 * Диалог «История уровня и опыта»: текущий уровень/ранг/XP-прогресс,
 * разбивка множителя и хронологический список начислений XP
 * и повышений уровня из [ChildProfileState.historyItems].
 *
 * Источники записей:
 *  - REWARD_MULTIPLIER — «+N XP» парсится из arg;
 *  - BONUS_CHEST с amountValue == null — XP-сундук, arg = количество XP;
 *  - LEVEL_UP — повышение уровня (денежный coinBonus, XP не хранится).
 */
@Composable
fun XpLevelHistoryDialog(
    child: ChildProfileState,
    onDismiss: () -> Unit
) {
    val rankName = stringResource(
        GamificationEngine.rankTitleRes(GamificationEngine.rankForLevel(child.level))
    )
    val xpForNext = GamificationEngine.xpToNextLevel(child.level)
    val multiplier = GamificationEngine.totalMultiplier(child.level, child.streakDays)

    val entries = remember(child.historyItems) {
        child.historyItems
            // Дедуп: слияние профилей и повторные записи давали строки
            // с одинаковыми type/arg/временем — в UI это выглядело как дубли.
            .distinctBy {
                "${it.type}|${it.arg}|${it.date}|${it.time}|${it.amountValue}|${it.title}"
            }
            .mapNotNull { item ->
                val xp = when (item.type) {
                    HistoryType.REWARD_MULTIPLIER ->
                        XP_ARG_REGEX.find(item.arg ?: "")
                            ?.groupValues?.get(1)?.toIntOrNull()
                    HistoryType.BONUS_CHEST ->
                        if (item.amountValue == null) item.arg?.toIntOrNull() else null
                    else -> null
                }
                val isLevelUp = item.type == HistoryType.LEVEL_UP
                if (xp == null && !isLevelUp) {
                    null
                } else {
                    XpHistoryEntry(
                        id = "",
                        item = item,
                        xpGain = xp,
                        isLevelUp = isLevelUp,
                        sortKey = historySortKey(item)
                    )
                }
            }
            .sortedBy { it.sortKey }
            // Ключ строки — sortKey + позиция: две награды в одну минуту
            // больше не дают коллизию ключей LazyColumn.
            .mapIndexed { index, entry -> entry.copy(id = "${entry.sortKey}#$index") }
    }

    AppDialog(
        onDismissRequest = onDismiss,
        // Крупный диалог ~92% ширины и ~85% высоты экрана:
        // шапка (уровень/ранг/XP/множитель) и кнопка «Закрыть»
        // закреплены, список записей прокручивается между ними.
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.85f)
            ) {
                // Закреплённая шапка: заголовок + текущий прогресс.
                Text(
                    text = stringResource(R.string.child_xp_history_title),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Текущий уровень + ранг
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = LocalAppPalette.current.primaryNeon.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.child_level_badge, child.level),
                            color = LocalAppPalette.current.primaryNeon,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = rankName,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Прогресс XP до следующего уровня
                Text(
                    text = stringResource(R.string.child_xp_progress, child.xp, xpForNext),
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Текущая разбивка множителя
                Text(
                    text = stringResource(
                        R.string.mult_breakdown,
                        multiplier,
                        GamificationEngine.levelMultiplier(child.level),
                        GamificationEngine.streakMultiplier(child.streakDays)
                    ),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Прокручиваемый список — занимает всё оставшееся место,
                // плавно скроллится даже при 1000+ записях.
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (entries.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.child_xp_history_empty),
                                color = TextMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    } else {
                        items(
                            entries,
                            key = { it.id },
                            contentType = { "xp_history" }
                        ) { entry ->
                            XpHistoryRow(entry)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_close),
                    color = LocalAppPalette.current.primaryNeon,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun XpHistoryRow(entry: XpHistoryEntry) {
    val item = entry.item
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = localizedHistoryTitle(item),
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${item.date} • ${item.time}",
                color = TextMuted,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = if (entry.isLevelUp) {
                StatusGreen.copy(alpha = 0.18f)
            } else {
                LocalAppPalette.current.primaryNeon.copy(alpha = 0.18f)
            },
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = entry.xpGain?.let { "+$it XP" }
                    ?: stringResource(R.string.child_xp_history_level_up),
                color = if (entry.isLevelUp) StatusGreen else LocalAppPalette.current.primaryNeon,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
