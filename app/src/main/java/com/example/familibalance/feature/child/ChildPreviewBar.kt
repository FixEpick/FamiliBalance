package com.example.familibalance.feature.child

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudGlyph
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.ui.theme.icons.ClayIcon
import com.example.familibalance.util.currencyString

/**
 * Компактная стеклянная плашка live-preview над нижней навигацией:
 * показывается, когда шторка тем закрыта, а previewThemeId активен.
 * Для платной темы с достаточным балансом — кнопка покупки,
 * иначе иконка замка/кубка. ✕ возвращает сохранённую тему.
 */
@Composable
internal fun ThemePreviewBar(
    theme: AppThemeConfig,
    balance: Int,
    secondsLeft: Int = 0,
    onBuy: () -> Unit,
    onClose: () -> Unit
) {
    val title = if (theme.titleRes != 0) stringResource(theme.titleRes) else theme.title
    val previewTitle = if (secondsLeft > 0) {
        stringResource(R.string.theme_preview_title_timer, title, secondsLeft)
    } else {
        stringResource(R.string.theme_preview_title, title)
    }
    PreviewBar(
        title = previewTitle,
        rule = theme.unlockRule,
        balance = balance,
        onBuy = onBuy,
        onClose = onClose
    )
}

/**
 * Плашка живой примерки рамки карточки баланса — аналог [ThemePreviewBar]:
 * показывается, когда шторка магазина закрыта, а примерка идёт.
 */
@Composable
internal fun FramePreviewBar(
    frame: AvatarFrameType,
    balance: Int,
    secondsLeft: Int = 0,
    onBuy: () -> Unit,
    onClose: () -> Unit
) {
    val title = stringResource(frame.titleRes)
    val previewTitle = if (secondsLeft > 0) {
        stringResource(R.string.frame_preview_title_timer, title, secondsLeft)
    } else {
        stringResource(R.string.frame_preview_title, title)
    }
    PreviewBar(
        title = previewTitle,
        rule = frame.unlockRule,
        balance = balance,
        onBuy = onBuy,
        onClose = onClose
    )
}

/** Общая раскладка плашки предпросмотра (тема и рамка выглядят одинаково). */
@Composable
private fun PreviewBar(
    title: String,
    rule: ThemeUnlockRule,
    balance: Int,
    onBuy: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .glassCard()
            .background(GlassBackground.copy(alpha = 0.85f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClayIcon(type = CloudIconType.EYE, size = 18.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        when (rule) {
            is ThemeUnlockRule.Paid -> {
                if (balance >= rule.price) {
                    val priceLabel = currencyString(R.string.theme_price, rule.price)
                    TextButton(
                        onClick = onBuy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.theme_buy_for, priceLabel),
                            color = AccentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    CloudGlyph(type = CloudIconType.LOCK, size = 16.dp, tint = TextSecondary)
                }
            }
            is ThemeUnlockRule.Achievement -> CloudGlyph(
                type = CloudIconType.ACHIEVEMENTS,
                size = 16.dp,
                tint = AccentColor
            )
            ThemeUnlockRule.Free, is ThemeUnlockRule.Level -> Unit
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(28.dp)
        ) {
            ClayIcon(
                type = CloudIconType.CROSS,
                size = 14.dp,
                baseColor = TextSecondary
            )
        }
    }
}
