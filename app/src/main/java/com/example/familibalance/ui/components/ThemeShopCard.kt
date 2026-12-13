package com.example.familibalance.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.design.GlowTokens
import com.example.familibalance.ui.theme.press3d
import com.example.familibalance.ui.theme.softGlow
import com.example.familibalance.util.currencyString

/**
 * Карточка темы в сетке: компактное превью, рамка с glow
 * и понятная подпись типа/цены/условия.
 */
@Composable
internal fun ThemeShopCard(
    theme: AppThemeConfig,
    isSelected: Boolean,
    isUnlocked: Boolean,
    isPreview: Boolean,
    kindLabel: String,
    lockedLabel: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    // Карточка товара «продавливается» в перспективе — общее поведение
    // всех плиток «Магазина стиля».
    val interaction = remember { MutableInteractionSource() }
    val title = if (theme.titleRes != 0) stringResource(theme.titleRes) else theme.title
    val rule = theme.unlockRule
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> theme.accent
            isPreview -> theme.accent.copy(alpha = 0.7f)
            else -> theme.cardBorder
        },
        animationSpec = tween(260),
        label = "themeCardBorder"
    )
    val bottomLabel: String = when {
        isUnlocked -> kindLabel
        rule is ThemeUnlockRule.Paid -> currencyString(R.string.theme_price, rule.price)
        rule is ThemeUnlockRule.Achievement ->
            stringResource(R.string.theme_ach_prefix, stringResource(rule.titleRes))
        else -> lockedLabel
    }
    val bottomColor = when {
        isUnlocked -> theme.secondaryText
        rule is ThemeUnlockRule.Paid -> theme.accent
        else -> PenaltyRed
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected || isPreview) {
                    Modifier.softGlow(
                        color = theme.accent,
                        shape = shape,
                        radius = 12.dp,
                        alpha = if (isSelected) 0.42f else 0.28f
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(theme.cardBackground)
            .border(
                width = if (isSelected || isPreview) 2.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .press3d(interactionSource = interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ThemeMiniPreview(theme = theme, isUnlocked = isUnlocked)
            if (isPreview) {
                // Мягкая плашка вместо сплошной заливки: на светлых темах
                // плотный чип перекрывал мини-превью.
                Text(
                    text = stringResource(R.string.theme_preview_badge),
                    color = theme.accent,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(GlowTokens.BADGE_RADIUS))
                        .background(theme.accent.copy(alpha = GlowTokens.CHIP_FILL_ALPHA))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(theme.accent),
                    contentAlignment = Alignment.Center
                ) {
                    ClayCheckIcon(size = 11.dp, tint = theme.onAccentText)
                }
            }
            if (!isUnlocked) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.background.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    // Векторные иконки вместо эмодзи: одинаковый размер
                    // и толщина штриха на любом устройстве.
                    if (rule is ThemeUnlockRule.Achievement) {
                        ClayTrophyIcon(size = 16.dp)
                    } else {
                        ClayLockIcon(size = 16.dp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            color = theme.primaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = bottomLabel,
            color = bottomColor,
            fontSize = 9.sp,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
