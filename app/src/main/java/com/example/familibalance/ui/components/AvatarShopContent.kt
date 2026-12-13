package com.example.familibalance.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentButtonShape
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.StatusGreen
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.cloudAvatarTypeOf
import com.example.familibalance.ui.theme.isAvatarUnlocked
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.currencyString

/** Вкладка «Аватары»: сетка 4×2 + кнопка «Готово». */
@Composable
internal fun AvatarShopContent(
    currentAvatar: String?,
    currentFrameId: String,
    unlockedAvatars: List<String>,
    claimedAchievementTitles: Set<String>,
    balance: Int,
    onAvatarSelected: (String) -> Unit,
    onPurchaseRequest: (CloudAvatarType) -> Unit,
    onCelebrate: () -> Unit,
    onDone: () -> Unit
) {
    val doneLabel = stringResource(R.string.theme_done)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lockedHint = stringResource(R.string.avatar_locked_hint)

    // Кнопка «Готово» сверху — как во вкладках «Темы» и «Рамки».
    // Внизу она уезжала за край экрана при длинной сетке аватаров.
    Button(
        onClick = onDone,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(),
        colors = ButtonDefaults.buttonColors(
            containerColor = AccentColor,
            contentColor = AccentOnColor
        ),
        shape = AccentButtonShape
    ) {
        Text(doneLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }

    Spacer(modifier = Modifier.height(10.dp))

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(top = 10.dp)
            .heightIn(max = 420.dp)
    ) {
        items(CloudAvatarType.entries, key = { it.name }) { type ->
            val unlocked = type.isAvatarUnlocked(unlockedAvatars, claimedAchievementTitles)
            val isSelected = cloudAvatarTypeOf(currentAvatar) == type
            val achievementHint = (type.unlockRule as? ThemeUnlockRule.Achievement)
                ?.let {
                    stringResource(R.string.avatar_locked_hint_ach, stringResource(it.titleRes))
                }
                ?: lockedHint
            AvatarShopCard(
                type = type,
                frameId = currentFrameId,
                isSelected = isSelected,
                isUnlocked = unlocked,
                canAfford = balance >= ((type.unlockRule as? ThemeUnlockRule.Paid)?.price ?: 0),
                onClick = {
                    when {
                        unlocked -> {
                            FeedbackManager.playLaser(context, haptic)
                            onAvatarSelected(type.name)
                            onCelebrate()
                        }
                        type.unlockRule is ThemeUnlockRule.Paid -> onPurchaseRequest(type)
                        else -> Toast.makeText(context, achievementHint, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

}

@Composable
private fun AvatarShopCard(
    type: CloudAvatarType,
    frameId: String,
    isSelected: Boolean,
    isUnlocked: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val title = stringResource(type.titleRes)
    val rule = type.unlockRule
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassBackground)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) AccentColor else GlassStroke,
                shape = RoundedCornerShape(16.dp)
            )
            .bounceClick()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            CloudAvatar(avatarId = type.name, size = 52.dp, frameId = frameId)
            if (!isUnlocked) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (rule is ThemeUnlockRule.Achievement) "🏆" else "🔒",
                        fontSize = 20.sp
                    )
                }
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(StatusGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = when {
                isUnlocked -> stringResource(R.string.avatar_unlocked_label)
                rule is ThemeUnlockRule.Paid -> currencyString(R.string.theme_price, rule.price)
                rule is ThemeUnlockRule.Achievement ->
                    stringResource(R.string.avatar_ach_short)
                else -> ""
            },
            color = when {
                isUnlocked -> StatusGreen
                rule is ThemeUnlockRule.Paid && !canAfford -> PenaltyRed
                else -> AccentColor
            },
            fontSize = 9.sp,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
