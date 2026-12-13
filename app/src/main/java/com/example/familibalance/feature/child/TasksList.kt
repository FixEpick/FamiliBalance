package com.example.familibalance.feature.child

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestFrequency
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.ui.components.EmojiIcon
import com.example.familibalance.ui.components.TaskCard
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.util.currencyString
import com.example.familibalance.util.rewardCurrencySymbol
import com.example.familibalance.util.systemDesc
import com.example.familibalance.util.systemTitle

/**
 * Список заданий ребёнка без ViewModel: бонусные, встроенные,
 * дневник, кастомные и пустое состояние. Нажатия транслируются
 * наружу по стабильному ключу квеста.
 */
@Composable
internal fun TasksList(
    child: ChildProfileState,
    isProcessingAction: Boolean,
    onExecuteQuest: (String) -> Unit,
    onClaimQuest: (String, Offset) -> Unit,
    modifier: Modifier = Modifier,
    /** Внешнее состояние списка — нужно для прокрутки к заданию с главной. */
    listState: LazyListState = rememberLazyListState()
) {
    val visibleBonusQuests = child.bonusQuests.filter { it.status != QuestStatus.CLAIMED }
    val visibleCustomQuests = child.customQuests.filter { it.isVisible }
    val hasAnyVisibleQuest = (child.isWardrobeVisible && !child.isWardrobeDeleted) ||
        (child.isRoomVisible && !child.isRoomDeleted) ||
        (child.isDiaryVisible && !child.isDiaryDeleted) ||
        visibleCustomQuests.isNotEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp, top = 8.dp, start = 16.dp, end = 16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            // Компактный заголовок с прогрессом: крупное «ЗАДАНИЯ НА СЕГОДНЯ»
            // дублировало главную и не давало понять, сколько уже сделано.
            TasksProgressHeader(progress = remember(child) { tasksProgress(child) })
        }

        if (visibleBonusQuests.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.tasks_bonus_title),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            items(visibleBonusQuests, key = { it.id }, contentType = { "bonus_quest" }) { quest ->
                val key = "bonus:${quest.id}"
                TaskCard(
                    title = quest.title,
                    emoji = "🎁",
                    description = quest.description.ifBlank {
                        stringResource(R.string.tasks_bonus_default_desc)
                    },
                    reward = "+${quest.reward} ${rewardCurrencySymbol()}",
                    status = quest.status,
                    rejectReason = quest.rejectReason,
                    borderColor = com.example.familibalance.ui.theme.StatusYellow,
                    actionEnabled = !isProcessingAction,
                    onExecute = { onExecuteQuest(key) },
                    onClaim = { offset -> onClaimQuest(key, offset) }
                )
            }
        }

        if (child.isWardrobeVisible && !child.isWardrobeDeleted) {
            item {
                TaskCard(
                    title = systemTitle(child.wardrobeTitle),
                    emoji = "👕",
                    description = systemDesc(child.wardrobeDesc),
                    reward = "+${child.wardrobeReward} ${rewardCurrencySymbol()}",
                    frequencyBadge = builtInFreqBadge(child.wardrobeFrequency),
                    status = child.closetStatus,
                    rejectReason = child.closetRejectReason,
                    actionEnabled = !isProcessingAction,
                    onExecute = { onExecuteQuest("closet") },
                    onClaim = { offset -> onClaimQuest("closet", offset) }
                )
            }
        }

        if (child.isRoomVisible && !child.isRoomDeleted) {
            item {
                TaskCard(
                    title = systemTitle(child.roomTitle),
                    emoji = "🧹",
                    description = systemDesc(child.roomDesc),
                    reward = "+${child.roomReward} ${rewardCurrencySymbol()}",
                    frequencyBadge = builtInFreqBadge(child.roomFrequency),
                    status = child.roomStatus,
                    rejectReason = child.roomRejectReason,
                    actionEnabled = !isProcessingAction,
                    onExecute = { onExecuteQuest("room") },
                    onClaim = { offset -> onClaimQuest("room", offset) }
                )
            }
        }

        if (child.isDiaryVisible && !child.isDiaryDeleted) {
            item {
                DiaryTaskCard(
                    child = child,
                    isProcessingAction = isProcessingAction,
                    onExecute = { onExecuteQuest("diary") },
                    onClaim = { offset -> onClaimQuest("diary", offset) }
                )
            }
        }

        if (visibleCustomQuests.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.tasks_custom_title),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            items(visibleCustomQuests, key = { it.id }, contentType = { "custom_quest" }) { quest ->
                val badgeText = when (quest.frequency) {
                    QuestFrequency.ONCE -> stringResource(R.string.freq_once)
                    QuestFrequency.DAILY -> stringResource(R.string.freq_daily)
                    QuestFrequency.WEEKLY -> stringResource(R.string.freq_weekly)
                }
                val claimText = if (quest.status == QuestStatus.READY_TO_CLAIM) {
                    currencyString(R.string.tasks_claim_reward, quest.reward)
                } else {
                    stringResource(R.string.tasks_under_review)
                }
                val key = "custom:${quest.id}"
                TaskCard(
                    title = quest.title,
                    emoji = "📋",
                    description = quest.description.ifBlank {
                        stringResource(R.string.tasks_custom_default_desc)
                    },
                    reward = "+${quest.reward} ${rewardCurrencySymbol()}",
                    frequencyBadge = badgeText,
                    status = quest.status,
                    rejectReason = quest.rejectReason,
                    claimButtonText = claimText,
                    actionEnabled = !isProcessingAction,
                    onExecute = { onExecuteQuest(key) },
                    onClaim = { offset -> onClaimQuest(key, offset) }
                )
            }
        }

        if (!hasAnyVisibleQuest) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .glassCard(),
                    shape = GlassCardShape,
                    colors = CardDefaults.cardColors(containerColor = GlassBackground)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmojiIcon(emoji = "📭", size = 48.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.tasks_empty_title),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.tasks_empty_subtitle),
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
