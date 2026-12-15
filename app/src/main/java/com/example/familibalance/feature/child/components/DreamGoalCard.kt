package com.example.familibalance.feature.child.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.familibalance.R
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.util.*
import com.example.familibalance.ui.theme.*

/**
 * Карточка цели-мечты (копилка): прогресс по накоплениям и клейм при достижении.
 *
 * Прогресс считается по [dreamSaved] (копилка), а НЕ по общему балансу:
 * свободные деньги и накопления на мечту живут раздельно.
 */
@Composable
fun DreamGoalCard(
    dreamTitle: String,
    dreamTarget: Int,
    dreamSaved: Int,
    isProcessingAction: Boolean,
    cooldownDaysLeft: Int = 0,
    onEdit: () -> Unit = {},
    onDeposit: () -> Unit = {},
    onWithdraw: () -> Unit = {},
    onClaim: () -> Unit
) {
    val title = if (dreamTitle.isBlank()) {
        stringResource(R.string.child_dream_default_title)
    } else dreamTitle
    val progressFraction = (dreamSaved.toFloat() / dreamTarget).coerceIn(0f, 1f)
    val isGoalReached = dreamSaved >= dreamTarget

    val targetProgress = if (isGoalReached) 1f else progressFraction
    val currentProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "dreamProgress"
    )

    val progressBarColor = if (isGoalReached) StatusYellow else LocalAppPalette.current.primaryNeon

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = isGoalReached && !isProcessingAction,
                onClick = onClaim
            )
            .glassCard(),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FixIcon(type = FixIconType.DREAM_GOAL, size = 36.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        color = if (isGoalReached) StatusYellow else TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DreamCooldownStar(cooldownDaysLeft = cooldownDaysLeft)
                    // Кнопка редактирования цели — всегда доступна
                    // (кулдаун контролируется на уровне setDreamGoal/UI).
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dream_edit_btn),
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$dreamSaved / $dreamTarget ${rewardCurrencySymbol()}",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.dream_progress_percent, (progressFraction * 100).toInt()),
                    color = if (isGoalReached) StatusYellow else TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            // Прогресс-бар с отметками этапов 25% / 50% / 75%.
            Box(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { currentProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = progressBarColor,
                    trackColor = LocalAppPalette.current.primaryNeon.copy(alpha = 0.15f),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                listOf(0.25f, 0.5f, 0.75f).forEach { milestone ->
                    // Тик на доле ширины: fillMaxWidth(milestone) + CenterEnd
                    // ставит отметку ровно на 25%/50%/75% прогресс-бара.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(milestone)
                            .height(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(2.dp)
                                .height(10.dp)
                                .background(
                                    if (currentProgress >= milestone) progressBarColor
                                    else LocalAppPalette.current.primaryNeon.copy(alpha = 0.35f),
                                    RoundedCornerShape(1.dp)
                                )
                        )
                    }
                }
            }
            if (isGoalReached) {
                Text(
                    text = stringResource(R.string.child_dream_reached),
                    color = StatusYellow,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            } else {
                // Копилка пополняется и опустошается только вручную:
                // обычные начисления и траты из кошелька прогресс не меняют.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DreamMoneyButton(
                        text = stringResource(R.string.dream_save_btn),
                        enabled = !isProcessingAction && dreamSaved < dreamTarget,
                        primary = true,
                        onClick = onDeposit,
                        modifier = Modifier.weight(1f)
                    )
                    DreamMoneyButton(
                        text = stringResource(R.string.dream_withdraw_btn),
                        enabled = !isProcessingAction && dreamSaved > 0,
                        primary = false,
                        onClick = onWithdraw,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Компактный CTA «Выбрать цель-мечту», когда цель ещё не задана. */
@Composable
fun DreamGoalEmptyCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .glassCard()
            .clickable(onClick = onClick),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FixIcon(type = FixIconType.DREAM_GOAL, size = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.child_dream_choose_title),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.child_dream_choose_subtitle),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Text(
                text = "›",
                color = TextMuted,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Звёздочка с тултипом: показывает, через сколько дней можно сменить цель. */
@Composable
private fun DreamCooldownStar(cooldownDaysLeft: Int) {
    var showHint by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    Box {
        Box(
            modifier = Modifier.clickable { showHint = !showHint }
        ) {
            // Звёздочка из общего глиняного набора вместо текстового эмодзи.
            CloudGlyph(type = CloudIconType.STAR, size = 20.dp)
        }
        if (showHint && cooldownDaysLeft > 0) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, with(density) { 26.dp.roundToPx() }),
                onDismissRequest = { showHint = false },
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpaceBgStart,
                    border = BorderStroke(1.dp, GlassStroke),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = stringResource(R.string.child_dream_cooldown, cooldownDaysLeft),
                        color = TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/** Компактная кнопка копилки: «Отложить» (акцентная) / «Вернуть» (контурная). */
@Composable
private fun DreamMoneyButton(
    text: String,
    enabled: Boolean,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppPalette.current.primaryNeon
    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(40.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = SpaceBgStart,
                disabledContainerColor = accent.copy(alpha = 0.3f),
                disabledContentColor = TextMuted
            )
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(40.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            border = BorderStroke(1.dp, if (enabled) accent else TextMuted.copy(alpha = 0.4f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = accent,
                disabledContentColor = TextMuted.copy(alpha = 0.5f)
            )
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
