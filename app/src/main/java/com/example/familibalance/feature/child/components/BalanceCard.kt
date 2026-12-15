package com.example.familibalance.feature.child.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.CashoutRequest
import com.example.familibalance.ui.components.CardFrameBox
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.components.LockIconSlot
import com.example.familibalance.ui.theme.AnimatedAmountText
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.StatusYellowText
import com.example.familibalance.ui.theme.avatar.ClayAvatarExpression
import com.example.familibalance.ui.theme.avatarFrameTypeOf
import com.example.familibalance.ui.theme.heroContentColor
import com.example.familibalance.ui.theme.heroGradientColors
import com.example.familibalance.ui.theme.press3d
import com.example.familibalance.ui.theme.rememberReducedMotion
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.GamificationEngine
import com.example.familibalance.util.rewardCurrencySymbol

/**
 * Компактная hero-карточка баланса: единственный акцентный градиент на главной.
 *
 * С версии 2.5.15 карточка живёт внутри **окна рамки** ([CardFrameBox]):
 * рамка растягивается на всю ширину, а градиент и контент вписываются в её
 * прозрачную область (самое узкое окно — 256×131 dp у «Королевской короны»).
 * Маскот рисуется поверх рамки и может слегка выходить за её границы.
 *
 * Уровень показывается ТОЛЬКО здесь (в чипе уровня) — в строке профиля его
 * больше нет, чтобы не дублировать одно и то же значение дважды.
 */
@Composable
fun BalanceCard(
    animatedBalance: Int,
    onBadgePositioned: (Offset) -> Unit,
    onCashOutClick: (() -> Unit)? = null,
    cashoutEnabled: Boolean = true,
    /** true — уже есть заявка на проверке: кнопка показывает статус и замок. */
    cashoutPending: Boolean = false,
    /** Аватар ребёнка — поверх рамки справа; рамка (frameId) обводит карточку. */
    avatarId: String = "",
    frameId: String = "NONE",
    level: Int = 1,
    xpIntoLevel: Long = 0,
    xpForNext: Long = 1,
    multiplier: Double = 1.0,
    /** Клик по чипу уровня — открывает «Историю уровня и опыта». */
    onLevelClick: (() -> Unit)? = null
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val contentColor = heroContentColor()
    val frameType = avatarFrameTypeOf(frameId)
    val cardShape = RoundedCornerShape(18.dp)
    val heroBrush = Brush.linearGradient(
        colors = theme.heroGradientColors(),
        start = Offset.Zero,
        end = Offset.Infinite
    )

    val reduced = rememberReducedMotion()

    // Заполнение шкалы XP: раньше полоска «телепортировалась» на новое значение.
    val xpFraction by animateFloatAsState(
        targetValue = if (xpForNext > 0) {
            (xpIntoLevel.toFloat() / xpForNext).coerceIn(0f, 1f)
        } else {
            0f
        },
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 220f),
        label = "xpFraction"
    )

    // Повышение уровня: чип подпрыгивает и вспыхивает.
    var previousLevel by remember { mutableStateOf(level) }
    val levelUp = remember { Animatable(0f) }
    LaunchedEffect(level) {
        if (level > previousLevel && !reduced) {
            levelUp.snapTo(0f)
            levelUp.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }
        previousLevel = level
    }
    val levelPulse = if (reduced) 0f else levelUp.value

    // Медленный блик по градиенту карточки (раз в ~6 секунд).
    val gloss = rememberInfiniteTransition(label = "heroGloss").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heroGlossValue"
    )

    // Чип уровня нажимается как физическая кнопка.
    val xpInteraction = remember { MutableInteractionSource() }
    val rankName = stringResource(
        GamificationEngine.rankTitleRes(GamificationEngine.rankForLevel(level))
    )

    CardFrameBox(
        type = frameType,
        modifier = Modifier.fillMaxWidth()
    ) { cardModifier ->
        // Внешний бокс без clip: маскот может выходить за край карточки и рамки.
        Box(modifier = cardModifier) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cardShape)
                    .background(heroBrush)
                    // Медленный блик по поверхности: карточка «живёт», даже когда
                    // ребёнок ничего не нажимает. Значение читается в фазе отрисовки —
                    // рекомпозиции нет, отдельный слой не создаётся.
                    .drawWithContent {
                        drawContent()
                        if (reduced) return@drawWithContent
                        val p = gloss.value
                        val band = size.width * 0.35f
                        val x = -band + p * (size.width + band * 2f)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                start = Offset(x, 0f),
                                end = Offset(x + band, size.height)
                            )
                        )
                    }
            ) {
                // Мягкий световой блик сверху-слева.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                                center = Offset(0f, 0f),
                                radius = 380f
                            )
                        )
                )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // Справа оставлено место под маскота (96 dp + вынос 24 dp).
                    .padding(start = 11.dp, top = 8.dp, bottom = 8.dp, end = 87.dp),
                verticalArrangement = Arrangement.Center
            ) {
                // 1) Заголовок и чип уровня в одной строке.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.child_balance).uppercase(),
                        color = contentColor.copy(alpha = 0.78f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = 1f + levelPulse * 0.12f
                                scaleY = 1f + levelPulse * 0.12f
                            }
                            .press3d(interactionSource = xpInteraction, enabled = onLevelClick != null)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(
                                interactionSource = xpInteraction,
                                indication = null,
                                enabled = onLevelClick != null
                            ) { onLevelClick?.invoke() },
                        shape = RoundedCornerShape(9.dp),
                        color = contentColor.copy(alpha = (0.20f + levelPulse * 0.35f).coerceAtMost(1f)),
                        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            FixIcon(type = FixIconType.RATE_LEVEL_UP, size = 11.dp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stringResource(R.string.child_level_rank_badge, level, rankName),
                                color = contentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(1.dp))

                // 2) Сумма баланса. Позиция нужна для полёта монеток.
                Box(
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        val pos = coordinates.positionInRoot()
                        onBadgePositioned(
                            Offset(
                                pos.x + coordinates.size.width / 2f,
                                pos.y + coordinates.size.height / 2f
                            )
                        )
                    }
                ) {
                    AnimatedAmountText(
                        text = "$animatedBalance ${rewardCurrencySymbol()}",
                        color = contentColor,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 3) Множитель + шкала XP + счётчик опыта одной строкой.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = StatusYellowText.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, StatusYellowText.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            FixIcon(type = FixIconType.RATE_MULTIPLIER, size = 11.dp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stringResource(R.string.child_reward_mult, multiplier),
                                color = contentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(contentColor.copy(alpha = 0.25f))
                    ) {
                        if (xpFraction > 0.001f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(xpFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(contentColor)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.child_xp_progress, xpIntoLevel, xpForNext),
                        color = contentColor.copy(alpha = 0.82f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // 4) Кнопка вывода наличных.
                if (onCashOutClick != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val cashoutContentColor = if (theme.isDark) theme.background else theme.primaryText
                    Button(
                        onClick = {
                            FeedbackManager.playClick(context, haptic)
                            onCashOutClick()
                        },
                        enabled = cashoutEnabled,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .shadow(
                                elevation = 5.dp,
                                shape = RoundedCornerShape(12.dp),
                                spotColor = theme.accent.copy(alpha = 0.45f)
                            ),
                        shape = RoundedCornerShape(12.dp),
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
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            }

            // Маскот — поверх рамки: выглядывает из-за правого края карточки.
            if (avatarId.isNotBlank()) {
                CloudAvatar(
                    avatarId = avatarId,
                    size = 96.dp,
                    expression = ClayAvatarExpression.HAPPY,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 24.dp, y = (-10).dp)
                )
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
