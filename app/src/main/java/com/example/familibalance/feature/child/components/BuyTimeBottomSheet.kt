package com.example.familibalance.feature.child.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.AppBottomSheet
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.CloudBadge
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassCardShape
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.glassCard
import com.example.familibalance.util.ScreenTimeTariffs
import com.example.familibalance.util.rewardCurrencySymbol

/**
 * Шторка покупки экранного времени.
 *
 * Обёртка — общий [AppBottomSheet], поэтому фон, ручка, затемнение
 * и отступы совпадают с остальными шторками приложения.
 */
@Composable
fun BuyTimeBottomSheet(
    currentBalance: Int,
    boughtMinutesToday: Int,
    dailyLimit: Int,
    isProcessing: Boolean = false,
    onBuyTime: (cost: Int, minutes: Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    val minutesLeftToday = (dailyLimit - boughtMinutesToday).coerceAtLeast(0)

    AppBottomSheet(onDismissRequest = onDismissRequest) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            CloudBadge(type = CloudIconType.SCREEN_TIME, size = 36.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.child_buytime_title),
                color = AccentColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.child_buytime_limit, dailyLimit, minutesLeftToday),
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        val tariffs = ScreenTimeTariffs.PACKAGES.map { pkg ->
            TariffData(
                pluralStringResource(R.plurals.child_tariff_minutes, pkg.minutes, pkg.minutes),
                pkg.cost,
                pkg.minutes
            )
        }

        tariffs.forEach { tariff ->
            val fitsLimit = boughtMinutesToday + tariff.minutes <= dailyLimit
            val hasMoney = currentBalance >= tariff.cost
            val isAvailable = !isProcessing && hasMoney && fitsLimit
            // Причина недоступности тарифа — всегда текстом, а не просто «серым».
            val unavailableReason: String? = when {
                isAvailable -> null
                isProcessing -> stringResource(R.string.child_tariff_reason_busy)
                !fitsLimit -> stringResource(
                    R.string.child_tariff_reason_limit,
                    minutesLeftToday
                )
                else -> stringResource(
                    R.string.child_tariff_reason_no_funds,
                    "${tariff.cost} ${rewardCurrencySymbol()}"
                )
            }
            Card(
                onClick = {
                    if (isAvailable) {
                        onBuyTime(tariff.cost, tariff.minutes)
                    }
                },
                enabled = isAvailable,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .glassCard()
                    .bounceClick(),
                shape = GlassCardShape,
                colors = CardDefaults.cardColors(
                    containerColor = if (isAvailable) GlassBackground else GlassBackground.copy(alpha = 0.15f),
                    disabledContainerColor = GlassBackground.copy(alpha = 0.15f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tariff.title,
                            color = if (isAvailable) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (unavailableReason != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = unavailableReason,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (isAvailable) AccentColor.copy(alpha = 0.2f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (isAvailable) AccentColor else TextSecondary.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${tariff.cost} ${rewardCurrencySymbol()}",
                            color = if (isAvailable) AccentColor else TextSecondary.copy(alpha = 0.4f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class TariffData(
    val title: String,
    val cost: Int,
    val minutes: Int
)
