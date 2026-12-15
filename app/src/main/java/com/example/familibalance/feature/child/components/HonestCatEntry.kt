package com.example.familibalance.feature.child.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.StatusGreen
import com.example.familibalance.ui.theme.StatusYellow
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.ui.theme.icons.ClayIcon

/** Компактная строка «Честного признания» на главном экране. */
@Composable
fun HonestCatEntry(
    status: QuestStatus,
    cooldownDaysLeft: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    honestyTokens: Int = 0,
    honestyShields: Int = 0
) {
    val canOpen = (status == QuestStatus.AVAILABLE || status == QuestStatus.APPROVED) &&
        cooldownDaysLeft <= 0
    val subtitle = when {
        status == QuestStatus.AVAILABLE && cooldownDaysLeft > 0 ->
            pluralStringResource(
                R.plurals.home_honest_cooldown,
                cooldownDaysLeft,
                cooldownDaysLeft
            )
        status == QuestStatus.PENDING -> stringResource(R.string.child_honest_pending)
        status == QuestStatus.READY_TO_CLAIM -> stringResource(R.string.child_honest_ready)
        status == QuestStatus.CLAIMED -> stringResource(R.string.child_honest_claimed)
        status == QuestStatus.APPROVED -> stringResource(R.string.child_honest_approved_note)
        else -> stringResource(R.string.home_honest_subtitle)
    }
    val subtitleColor = when {
        status == QuestStatus.PENDING -> StatusYellow
        status == QuestStatus.READY_TO_CLAIM ||
            status == QuestStatus.CLAIMED ||
            status == QuestStatus.APPROVED -> StatusGreen
        else -> TextSecondary
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .glassCard()
            .then(if (canOpen) Modifier.clickable(onClick = onOpen) else Modifier),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FixIcon(type = FixIconType.HONEST_CONFESSION, size = 34.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.child_honest_btn),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (honestyTokens > 0 || honestyShields > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (honestyTokens > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClayIcon(
                                type = CloudIconType.COIN,
                                size = 12.dp,
                                baseColor = AccentColor
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = honestyTokens.toString(),
                                color = AccentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (honestyShields > 0) {
                        // «Щит» — защита от штрафа: глиняный замок в жёлтом тоне.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClayIcon(
                                type = CloudIconType.LOCK,
                                size = 12.dp,
                                baseColor = StatusYellow
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = honestyShields.toString(),
                                color = StatusYellow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            if (canOpen) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "›",
                    color = TextMuted,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
