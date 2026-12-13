package com.example.familibalance.feature.child

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.components.EmojiIcon
import com.example.familibalance.ui.components.childDisplayName
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.CloudStyleIcon
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.StatusYellowText
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.GamificationEngine

/**
 * Верхняя панель детского раздела: статус синхронизации, информация,
 * настройки и профиль героя с аватаром, именем, уровнем и XP.
 * На «Главной» профиль скрыт — он уже есть в hero-карточке.
 */
@Composable
internal fun ChildTopBar(
    child: ChildProfileState,
    showProfile: Boolean,
    isSynced: Boolean,
    onInfoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val offlineDesc = stringResource(R.string.a11y_offline_status)
    val infoDesc = stringResource(R.string.a11y_info_button)
    val settingsDesc = stringResource(R.string.a11y_nav_settings)
    val isDark = LocalAppTheme.current.isDark

    val theme = LocalAppTheme.current

    Surface(
        // В светлых темах белая шапка без тени сливалась с таким же фоном —
        // добавляем подъём и разделитель, чтобы бар читался.
        color = if (isDark) Color(0xFF131B33) else theme.cardBackground,
        shadowElevation = if (isDark) 0.dp else 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isSynced) {
                    EmojiIcon(
                        emoji = "📴",
                        size = 16.dp,
                        color = StatusYellowText,
                        contentDescription = offlineDesc
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                IconButton(onClick = onInfoClick) {
                    EmojiIcon(
                        emoji = "❓",
                        size = 18.dp,
                        contentDescription = infoDesc
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    CloudStyleIcon(
                        type = CloudIconType.SETTINGS,
                        size = 26.dp,
                        contentDescription = settingsDesc
                    )
                }
            }

            if (showProfile) {
                ChildTopProfile(
                    child = child,
                    onAvatarClick = {
                        FeedbackManager.playClick(context, haptic)
                        onAvatarClick()
                    }
                )
            }
        }
            // В светлых темах шапку отделяем от контента тонкой линией.
            if (!isDark) {
                HorizontalDivider(color = theme.cardBorder, thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun ChildTopProfile(
    child: ChildProfileState,
    onAvatarClick: () -> Unit
) {
    val headerRank = GamificationEngine.rankForLevel(child.level)
    val headerMult = GamificationEngine.totalMultiplier(child.level, child.streakDays)
    val headerXpForNext = GamificationEngine.xpToNextLevel(child.level)
    val headerXpFraction = if (headerXpForNext > 0) {
        (child.xp.toFloat() / headerXpForNext).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        CloudAvatar(
            avatarId = child.avatar,
            size = 34.dp,
            frameId = child.selectedFrameId,
            modifier = Modifier
                .bounceClick()
                .clickable(onClick = onAvatarClick)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = childDisplayName(child),
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.child_level_badge, child.level) +
                        " • " + stringResource(GamificationEngine.rankTitleRes(headerRank)),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                if (headerMult > 1.0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.child_reward_mult, headerMult),
                        color = StatusYellowText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .width(110.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(TextMuted.copy(alpha = 0.25f))
            ) {
                if (headerXpFraction > 0.001f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(headerXpFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(LocalAppPalette.current.primaryNeon)
                    )
                }
            }
        }
    }
}
