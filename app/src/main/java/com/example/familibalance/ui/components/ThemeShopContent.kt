package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentButtonShape
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.DEFAULT_THEME_ID
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.getThemeById
import com.example.familibalance.ui.theme.isDefaultTheme
import com.example.familibalance.ui.theme.isThemeUnlocked
import com.example.familibalance.ui.theme.softGlow
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.currencyString

/**
 * Вкладка «Темы»: живое превью выбранной/предпросматриваемой темы,
 * быстрый сброс к стандартной теме, сетка тёмных и светлых тем
 * и панель покупки закрытой темы.
 */
@Composable
internal fun ThemeShopContent(
    currentThemeId: String,
    unlockedThemes: List<String>,
    claimedAchievementTitles: Set<String>,
    balance: Int,
    previewThemeId: String?,
    onPreviewTheme: (String?) -> Unit,
    onThemeSelected: (String) -> Unit,
    onPurchaseTheme: (String) -> Boolean,
    onCelebrate: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val darkThemes = AllAppThemes.filter { it.isDark }
    val lightThemes = AllAppThemes.filter { !it.isDark }
    val previewTheme = AllAppThemes.firstOrNull { it.id == previewThemeId }
    val displayedTheme = previewTheme ?: getThemeById(currentThemeId)
    val darkLabel = stringResource(R.string.theme_kind_dark)
    val lightLabel = stringResource(R.string.theme_kind_light)
    val lockedLabel = stringResource(R.string.theme_locked)

    Column(modifier = modifier.fillMaxWidth()) {
        // Закреплённая область живого превью над прокручиваемой сеткой тем
        ThemeLivePreview(
            theme = displayedTheme,
            isPreview = previewTheme != null
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.theme_shop_subtitle),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (previewTheme != null) {
                    ThemeActionChip(text = stringResource(R.string.theme_my_theme)) {
                        FeedbackManager.playClick(context, haptic)
                        onPreviewTheme(null)
                    }
                }
                if (!(isDefaultTheme(currentThemeId) && previewTheme == null)) {
                    ThemeActionChip(text = stringResource(R.string.theme_default)) {
                        FeedbackManager.playLaser(context, haptic)
                        onPreviewTheme(null)
                        onThemeSelected(DEFAULT_THEME_ID)
                        onCelebrate()
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                ThemeSectionHeader(stringResource(R.string.theme_section_dark))
            }
        items(darkThemes, key = { it.id }) { theme ->
            val unlocked = theme.isThemeUnlocked(unlockedThemes, claimedAchievementTitles)
            ThemeShopCard(
                theme = theme,
                isSelected = theme.id == currentThemeId,
                isUnlocked = unlocked,
                isPreview = theme.id == previewThemeId,
                kindLabel = darkLabel,
                lockedLabel = lockedLabel,
                onClick = {
                    if (unlocked) {
                        FeedbackManager.playLaser(context, haptic)
                        onPreviewTheme(null)
                        if (theme.id != currentThemeId) {
                            onThemeSelected(theme.id)
                            onCelebrate()
                        }
                    } else {
                        FeedbackManager.playLaser(context, haptic)
                        onPreviewTheme(theme.id)
                        onCelebrate()
                    }
                }
            )
        }

        item(span = { GridItemSpan(2) }) {
            ThemeSectionHeader(stringResource(R.string.theme_section_light))
        }
        items(lightThemes, key = { it.id }) { theme ->
            val unlocked = theme.isThemeUnlocked(unlockedThemes, claimedAchievementTitles)
            ThemeShopCard(
                theme = theme,
                isSelected = theme.id == currentThemeId,
                isUnlocked = unlocked,
                isPreview = theme.id == previewThemeId,
                kindLabel = lightLabel,
                lockedLabel = lockedLabel,
                onClick = {
                    if (unlocked) {
                        FeedbackManager.playLaser(context, haptic)
                        onPreviewTheme(null)
                        if (theme.id != currentThemeId) {
                            onThemeSelected(theme.id)
                            onCelebrate()
                        }
                    } else {
                        FeedbackManager.playLaser(context, haptic)
                        onPreviewTheme(theme.id)
                        onCelebrate()
                    }
                }
            )
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(modifier = Modifier.height(4.dp))
            if (previewTheme != null) {
                PreviewActions(
                    theme = previewTheme,
                    balance = balance,
                    onPurchase = {
                        if (onPurchaseTheme(previewTheme.id)) {
                            FeedbackManager.playCoin(context, haptic)
                            onCelebrate()
                            onPreviewTheme(null)
                        }
                    },
                    onReturnToMine = { onPreviewTheme(null) },
                    onInspect = onDone
                )
            } else {
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentColor,
                        contentColor = AccentOnColor
                    ),
                    shape = AccentButtonShape
                ) {
                    Text(
                        text = stringResource(R.string.theme_done),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
}

@Composable
private fun ThemeActionChip(
    text: String,
    onClick: () -> Unit
) {
    Text(
        text = text,
        color = AccentColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AccentColor.copy(alpha = 0.12f))
            .border(1.dp, AccentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    )
}

@Composable
private fun PreviewActions(
    theme: AppThemeConfig,
    balance: Int,
    onPurchase: () -> Unit,
    onReturnToMine: () -> Unit,
    onInspect: () -> Unit
) {
    Column {
        when (val rule = theme.unlockRule) {
            is ThemeUnlockRule.Paid -> {
                val canAfford = balance >= rule.price
                val priceLabel = currencyString(R.string.theme_price, rule.price)
                FormSubmitButton(
                    text = if (canAfford) {
                        stringResource(R.string.theme_buy_for, priceLabel)
                    } else {
                        stringResource(R.string.theme_buy_no_funds)
                    },
                    enabled = canAfford,
                    onClick = onPurchase,
                    modifier = Modifier.then(
                        if (canAfford) {
                            Modifier.softGlow(
                                color = AccentColor,
                                shape = AccentButtonShape,
                                radius = 10.dp,
                                alpha = 0.24f
                            )
                        } else {
                            Modifier
                        }
                    )
                )
            }
            is ThemeUnlockRule.Achievement -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassBackground)
                        .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🏆", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            R.string.theme_unlocks_for,
                            stringResource(rule.titleRes)
                        ),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            ThemeUnlockRule.Free, is ThemeUnlockRule.Level -> Unit
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onReturnToMine) {
                Text(
                    text = stringResource(R.string.theme_return_mine),
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
            IconButton(onClick = onInspect) {
                EmojiIcon(
                    emoji = "👁",
                    size = 20.dp,
                    contentDescription = stringResource(R.string.theme_inspect)
                )
            }
        }
    }
}

@Composable
private fun ThemeSectionHeader(title: String) {
    Text(
        text = title,
        color = TextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

