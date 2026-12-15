package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.SelectionCheckBadge
import com.example.familibalance.ui.theme.StatusGreen
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.accentButtonChrome
import com.example.familibalance.ui.theme.avatar.unlockHint
import com.example.familibalance.ui.theme.avatarFrameTypeOf
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.isFrameUnlocked
import com.example.familibalance.ui.theme.press3d
import com.example.familibalance.ui.theme.selectionScale
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.currencyString

/**
 * Вкладка «Рамки»: крупное превью карточки баланса в выбранной рамке
 * и сетка 3×3 (NONE + 8 новых рамок).
 *
 * Рамка обводит карточку баланса, поэтому и превью, и плитки сетки
 * показывают мини-карточку баланса в рамке, а не аватар.
 *
 * Закрытая рамка, как и закрытая тема, запускает **живой предпросмотр**:
 * карточка баланса на главной сразу рисуется в примеряемой рамке,
 * а над нижней навигацией появляется плашка с кнопкой покупки и ✕.
 */
@Composable
internal fun FrameShopContent(
    selectedFrameId: String,
    unlockedFrames: List<String>,
    claimedAchievementTitles: Set<String>,
    childLevel: Int,
    balance: Int,
    previewFrameId: String?,
    onFramePreview: (String?) -> Unit,
    onFrameSelected: (String) -> Unit,
    onPurchaseRequest: (AvatarFrameType) -> Unit,
    onCelebrate: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // Локальный выбор в сетке (какую рамку показать в превью сверху).
    var localPreviewId by rememberSaveable { mutableStateOf(selectedFrameId) }

    // Живая примерка важнее локального выбора: пока она идёт, показываем её.
    val previewType = avatarFrameTypeOf(previewFrameId ?: localPreviewId)
    val previewUnlocked = previewType.isFrameUnlocked(
        unlockedFrames,
        childLevel,
        claimedAchievementTitles
    )
    val previewSelected = !previewType.name.equals(AvatarFrameType.NONE.name) &&
        previewType.name.equals(selectedFrameId, ignoreCase = true)
    val previewPaid = previewType.unlockRule as? ThemeUnlockRule.Paid
    val previewLevel = (previewType.unlockRule as? ThemeUnlockRule.Level)?.minLevel
    val previewCanAfford = balance >= (previewPaid?.price ?: 0)

    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Крупное превью: мини-карточка баланса в примеряемой рамке.
            MiniBalanceCard(
                type = previewType,
                modifier = Modifier.fillMaxWidth(0.5f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(previewType.titleRes),
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            when {
                previewSelected -> FrameStatusBadge(
                    text = stringResource(R.string.frame_selected),
                    color = StatusGreen
                )
                previewUnlocked -> Button(
                    onClick = {
                        FeedbackManager.playLaser(context, haptic)
                        localPreviewId = previewType.name
                        onFramePreview(null)
                        onFrameSelected(previewType.name)
                        onCelebrate()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .accentButtonChrome()
                        .bounceClick(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = AccentOnColor
                    ),
                    shape = AccentButtonShape
                ) {
                    Text(
                        text = stringResource(R.string.frame_apply),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                previewPaid != null -> Button(
                    onClick = { onPurchaseRequest(previewType) },
                    enabled = previewCanAfford,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .alpha(if (previewCanAfford) 1f else 0.38f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentColor,
                        contentColor = AccentOnColor,
                        disabledContainerColor = AccentColor.copy(alpha = 0.3f),
                        disabledContentColor = AccentOnColor.copy(alpha = 0.6f)
                    ),
                    shape = AccentButtonShape
                ) {
                    Text(
                        text = stringResource(
                            R.string.theme_buy_for,
                            currencyString(R.string.theme_price, previewPaid.price)
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                previewLevel != null -> FrameStatusBadge(
                    text = stringResource(R.string.frame_unlocks_at, previewLevel),
                    color = AccentColor
                )
                previewType.unlockRule is ThemeUnlockRule.Achievement -> {
                    val rule = previewType.unlockRule as ThemeUnlockRule.Achievement
                    FrameStatusBadge(
                        text = stringResource(
                            R.string.avatar_locked_hint_ach,
                            stringResource(rule.titleRes)
                        ),
                        color = AccentColor
                    )
                }
            }
            // Живая примерка идёт — можно вернуться к своей рамке.
            if (previewFrameId != null) {
                TextButton(onClick = { onFramePreview(null) }) {
                    Text(
                        text = stringResource(R.string.frame_return_mine),
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier
                .padding(top = 10.dp)
                .heightIn(max = 380.dp)
        ) {
            items(AvatarFrameType.entries, key = { it.name }) { type ->
                val unlocked = type.isFrameUnlocked(
                    unlockedFrames,
                    childLevel,
                    claimedAchievementTitles
                )
                val isSelected = selectedFrameId.equals(type.name, ignoreCase = true) &&
                    previewFrameId == null
                val isPreviewed = previewType == type
                FrameShopCard(
                    type = type,
                    isSelected = isSelected,
                    isPreviewed = isPreviewed,
                    isUnlocked = unlocked,
                    canAfford = balance >= ((type.unlockRule as? ThemeUnlockRule.Paid)?.price ?: 0),
                    onClick = {
                        localPreviewId = type.name
                        if (unlocked) {
                            FeedbackManager.playLaser(context, haptic)
                            onFramePreview(null)
                            onFrameSelected(type.name)
                            onCelebrate()
                        } else {
                            // Живой предпросмотр, как у тем: рамка сразу
                            // примеряется к карточке баланса.
                            onFramePreview(type.name)
                            val paid = type.unlockRule as? ThemeUnlockRule.Paid
                            if (paid != null && balance >= paid.price) {
                                // Хватает монет — сразу диалог покупки.
                                onPurchaseRequest(type)
                            } else {
                                showUnlockHint(
                                    context = context,
                                    hint = unlockHint(type.unlockRule, balance),
                                    onCanBuy = { onPurchaseRequest(type) }
                                )
                            }
                        }
                    }
                )
            }
        }

        // «Готово» рисует сама шторка внизу (закреплённая кнопка).
    }
}

@Composable
private fun FrameStatusBadge(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    )
}

@Composable
private fun FrameShopCard(
    type: AvatarFrameType,
    isSelected: Boolean,
    isPreviewed: Boolean,
    isUnlocked: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val title = stringResource(type.titleRes)
    val rule = type.unlockRule
    // Плитка «продавливается» в перспективе, как и остальные товары.
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Выбранная карточка мягко «подпрыгивает» и остаётся крупнее.
            .selectionScale(isSelected)
            .clip(RoundedCornerShape(16.dp))
            .background(GlassBackground)
            .border(
                width = if (isSelected || isPreviewed) 2.dp else 1.dp,
                color = when {
                    isSelected -> AccentColor
                    isPreviewed -> AccentColor.copy(alpha = 0.6f)
                    else -> GlassStroke
                },
                shape = RoundedCornerShape(16.dp)
            )
            .press3d(interactionSource = interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.padding(horizontal = 6.dp)) {
            // Превью рамки на мини-карточке баланса (уменьшенная картинка).
            MiniBalanceCard(type = type)
            if (!isUnlocked) {
                // Мягкий вигнет вместо плоской плашки — рамка остаётся видна.
                AvatarLockScrim(
                    icon = if (rule is ThemeUnlockRule.Level) LockIconKind.STAR else LockIconKind.LOCK,
                    modifier = Modifier.matchParentSize()
                )
            }
            SelectionCheckBadge(
                isSelected = isSelected,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            )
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
                isSelected -> stringResource(R.string.frame_selected)
                isUnlocked -> stringResource(R.string.frame_unlocked)
                rule is ThemeUnlockRule.Paid -> currencyString(R.string.theme_price, rule.price)
                rule is ThemeUnlockRule.Level ->
                    stringResource(R.string.frame_level_req, rule.minLevel)
                rule is ThemeUnlockRule.Achievement -> stringResource(R.string.avatar_ach_short)
                else -> ""
            },
            color = when {
                isSelected || isUnlocked -> StatusGreen
                rule is ThemeUnlockRule.Paid && !canAfford -> PenaltyRed
                else -> AccentColor
            },
            fontSize = 9.sp,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
