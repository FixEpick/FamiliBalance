package com.example.familibalance.feature.child.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.CashoutRequest
import com.example.familibalance.ui.components.LockIconSlot
import com.example.familibalance.util.*
import com.example.familibalance.ui.theme.*

/**
 * Hero-карточка баланса: единственный акцентный градиент на главной.
 * Крупная сумма, компактная геймификация и кнопка «Вывести наличные».
 * onBadgePositioned — для CoinFlightOverlay.
 */
@Composable
fun BalanceCard(
    animatedBalance: Int,
    onBadgePositioned: (Offset) -> Unit,
    onCashOutClick: (() -> Unit)? = null,
    cashoutEnabled: Boolean = true,
    /** true — уже есть заявка на проверке: кнопка показывает статус и замок. */
    cashoutPending: Boolean = false,
    /** Имя ребёнка для hero-блока; пусто — строка профиля не показывается. */
    childName: String = "",
    /** Аватар и рамка ребёнка — перенесены в hero-блок. */
    avatarId: String = "",
    frameId: String = "NONE",
    onAvatarClick: (() -> Unit)? = null,
    level: Int = 1,
    rankName: String = "",
    xpIntoLevel: Long = 0,
    xpForNext: Long = 1,
    multiplier: Double = 1.0,
    streakDays: Int = 0,
    /** Клик по блоку уровня/XP — открывает «Историю уровня и опыта». */
    onLevelClick: (() -> Unit)? = null
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val contentColor = heroContentColor()
    val heroShape = RoundedCornerShape(24.dp)
    val heroBrush = Brush.linearGradient(
        colors = listOf(theme.accent, theme.backgroundGradientEnd),
        start = Offset.Zero,
        end = Offset.Infinite
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = heroShape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .background(heroBrush)
        ) {
            // Крупный тематический арт-символ справа, уходит за край карточки.
            ThemeArtIcon(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(170.dp)
                    .offset(x = 46.dp),
                alpha = 0.5f
            )
            // Мягкий световой блик сверху-слева.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = 500f
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .onGloballyPositioned { coordinates ->
                        val pos = coordinates.positionInRoot()
                        onBadgePositioned(Offset(pos.x + coordinates.size.width - 80f, pos.y + coordinates.size.height / 2f))
                    }
            ) {
                // Профиль героя: аватар с рамкой, имя и ранг.
                if (childName.isNotBlank() || avatarId.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CloudAvatar(
                            avatarId = avatarId,
                            size = 56.dp,
                            frameId = frameId,
                            modifier = Modifier.clickable(enabled = onAvatarClick != null) {
                                onAvatarClick?.invoke()
                            }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = childName,
                                color = contentColor,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            if (rankName.isNotBlank()) {
                                Text(
                                    text = stringResource(R.string.child_level_badge, level) +
                                        " • " + rankName,
                                    color = contentColor.copy(alpha = 0.82f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Column {
                    Text(
                        text = stringResource(R.string.child_balance).uppercase(),
                        color = contentColor.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    AnimatedAmountText(
                        text = "$animatedBalance ${rewardCurrencySymbol()}",
                        color = contentColor,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Геймификация: уровень, ранг, XP-прогресс и множитель наград.
                // Блок кликабелен (обводка + стрелка) — открывает историю XP.
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = onLevelClick != null) { onLevelClick?.invoke() },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = if (onLevelClick != null) {
                        BorderStroke(1.dp, contentColor.copy(alpha = 0.28f))
                    } else null
                ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = contentColor.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.child_level_badge, level),
                            color = contentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (multiplier > 1.0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = StatusYellow.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, StatusYellow.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.child_reward_mult, multiplier),
                                color = StatusYellow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (onLevelClick != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "›",
                            color = contentColor.copy(alpha = 0.75f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val xpFraction = if (xpForNext > 0) (xpIntoLevel.toFloat() / xpForNext).coerceIn(0f, 1f) else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(contentColor.copy(alpha = 0.25f))
                ) {
                    if (xpFraction > 0.001f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(xpFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(contentColor)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.child_xp_progress, xpIntoLevel, xpForNext),
                    color = contentColor.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                // Расшифровка множителя: «×1.25 (Уровень ×1.14 + Серия ×1.10)».
                if (multiplier > 1.0) {
                    Text(
                        text = stringResource(
                            R.string.mult_breakdown,
                            multiplier,
                            GamificationEngine.levelMultiplier(level),
                            GamificationEngine.streakMultiplier(streakDays)
                        ),
                        color = contentColor.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                }
                }

                if (onCashOutClick != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val cashoutContentColor = if (theme.isDark) theme.background else theme.primaryText
                    Button(
                        onClick = {
                            FeedbackManager.playClick(context, haptic)
                            onCashOutClick()
                        },
                        enabled = cashoutEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(18.dp),
                                spotColor = theme.accent.copy(alpha = 0.5f)
                            ),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = cashoutContentColor,
                            disabledContainerColor = Color.White.copy(alpha = 0.6f),
                            disabledContentColor = cashoutContentColor.copy(alpha = 0.6f)
                        )
                    ) {
                        LockIconSlot(
                            visible = !cashoutEnabled,
                            tint = cashoutContentColor.copy(alpha = 0.6f)
                        )
                        Text(
                            text = if (cashoutPending) {
                                stringResource(R.string.cashout_btn_pending)
                            } else {
                                stringResource(R.string.child_cashout_btn)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

/** Совместимый алиас: старый вызов теперь использует компактный статус-блок. */
@Composable
fun CashoutSection(
    cashoutRequests: List<CashoutRequest>,
    onDismissRejected: (String) -> Unit = {}
) = CashoutStatusSection(
    cashoutRequests = cashoutRequests,
    onDismissRejected = onDismissRejected
)
