package com.example.familibalance.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentButtonShape
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.icons.ClayIcon

/** Кнопка вкладки «Темы / Аватары / Рамки». */
@Composable
internal fun StyleShopTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    /** Иконка набора fix_all_icons_complete слева от подписи. */
    icon: FixIconType? = null,
    onClick: () -> Unit
) {
    val background = if (selected) AccentColor else Color.Transparent
    val foreground = if (selected) AccentOnColor else TextSecondary
    // Фиксированная высота: активная и неактивные вкладки
    // больше не отличаются по размеру.
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .bounceClick()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                // Активная вкладка — полная яркость, неактивная — приглушённая.
                // Иконки набора не перекрашиваются темой.
                FixIcon(
                    type = icon,
                    size = 16.dp,
                    alpha = if (selected) 1f else 0.75f
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                color = foreground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/**
 * Нижняя панель «Магазина стиля».
 *
 * Правила:
 *  - выбранный элемент уже открыт (бесплатный/куплен/разблокирован)
 *    → одна кнопка «Применить»;
 *  - не куплен → кнопка «Купить» (неактивна, если не хватает монет),
 *    а для тем и рамок слева от неё — глазок 30-секундного предпросмотра.
 *
 * @param canPreview есть ли у раздела предпросмотр (у аватаров его нет).
 */
@Composable
internal fun StyleShopBottomBar(
    unlocked: Boolean,
    canBuy: Boolean,
    canPreview: Boolean,
    onApply: () -> Unit,
    onBuy: () -> Unit,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (unlocked) {
            Button(
                onClick = onApply,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .bounceClick(),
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
        } else {
            if (canPreview) {
                OutlinedButton(
                    onClick = onPreview,
                    modifier = Modifier.height(48.dp),
                    shape = AccentButtonShape,
                    border = BorderStroke(1.dp, AccentColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentColor),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    ClayIcon(
                        type = CloudIconType.EYE,
                        size = 20.dp,
                        contentDescription = stringResource(R.string.theme_preview_badge)
                    )
                }
            }
            Button(
                onClick = onBuy,
                enabled = canBuy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .alpha(if (canBuy) 1f else 0.45f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentColor,
                    contentColor = AccentOnColor,
                    disabledContainerColor = AccentColor.copy(alpha = 0.3f),
                    disabledContentColor = AccentOnColor.copy(alpha = 0.6f)
                ),
                shape = AccentButtonShape
            ) {
                Text(
                    text = stringResource(R.string.theme_buy_confirm),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
