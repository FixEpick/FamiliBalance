package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.LocalAppPalette

/**
 * Векторная иконка в мягкой акцентной плашке — замена «облачным»
 * иллюстрациям с персонажем в карточках и шапках меню.
 *
 * Цвет берётся из палитры активной темы, поэтому иконка контрастна
 * и на тёмном, и на светлом фоне. Маскот-персонаж (CloudAvatar)
 * остаётся только в карточке баланса и на экранах профиля/аватаров.
 */
@Composable
fun ThemedIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = size * 0.58f,
    tint: Color = LocalAppPalette.current.primaryNeon
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.35f))
            .background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
