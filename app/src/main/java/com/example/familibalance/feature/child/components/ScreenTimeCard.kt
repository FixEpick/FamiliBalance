package com.example.familibalance.feature.child.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.theme.AccentButtonShape
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.accentButtonChrome
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.glassCard

/** Компактная карточка экранного времени: заголовок, прогресс и покупка минут. */
@Composable
fun ScreenTimeCard(
    boughtMinutesToday: Int,
    dailyLimit: Int,
    /** Лямбда-провайдер: прогресс читается в Draw-фазе, а не в композиции. */
    progress: () -> Float,
    canBuyTime: Boolean,
    onBuyTime: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FixIcon(type = FixIconType.SCREEN_TIME, size = 40.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.child_screen_time_title),
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.child_bought_minutes, boughtMinutesToday, dailyLimit),
                color = TextSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(TextMuted.copy(alpha = 0.22f))
            ) {
                // Без условия в композиции: прогресс читается только внутри
                // лямбды индикатора (Draw-фаза). При нуле полоса просто пустая.
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxSize(),
                    color = AccentColor,
                    trackColor = Color.Transparent
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onBuyTime,
                enabled = canBuyTime,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .accentButtonChrome()
                    .bounceClick(),
                shape = AccentButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = AccentOnColor,
                    disabledContainerColor = Color.Transparent,
                    disabledContentColor = TextSecondary
                )
            ) {
                Text(
                    text = stringResource(R.string.child_buy_time_btn),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.child_daily_limit_note, dailyLimit),
                color = TextMuted,
                fontSize = 11.sp
            )
        }
    }
}
