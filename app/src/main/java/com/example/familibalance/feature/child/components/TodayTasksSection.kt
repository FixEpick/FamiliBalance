package com.example.familibalance.feature.child.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.feature.child.countTodayTasksDone
import com.example.familibalance.feature.child.selectTodayTasksPreview
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.components.fixIconFor
import com.example.familibalance.util.stripLeadingEmoji
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.CloudGlyph
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.DangerText
import com.example.familibalance.ui.theme.StatusGreenText
import com.example.familibalance.ui.theme.StatusYellowText
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.ui.theme.icons.ClayIcon

/** Одна задача для компактного блока «Задания на сегодня». */
data class TodayTaskItem(
    val key: String,
    val title: String,
    val reward: String,
    /** Иллюстративная иконка задания; если не задана — рисуется нейтральный «список». */
    val icon: CloudIconType? = null,
    val status: QuestStatus,
    val frequencyBadge: String? = null,
    /** true — квест вернулся с причиной отклонения. */
    val isRejected: Boolean = false,
    /** Комментарий родителя, почему задание отклонено. */
    val rejectReason: String? = null,
    /** Расшифровка «сколько за что» (дневник): открывается по глазку. */
    val reportText: String? = null
)

/**
 * Блок «Задания на сегодня» на главной: прогресс дня, до трёх самых
 * приоритетных задач и переход ко всем заданиям.
 */
@Composable
fun TodayTasksSection(
    tasks: List<TodayTaskItem>,
    onTaskClick: (TodayTaskItem) -> Unit,
    onClaim: (TodayTaskItem) -> Unit,
    onAllTasksClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = selectTodayTasksPreview(tasks)
    val total = tasks.size
    val done = countTodayTasksDone(tasks)
    val progress = if (total > 0) done.toFloat() / total.toFloat() else 0f
    // Отклонённое задание: сначала показываем причину от родителя,
    // а пересъёмка — только по кнопке «Переснять». Раньше тап сразу
    // открывал отправку, и было непонятно, что именно не так.
    var rejectedTask by remember { mutableStateOf<TodayTaskItem?>(null) }

    rejectedTask?.let { rejected ->
        AppDialog(
            onDismissRequest = { rejectedTask = null },
            title = {
                Text(
                    text = stringResource(R.string.home_task_rejected_title),
                    color = DangerText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = rejected.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = rejected.rejectReason?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.home_task_rejected_no_reason),
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        rejectedTask = null
                        onTaskClick(rejected)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentColor,
                        contentColor = AccentOnColor
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_task_resubmit),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectedTask = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeSectionHeader(
            title = stringResource(R.string.home_tasks_title),
            actionText = stringResource(R.string.home_tasks_all),
            onActionClick = onAllTasksClick
        )

        if (total == 0) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard()
                    .clickable(onClick = onAllTasksClick),
                shape = GlassCardShape,
                colors = CardDefaults.cardColors(containerColor = GlassBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FixIcon(type = FixIconType.TAB_TASKS, size = 20.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.home_no_tasks),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text("›", color = TextMuted, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_tasks_progress, done, total),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = AccentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = AccentColor,
                trackColor = TextMuted.copy(alpha = 0.2f)
            )
            if (preview.isEmpty()) {
                // Все актуальные задачи закрыты — список не разворачиваем,
                // чтобы на главной не висели выполненные задания.
                AllTasksDoneRow(onClick = onAllTasksClick)
            } else {
                preview.forEach { task ->
                    TodayTaskRow(
                        task = task,
                        onClick = { onTaskClick(task) },
                        onClaim = { onClaim(task) },
                        onRejectInfo = { rejectedTask = task }
                    )
                }
                // Нижнюю широкую кнопку «Все задания» убрали: она дублировала
                // текстовую ссылку справа от заголовка блока.
            }
        }
    }
}

@Composable
private fun TodayTaskRow(
    task: TodayTaskItem,
    onClick: () -> Unit,
    onClaim: () -> Unit,
    /** Отклонённое задание: сначала показываем причину, потом пересъёмку. */
    onRejectInfo: () -> Unit = onClick
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard()
            .clickable(onClick = onClick),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AccentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                // Иконка задания из набора fix_all_icons_complete;
                // для типов, которых в наборе нет, — глиняный глиф.
                val taskIcon = fixIconFor(task.icon ?: CloudIconType.TASKS)
                if (taskIcon != null) {
                    FixIcon(type = taskIcon, size = 38.dp)
                } else {
                    CloudGlyph(type = task.icon ?: CloudIconType.TASKS, size = 38.dp)
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // Эмодзи уже показан отдельной плашкой слева — из названия убираем.
                    text = task.title.stripLeadingEmoji(),
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = task.reward,
                        color = AccentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    task.frequencyBadge?.let { badge ->
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• $badge",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            // Глазок «посмотреть отчёт» перед кнопкой «Забрать» (дневник).
            if (task.status == QuestStatus.READY_TO_CLAIM && !task.reportText.isNullOrBlank()) {
                var showReport by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { showReport = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    ClayIcon(
                        type = CloudIconType.EYE,
                        size = 20.dp,
                        contentDescription = stringResource(R.string.task_view_report)
                    )
                }
                if (showReport) {
                    AppDialog(
                        onDismissRequest = { showReport = false },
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
                                text = task.reportText.orEmpty(),
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { showReport = false }) {
                                Text(
                                    text = stringResource(R.string.task_report_close),
                                    color = AccentColor
                                )
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            when (task.status) {
                QuestStatus.READY_TO_CLAIM -> Button(
                    onClick = onClaim,
                    modifier = Modifier.height(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 12.dp,
                        vertical = 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentColor,
                        contentColor = AccentOnColor
                    )
                ) {
                    Text(
                        text = stringResource(R.string.home_task_claim),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                QuestStatus.PENDING -> StatusChip(
                    text = stringResource(R.string.home_task_pending),
                    color = StatusYellowText
                )

                QuestStatus.CLAIMED, QuestStatus.APPROVED -> StatusChip(
                    text = stringResource(R.string.home_task_done),
                    color = StatusGreenText
                )

                // «Выполнить» — полноценная кнопка: тап открывает именно это
                // задание (экран отправки), а не просто вкладку «Задания».
                QuestStatus.AVAILABLE -> Button(
                    onClick = { if (task.isRejected) onRejectInfo() else onClick() },
                    modifier = Modifier.height(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 12.dp,
                        vertical = 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (task.isRejected) DangerText else AccentColor,
                        contentColor = AccentOnColor
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (task.isRejected) R.string.home_task_rejected else R.string.home_task_do
                        ),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Компактная плашка «всё выполнено»: заменяет список задач, когда
 * забирать и делать на сегодня больше нечего.
 */
@Composable
private fun AllTasksDoneRow(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard()
            .clickable(onClick = onClick),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FixIcon(type = FixIconType.RATE_PERFECT_DAY, size = 20.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.home_tasks_all_done),
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text("›", color = TextMuted, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatusChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}
