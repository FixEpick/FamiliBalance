package com.example.familibalance.feature.admin

import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.model.*
import com.example.familibalance.util.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.components.AppOutlinedField
import com.example.familibalance.ui.components.FormSubmitButton
import com.example.familibalance.ui.theme.*
import com.example.familibalance.viewmodel.actions.*

private data class QuestOption(
    val key: String,
    val branch: AchievementBranch,
    val displayName: String,
    val questId: String? = null
)

@Composable
fun AchievementsEditorSubScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val child = familyState.children[familyState.selectedChildId]
        ?: familyState.children.values.firstOrNull()
    if (child == null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.admin_no_data),
                color = TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }

    val activeQuests = remember(child) {
        buildList {
            if (!child.isWardrobeDeleted) add(QuestOption("WARDROBE", AchievementBranch.WARDROBE, child.wardrobeTitle))
            if (!child.isRoomDeleted) add(QuestOption("ROOM", AchievementBranch.ROOM, child.roomTitle))
            if (!child.isDiaryDeleted) add(QuestOption("DIARY", AchievementBranch.DIARY, child.diaryTitle))
            child.customQuests.filter { it.frequency != QuestFrequency.ONCE && it.isVisible }.forEach { q ->
                add(QuestOption("custom:${q.id}", AchievementBranch.WARDROBE, q.title, q.id))
            }
        }
    }

    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newDesc by rememberSaveable { mutableStateOf("") }
    var newTarget by rememberSaveable { mutableStateOf("5") }
    var newReward by rememberSaveable { mutableStateOf("50") }
    var newQuestKey by rememberSaveable { mutableStateOf("DIARY") }
    var newTitleTouched by rememberSaveable { mutableStateOf(false) }
    var newTargetTouched by rememberSaveable { mutableStateOf(false) }
    var newRewardTouched by rememberSaveable { mutableStateOf(false) }

    var editingAch by remember { mutableStateOf<AchievementConfig?>(null) }
    var editTitle by rememberSaveable { mutableStateOf("") }
    var editDesc by rememberSaveable { mutableStateOf("") }
    var editTarget by rememberSaveable { mutableStateOf("") }
    var editReward by rememberSaveable { mutableStateOf("") }
    var editQuestKey by rememberSaveable { mutableStateOf("DIARY") }
    var editTitleTouched by rememberSaveable { mutableStateOf(false) }
    var editTargetTouched by rememberSaveable { mutableStateOf(false) }
    var editRewardTouched by rememberSaveable { mutableStateOf(false) }

    var deletingAch by remember { mutableStateOf<AchievementConfig?>(null) }
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = AccentColor,
        checkedTrackColor = AccentColor.copy(alpha = 0.35f),
        checkedBorderColor = AccentColor,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = GlassBackground.copy(alpha = 0.5f),
        uncheckedBorderColor = GlassStroke
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, GlassStroke)) { Text(stringResource(R.string.common_back), color = Color.White) }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.admin_set_achievements_editor), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            OutlinedButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp).bounceClick(),
                shape = AccentButtonShape,
                border = BorderStroke(1.dp, AccentColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentColor)
            ) { Text(stringResource(R.string.achadm_create_btn), fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        }
        items(child.achievements, key = { it.id }, contentType = { "achievement" }) { ach ->
            val branchLabel = if (ach.questId != null) {
                child.customQuests.firstOrNull { it.id == ach.questId }?.title ?: ach.title
            } else when (ach.branch) {
                AchievementBranch.DIARY -> stringResource(R.string.achadm_branch_diary)
                AchievementBranch.WARDROBE -> stringResource(R.string.achadm_branch_wardrobe)
                AchievementBranch.ROOM -> stringResource(R.string.achadm_branch_room)
            }
            EditorItemRow(
                title = systemTitle(ach.title), subtitle = currencyString(R.string.achadm_meta, systemTitle(branchLabel), ach.targetCount, ach.reward),
                checked = ach.isVisible, switchColors = switchColors,
                onCheckedChange = { viewModel.toggleAchievementVisibility(child.id, ach.id, it) },
                onEdit = {
                    editingAch = ach
                    editTitle = ach.title
                    editDesc = ach.description
                    editTarget = ach.targetCount.toString()
                    editReward = ach.reward.toString()
                    editQuestKey = ach.questId?.let { "custom:$it" } ?: ach.branch.name
                },
                onDelete = { deletingAch = ach }
            )
        }
    }

    if (showCreateDialog) {
        val newTargetValue = newTarget.toIntOrNull()
        val newRewardValue = newReward.toIntOrNull()
        val newFormValid = newTitle.isNotBlank() &&
            newTargetValue != null && newTargetValue > 0 &&
            newRewardValue != null && newRewardValue > 0
        AppDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(R.string.achadm_new_title), color = AccentColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppOutlinedField(
                        value = newTitle,
                        onValueChange = { newTitle = it; newTitleTouched = true },
                        label = { Text(stringResource(R.string.achadm_field_name), color = TextPrimary) },
                        singleLine = true,
                        errorText = if (newTitleTouched && newTitle.isBlank()) stringResource(R.string.form_err_required) else null
                    )
                    AppOutlinedField(value = newDesc, onValueChange = { newDesc = it }, label = { Text(stringResource(R.string.achadm_field_desc), color = TextPrimary) })
                    AppOutlinedField(
                        value = newTarget,
                        onValueChange = { newTarget = it.filter(Char::isDigit).take(6); newTargetTouched = true },
                        label = { Text(stringResource(R.string.achadm_field_target_short), color = TextPrimary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        errorText = if (newTargetTouched && (newTargetValue == null || newTargetValue <= 0)) stringResource(R.string.admin_err_target_positive) else null
                    )
                    AppOutlinedField(
                        value = newReward,
                        onValueChange = { newReward = it.filter(Char::isDigit).take(6); newRewardTouched = true },
                        label = { Text(currencyString(R.string.achadm_field_reward), color = TextPrimary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        errorText = if (newRewardTouched && (newRewardValue == null || newRewardValue <= 0)) stringResource(R.string.admin_err_reward_positive) else null
                    )
                    QuestDropdownSelector(activeQuests = activeQuests, selectedKey = newQuestKey, onSelectOption = { newQuestKey = it.key })
                }
            },
            confirmButton = {
                FormSubmitButton(
                    text = stringResource(R.string.admin_set_create),
                    enabled = newFormValid,
                    onClick = {
                        val target = newTarget.toIntOrNull()
                        val reward = newReward.toIntOrNull()
                        if (newTitle.isNotBlank() && target != null && target > 0 && reward != null && reward > 0) {
                            val opt = activeQuests.firstOrNull { it.key == newQuestKey }
                            viewModel.addAchievement(
                                child.id,
                                newTitle.trim(),
                                newDesc.trim(),
                                target,
                                reward,
                                opt?.branch ?: AchievementBranch.DIARY,
                                opt?.questId
                            )
                            newTitle = ""; newDesc = ""; newTarget = "5"; newReward = "50"; showCreateDialog = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.action_cancel), color = TextSecondary) } }
        )
    }
    editingAch?.let { ach ->
        val editTargetValue = editTarget.toIntOrNull()
        val editRewardValue = editReward.toIntOrNull()
        val editFormValid = editTitle.isNotBlank() &&
            editTargetValue != null && editTargetValue > 0 &&
            editRewardValue != null && editRewardValue > 0
        AppDialog(
            onDismissRequest = { editingAch = null },
            title = { Text(stringResource(R.string.achadm_edit_dialog_title), color = AccentColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppOutlinedField(
                        value = systemTitle(editTitle),
                        onValueChange = { editTitle = it; editTitleTouched = true },
                        label = { Text(stringResource(R.string.achadm_field_name), color = TextPrimary) },
                        singleLine = true,
                        errorText = if (editTitleTouched && editTitle.isBlank()) stringResource(R.string.form_err_required) else null
                    )
                    AppOutlinedField(value = systemDesc(editDesc), onValueChange = { editDesc = it }, label = { Text(stringResource(R.string.achadm_field_desc), color = TextPrimary) })
                    AppOutlinedField(
                        value = editTarget,
                        onValueChange = { editTarget = it.filter(Char::isDigit).take(6); editTargetTouched = true },
                        label = { Text(stringResource(R.string.achadm_field_target_short), color = TextPrimary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        errorText = if (editTargetTouched && (editTargetValue == null || editTargetValue <= 0)) stringResource(R.string.admin_err_target_positive) else null
                    )
                    AppOutlinedField(
                        value = editReward,
                        onValueChange = { editReward = it.filter(Char::isDigit).take(6); editRewardTouched = true },
                        label = { Text(currencyString(R.string.achadm_field_reward), color = TextPrimary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        errorText = if (editRewardTouched && (editRewardValue == null || editRewardValue <= 0)) stringResource(R.string.admin_err_reward_positive) else null
                    )
                    QuestDropdownSelector(activeQuests = activeQuests, selectedKey = editQuestKey, onSelectOption = { editQuestKey = it.key })
                }
            },
            confirmButton = {
                FormSubmitButton(
                    text = stringResource(R.string.action_save),
                    enabled = editFormValid,
                    onClick = {
                        val target = editTarget.toIntOrNull()
                        val reward = editReward.toIntOrNull()
                        if (target != null && reward != null && editFormValid) {
                            val opt = activeQuests.firstOrNull { it.key == editQuestKey }
                            val targetBranch = if (opt != null) opt.branch else ach.branch
                            val targetQuestId = if (opt != null) opt.questId else ach.questId
                            viewModel.updateAchievement(
                                child.id,
                                ach.id,
                                editTitle.trim(),
                                editDesc.trim(),
                                target,
                                reward,
                                targetBranch,
                                targetQuestId
                            )
                            editingAch = null
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { editingAch = null }) { Text(stringResource(R.string.action_cancel), color = TextSecondary) } }
        )
    }
    deletingAch?.let { ach ->
        AppDialog(
            onDismissRequest = { deletingAch = null },
            title = { Text(stringResource(R.string.achadm_delete_confirm, systemTitle(ach.title)), color = PenaltyRed, fontWeight = FontWeight.Bold) },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = PenaltyRed), onClick = { viewModel.deleteAchievement(child.id, ach.id); deletingAch = null }) {
                    Text(stringResource(R.string.admin_set_delete), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { deletingAch = null }) { Text(stringResource(R.string.action_cancel), color = TextSecondary) } }
        )
    }
}

@Composable
private fun QuestDropdownSelector(
    activeQuests: List<QuestOption>,
    selectedKey: String,
    onSelectOption: (QuestOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val currentOpt = activeQuests.firstOrNull { it.key == selectedKey }
    val currentLabel = if (currentOpt != null) systemTitle(currentOpt.displayName) else when (selectedKey) {
        "DIARY" -> stringResource(R.string.achadm_b_diary)
        "WARDROBE" -> stringResource(R.string.achadm_b_wardrobe)
        "ROOM" -> stringResource(R.string.achadm_b_room)
        else -> stringResource(R.string.deleted_quest_label)
    }

    Column {
        OutlinedButton(
            onClick = { expanded = !expanded },
            border = BorderStroke(1.dp, AccentColor),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentColor),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().bounceClick()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Задание: $currentLabel",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(text = if (expanded) "▲" else "▼", fontSize = 12.sp)
            }
        }
        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .background(GlassBackground, RoundedCornerShape(12.dp))
                    .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                activeQuests.forEach { opt ->
                    val isSelected = selectedKey == opt.key
                    val displayName = systemTitle(opt.displayName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectOption(opt)
                                expanded = false
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(displayName, color = if (isSelected) AccentColor else Color.White, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                        if (isSelected) Text("✓", color = AccentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}