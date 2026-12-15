package com.example.familibalance.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.familibalance.R
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.stripLeadingEmoji
import com.example.familibalance.ui.theme.*
import com.example.familibalance.*
import com.example.familibalance.data.model.*

@Composable
fun TaskCard(
    title: String,
    /** Иллюстративная иконка задания; если не задана — рисуется «список». */
    icon: CloudIconType? = null,
    description: String,
    reward: String,
    status: QuestStatus,
    modifier: Modifier = Modifier,
    rejectReason: String? = null,
    claimButtonText: String? = null,
    frequencyBadge: String? = null,
    /** Краткий отчёт (например, разбивка оценок дневника), показывается
     *  кликабельным текстом при READY_TO_CLAIM; клик открывает AlertDialog. */
    reportText: String? = null,
    borderColor: Color = GlassStroke,
    actionEnabled: Boolean = true,
    onExecute: () -> Unit,
    onClaim: (Offset) -> Unit
) {
    val resolvedClaimText = claimButtonText ?: stringResource(R.string.task_claim_reward)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Иконка задания из набора fix_all_icons_complete; если типа
                // в наборе нет — падаем на глиняный «список».
                val taskIcon = fixIconFor(icon ?: CloudIconType.TASKS)
                if (taskIcon != null) {
                    FixIcon(type = taskIcon, size = 36.dp)
                } else {
                    CloudStyleIcon(
                        type = icon ?: CloudIconType.TASKS,
                        size = 36.dp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title.stripLeadingEmoji(),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            // Награда и частотный бейдж — в FlowRow: если не помещаются
            // в одну строку, бейдж переносится на следующую, а не режет
            // подпись награды многоточием.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Награда — игровая капсула с монеткой: выделяется на карточке.
                Surface(
                    color = AccentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AccentColor.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        GameIcon(icon = GameIconType.Coin, tint = AccentColor, size = 14.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = reward,
                            color = AccentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                frequencyBadge?.let { badge ->
                    Surface(
                        color = AccentColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, AccentColor),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badge,
                            color = AccentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            if (description.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
            if (!rejectReason.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                // Компактный статус отклонения: мягкий красный бейдж + чип «Почему?».
                // Длинная причина не занимает карточку — она в диалоге.
                var showWhyDialog by remember { mutableStateOf(false) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = PenaltyRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, PenaltyRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.task_rejected_badge),
                            color = PenaltyRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = AccentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AccentColor.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .bounceClick()
                            .clickable { showWhyDialog = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            FixIcon(
                                type = FixIconType.INFO_RULES,
                                size = 14.dp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.task_why_btn),
                                color = AccentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (showWhyDialog) {
                    AppDialog(
                        onDismissRequest = { showWhyDialog = false },
                        containerColor = GlassBackground,
                        title = {
                            Text(
                                text = stringResource(R.string.task_why_title),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = rejectReason.ifBlank { stringResource(R.string.task_why_default) },
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = { showWhyDialog = false },
                                modifier = Modifier
                                    .accentButtonChrome()
                                    .bounceClick(),
                                shape = AccentButtonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = AccentOnColor
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.task_got_it),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                }
            }
            if (status == QuestStatus.READY_TO_CLAIM && !reportText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                var showReportDialog by remember { mutableStateOf(false) }
                Text(
                    text = stringResource(R.string.task_view_report) + " ›",
                    color = AccentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showReportDialog = true }
                )
                if (showReportDialog) {
                    AppDialog(
                        onDismissRequest = { showReportDialog = false },
                        containerColor = GlassBackground,
                        title = {
                            Text(
                                text = stringResource(R.string.task_report_title),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = reportText,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { showReportDialog = false }) {
                                Text(
                                    text = stringResource(R.string.task_report_close),
                                    color = AccentColor
                                )
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    QuestStatus.AVAILABLE -> {
                        Button(
                            onClick = {
                                FeedbackManager.playClick(context, haptic)
                                onExecute()
                            },
                            enabled = actionEnabled,
                            modifier = Modifier
                                .accentButtonChrome()
                                .bounceClick(),
                            shape = AccentButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = AccentOnColor,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = TextSecondary
                            )
                        ) {
                            Text(
                                text = stringResource(
                                    if (rejectReason.isNullOrEmpty()) R.string.task_execute
                                    else R.string.task_fix_resubmit
                                ),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    QuestStatus.PENDING -> {
                        Surface(
                            color = StatusYellow.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, StatusYellow),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.task_pending_review),
                                color = StatusYellow,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    QuestStatus.READY_TO_CLAIM -> {
                        // Позиция кнопки — обычное поле, а не state: коллбэк
                        // вызывается на каждом кадре скролла списка, а координаты
                        // нужны только в момент клика.
                        val buttonOffset = remember { OffsetRef() }
                        Button(
                            onClick = { onClaim(buttonOffset.value) },
                            enabled = actionEnabled,
                            modifier = Modifier
                                .onGloballyPositioned { coordinates ->
                                    val pos = coordinates.positionInRoot()
                                    buttonOffset.value = Offset(
                                        pos.x + coordinates.size.width / 2f,
                                        pos.y + coordinates.size.height / 2f
                                    )
                                }
                                .accentButtonChrome()
                                .bounceClick(),
                            shape = AccentButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = AccentOnColor,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = TextSecondary
                            )
                        ) {
                            Text(text = resolvedClaimText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    QuestStatus.CLAIMED, QuestStatus.APPROVED -> {
                        Surface(
                            color = StatusGreen.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, StatusGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.task_done),
                                color = StatusGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
