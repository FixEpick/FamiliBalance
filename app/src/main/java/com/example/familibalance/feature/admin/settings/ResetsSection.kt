package com.example.familibalance.feature.admin.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.bounceClick

/** Сворачиваемый блок «Очистка и сбросы»: список пунктов с кнопками «Очистить». */
fun LazyListScope.resetsSection(
    onRequestReset: (kind: ResetKind) -> Unit
) {
    item {
        SettingsAccordionCard(
            title = stringResource(R.string.admin_set_resets_title)
        ) {
            ResetsContent(
                onRequestReset = onRequestReset
            )
        }
    }
}

/**
 * Вертикальный список операций сброса в едином стиле с «Валюта наград»:
 * строка = название пункта + аккуратная кнопка «Очистить».
 * Последняя строка — выделенный красным полный сброс до заводских
 * настроек (PIN-гейт включается в requestReset на стороне экрана).
 */
@Composable
private fun ResetsContent(
    onRequestReset: (kind: ResetKind) -> Unit
) {
    val resetOptions = listOf(
        ResetKind.QUESTS to stringResource(R.string.admin_set_reset_quests_label),
        ResetKind.ACHIEVEMENTS to stringResource(R.string.admin_set_reset_achievements_label),
        ResetKind.HONEST to stringResource(R.string.admin_set_reset_honest_label),
        ResetKind.HISTORY to stringResource(R.string.admin_set_reset_history_label),
        ResetKind.BALANCE to stringResource(R.string.admin_set_reset_balance_label),
        ResetKind.STREAK to stringResource(R.string.admin_set_reset_streak_label),
        ResetKind.SCREEN_TIME to stringResource(R.string.admin_set_reset_screentime_label),
        ResetKind.DREAM to stringResource(R.string.admin_set_reset_dream_label),
        ResetKind.THEME to stringResource(R.string.admin_set_reset_theme_label)
    )

    Column {
        resetOptions.forEachIndexed { index, (kind, label) ->
            ResetRow(
                label = label,
                buttonText = stringResource(R.string.admin_set_reset_clear),
                isDestructive = false,
                onClick = { onRequestReset(kind) }
            )
            if (index < resetOptions.lastIndex) {
                HorizontalDivider(color = GlassStroke.copy(alpha = 0.5f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = GlassStroke.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(10.dp))

        // Полный сброс до заводских настроек — последняя строка списка.
        ResetRow(
            label = stringResource(R.string.admin_set_reset_factory),
            buttonText = stringResource(R.string.admin_set_reset_clear),
            isDestructive = true,
            onClick = { onRequestReset(ResetKind.ALL) }
        )
        Text(
            text = stringResource(R.string.admin_set_reset_all_warning),
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )
    }
}

@Composable
private fun ResetRow(
    label: String,
    buttonText: String,
    isDestructive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isDestructive) PenaltyRed else TextPrimary,
            fontSize = 14.sp,
            fontWeight = if (isDestructive) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (isDestructive) {
            OutlinedButton(
                onClick = onClick,
                border = BorderStroke(1.dp, PenaltyRed.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PenaltyRed),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.bounceClick()
            ) {
                Text(buttonText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            TextButton(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.bounceClick()
            ) {
                Text(
                    text = buttonText,
                    color = PenaltyRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
