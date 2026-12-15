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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.SelectionCheckBadge
import com.example.familibalance.ui.theme.StatusGreen
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.avatarFrameTypeOf
import com.example.familibalance.ui.theme.isFrameUnlocked
import com.example.familibalance.ui.theme.press3d
import com.example.familibalance.ui.theme.selectionScale
import com.example.familibalance.util.currencyString

/**
 * Вкладка «Рамки»: крупное превью ВЫБРАННОЙ рамки и сетка 3×3.
 *
 * Тап по карточке — только выбор (подсветка). Применение и покупка —
 * на нижней панели шторки, а 30-секундная примерка — только по
 * кнопке-глазку (она закрывает шторку и запускает примерку).
 */
@Composable
internal fun FrameShopContent(
    /** Какая рамка сейчас выбрана в шторке (может быть не куплена). */
    selectedFrameId: String,
    unlockedFrames: List<String>,
    claimedAchievementTitles: Set<String>,
    childLevel: Int,
    balance: Int,
    onSelectFrame: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Превью сверху показывает ВЫБРАННУЮ рамку, но примерку не запускает.
    val previewType = avatarFrameTypeOf(selectedFrameId)
    val previewUnlocked = previewType.isFrameUnlocked(
        unlockedFrames,
        childLevel,
        claimedAchievementTitles
    )
    val previewPaid = previewType.unlockRule as? ThemeUnlockRule.Paid
    val previewLevel = (previewType.unlockRule as? ThemeUnlockRule.Level)?.minLevel

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Крупное превью: мини-карточка баланса в выбранной рамке.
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
                previewUnlocked -> FrameStatusBadge(
                    text = stringResource(R.string.frame_unlocked),
                    color = StatusGreen
                )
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
                previewPaid != null -> FrameStatusBadge(
                    text = currencyString(R.string.theme_price, previewPaid.price),
                    color = AccentColor
                )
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
            items(
                AvatarFrameType.entries,
                key = { it.name },
                contentType = { "frame" }
            ) { type ->
                val unlocked = type.isFrameUnlocked(
                    unlockedFrames,
                    childLevel,
                    claimedAchievementTitles
                )
                FrameShopCard(
                    type = type,
                    isSelected = type.name.equals(selectedFrameId, ignoreCase = true),
                    isUnlocked = unlocked,
                    canAfford = balance >= ((type.unlockRule as? ThemeUnlockRule.Paid)?.price ?: 0),
                    onClick = { onSelectFrame(type.name) }
                )
            }
        }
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
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) AccentColor else GlassStroke,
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
                isUnlocked -> stringResource(R.string.frame_unlocked)
                rule is ThemeUnlockRule.Paid -> currencyString(R.string.theme_price, rule.price)
                rule is ThemeUnlockRule.Level ->
                    stringResource(R.string.frame_level_req, rule.minLevel)
                rule is ThemeUnlockRule.Achievement -> stringResource(R.string.avatar_ach_short)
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
