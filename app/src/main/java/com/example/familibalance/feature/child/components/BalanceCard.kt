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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.CashoutRequest
import com.example.familibalance.ui.components.LockIconSlot
import com.example.familibalance.ui.theme.AnimatedAmountText
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.StatusYellowText
import com.example.familibalance.ui.theme.ThemeArtIcon
import com.example.familibalance.ui.theme.avatar.ClayAvatarExpression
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
 * Уровень показывается ТОЛЬКО здесь (в блоке XP) — в строке профиля его
 * больше нет, чтобы не дублировать одно и то же значение дважды.
 * Градиент строится из акцента темы (см. [heroGradientColors]) — иначе
 * в светлых темах белый текст оказывался на почти белом фоне.
 */
@Composable
fun BalanceCard(
    animatedBalance: Int,
    onBadgePositioned: (Offset) -> Unit,
    onCashOutClick: (() -> Unit)? = null,
    cashoutEnabled: Boolean = true,
    /** true — уже есть заявка на проверке: кнопка показывает статус и замок. */
    cashoutPending: Boolean = false,
    /** Аватар и рамка ребёнка — у правого края карточки, без клика. */
    avatarId: String = "",
    frameId: String = "NONE",
    level: Int = 1,
    xpIntoLevel: Long = 0,
    xpForNext: Long = 1,
    multiplier: Double = 1.0,
    /** Клик по блоку уровня/XP — открывает «Историю уровня и опыта». */
    onLevelClick: (() -> Unit)? = null
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val contentColor = heroContentColor()
    val heroShape = RoundedCornerShape(24.dp)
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

    // Повышение уровня: бейдж подпрыгивает и вспыхивает.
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

    // Блок уровня/XP нажимается как физическая кнопка.
    val xpInteraction = remember { MutableInteractionSource() }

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
            // Крупный тематический арт-символ справа, уходит за край карточки.
            // Держим ниже и бледнее, чтобы не спорить с текстом.
            ThemeArtIcon(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(132.dp)
                    .offset(x = 50.dp),
                // Приглушаем декор: теперь рядом крупный маскот.
                alpha = 0.16f
            )
            // Маскот — крупный, в правой половине карточки по центру вертикали.
            // Клика по нему нет: выбор тем живёт в нижней кнопке «Стиль и темы».
            if (avatarId.isNotBlank()) {
                CloudAvatar(
                    avatarId = avatarId,
                    size = 132.dp,
                    frameId = frameId,
                    // Маскот крупный — включаем живую рамку (дыхание свечения
                    // и медленный оборот блика). В сетках анимация остаётся
                    // выключенной, чтобы не жечь кадры на девяти иконках.
                    animateFrame = true,
                    // Хозяин экрана встречает ребёнка довольной улыбкой.
                    expression = ClayAvatarExpression.HAPPY,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                )
            }
            // Мягкий световой блик сверху-слева.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = 500f
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .onGloballyPositioned { coordinates ->
                        val pos = coordinates.positionInRoot()
                        onBadgePositioned(
                            Offset(
                                pos.x + coordinates.size.width - 80f,
                                pos.y + coordinates.size.height / 2f
                            )
                        )
                    }
            ) {
                Text(
                    text = stringResource(R.string.child_balance).uppercase(),
                    color = contentColor.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                AnimatedAmountText(
                    text = "$animatedBalance ${rewardCurrencySymbol()}",
                    color = contentColor,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Геймификация в две строки:
                //   1) бейдж «Уровень · Звание» + счётчик XP;
                //   2) отдельный бейдж множителя (×1, ×2 …) + шкала XP.
                // Множитель вынесен на свою строку и не переносится/не сжимается
                // (maxLines = 1, softWrap = false) даже при длинном звании.
                // Блок кликабелен (обводка) — открывает историю XP.
                // Блок прогресса — строго левая половина карточки:
                // текст и шкала не заходят на маскота справа.
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .press3d(interactionSource = xpInteraction, enabled = onLevelClick != null)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = xpInteraction,
                            indication = null,
                            enabled = onLevelClick != null
                        ) { onLevelClick?.invoke() },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = if (onLevelClick != null) {
                        BorderStroke(1.dp, contentColor.copy(alpha = 0.26f))
                    } else null
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                // Вспышка и подскок при повышении уровня.
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .graphicsLayer {
                                        scaleX = 1f + levelPulse * 0.12f
                                        scaleY = 1f + levelPulse * 0.12f
                                    },
                                color = contentColor.copy(alpha = (0.20f + levelPulse * 0.35f).coerceAtMost(1f)),
                                border = BorderStroke(1.dp, contentColor.copy(alpha = 0.50f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                // Уровень и ранг — в одном бейдже: в шапке профиля
                                // этот блок убран, вся информация об уровне теперь здесь.
                                val rankName = stringResource(
                                    GamificationEngine.rankTitleRes(GamificationEngine.rankForLevel(level))
                                )
                                Text(
                                    text = stringResource(R.string.child_level_rank_badge, level, rankName),
                                    color = contentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.child_xp_progress, xpIntoLevel, xpForNext),
                                color = contentColor.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Множитель показываем всегда (включая ×1) — отдельным
                            // бейджем в своей строке, чтобы он никогда не рвался.
                            Surface(
                                color = StatusYellowText.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, StatusYellowText.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.child_reward_mult, multiplier),
                                    color = contentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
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
                        }
                    }
                }

                if (onCashOutClick != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    val cashoutContentColor = if (theme.isDark) theme.background else theme.primaryText
                    Button(
                        onClick = {
                            FeedbackManager.playClick(context, haptic)
                            onCashOutClick()
                        },
                        enabled = cashoutEnabled,
                        // Ширина по контенту: кнопка растёт под подпись, а не
                        // режется половиной ширины карточки («Забрать наличными»
                        // раньше обрезалось по бокам).
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(16.dp),
                                spotColor = theme.accent.copy(alpha = 0.45f)
                            ),
                        shape = RoundedCornerShape(16.dp),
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
                        // Подпись в одну строку и мельче: в половине ширины
                        // карточки «Забрать наличными» переносилось и
                        // обрезалось по нижнему краю кнопки.
                        Text(
                            text = if (cashoutPending) {
                                stringResource(R.string.cashout_btn_pending)
                            } else {
                                stringResource(R.string.child_cashout_btn)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
