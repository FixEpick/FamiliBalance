package com.example.familibalance.feature.admin.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.components.AppOutlinedField
import com.example.familibalance.ui.components.FormSubmitButton
import com.example.familibalance.ui.components.childDisplayName
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.IconBadge
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.util.currencyString

/**
 * Диалог создания бонус-квеста для выбранного ребёнка.
 * Название и награда обязательны: награда вводится только цифрами.
 */
@Composable
fun AddBonusQuestDialog(
    child: ChildProfileState,
    onConfirm: (title: String, description: String, reward: Int, requiresPhoto: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var bonusTitle by rememberSaveable { mutableStateOf("") }
    var bonusDesc by rememberSaveable { mutableStateOf("") }
    var bonusReward by rememberSaveable { mutableStateOf("50") }
    var bonusRequiresPhoto by rememberSaveable { mutableStateOf(true) }
    var titleTouched by rememberSaveable { mutableStateOf(false) }
    var rewardTouched by rememberSaveable { mutableStateOf(false) }

    val rewardInt = bonusReward.toIntOrNull()
    val titleError = if (titleTouched && bonusTitle.isBlank()) {
        stringResource(R.string.form_err_required)
    } else {
        null
    }
    val rewardError = if (rewardTouched && (rewardInt == null || rewardInt <= 0)) {
        stringResource(R.string.admin_err_reward_positive)
    } else {
        null
    }
    val canCreate = bonusTitle.isNotBlank() && rewardInt != null && rewardInt > 0

    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(emoji = "🎁", size = 32.dp, emojiSize = 16.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.admin_set_bonus_title, childDisplayName(child)),
                    color = AccentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppOutlinedField(
                    value = bonusTitle,
                    onValueChange = {
                        bonusTitle = it
                        titleTouched = true
                    },
                    label = { Text(stringResource(R.string.admin_set_bonus_name), color = TextPrimary) },
                    modifier = Modifier.fillMaxWidth(),
                    errorText = titleError
                )
                AppOutlinedField(
                    value = bonusDesc,
                    onValueChange = { bonusDesc = it },
                    label = { Text(stringResource(R.string.admin_set_bonus_desc), color = TextPrimary) },
                    modifier = Modifier.fillMaxWidth()
                )
                AppOutlinedField(
                    value = bonusReward,
                    onValueChange = {
                        bonusReward = it.filter(Char::isDigit).take(6)
                        rewardTouched = true
                    },
                    label = { Text(currencyString(R.string.admin_set_bonus_reward), color = TextPrimary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    errorText = rewardError
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = bonusRequiresPhoto,
                        onCheckedChange = { bonusRequiresPhoto = it },
                        colors = CheckboxDefaults.colors(checkedColor = AccentColor)
                    )
                    Text(
                        text = stringResource(R.string.admin_set_bonus_photo),
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                }
            }
        },
        confirmButton = {
            FormSubmitButton(
                text = stringResource(R.string.admin_set_create),
                enabled = canCreate,
                onClick = {
                    val reward = bonusReward.toIntOrNull()
                    if (canCreate && reward != null) {
                        onConfirm(bonusTitle.trim(), bonusDesc.trim(), reward, bonusRequiresPhoto)
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}
