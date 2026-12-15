package com.example.familibalance.feature.child.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary

/**
 * Строка вкладки «Тарифы и награды»: иконка + название слева, значение
 * справа. Вынесена из `EconomyBottomSheet.kt`, чтобы шторка не превысила
 * лимит 400 строк (`AGENTS.md` §3) и чтобы строку можно было
 * переиспользовать в других сводках.
 *
 * [icon] — растровая иконка набора (`fix_all_icons_complete` /
 * `fix_missing_icons`). Иконки не перекрашиваются темой: у них
 * собственные градиенты, читаемые на светлом и тёмном фоне.
 */
@Composable
internal fun EconomyRow(
    title: String,
    value: String,
    valueColor: Color = TextPrimary,
    icon: FixIconType? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                FixIcon(type = icon, size = 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(text = title, color = TextMuted, fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
