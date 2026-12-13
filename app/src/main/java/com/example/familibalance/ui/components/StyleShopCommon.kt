package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.bounceClick

/** Кнопка вкладки «Темы / Аватары / Рамки». */
@Composable
internal fun StyleShopTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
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
        Text(
            text = label,
            color = foreground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
