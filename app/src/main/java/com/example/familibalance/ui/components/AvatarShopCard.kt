package com.example.familibalance.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.SelectionCheckBadge
import com.example.familibalance.ui.theme.StatusGreen
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.avatar.ClayAvatarExpression
import com.example.familibalance.ui.theme.avatar.blendColor
import com.example.familibalance.ui.theme.design.GlowTokens
import com.example.familibalance.ui.theme.design.MotionTokens
import com.example.familibalance.ui.theme.design.motionTween
import com.example.familibalance.ui.theme.press3d
import com.example.familibalance.ui.theme.selectionScale
import com.example.familibalance.ui.theme.softGlow
import com.example.familibalance.util.currencyString
import kotlinx.coroutines.launch

/**
 * Карточка аватара в сетке 3×3.
 *
 * Внешний вид полностью выводится из [AvatarCardState], поэтому четыре
 * состояния (выбран, открыт, «хватает денег», закрыт) различимы не только
 * цветом, но и рамкой, бейджем, подписью и полосой накопления — карточки
 * остаются различимыми в оттенках серого.
 *
 * Единственная карточка, которой разрешено свечение, — выбранная:
 * правило `GlowTokens.MAX_ALPHA` / `MAX_RADIUS` не даёт сетке 3×3
 * превратиться в «ёлочную гирлянду».
 */
@Composable
internal fun AvatarShopCard(
    type: CloudAvatarType,
    state: AvatarCardState,
    balance: Int,
    onClick: () -> Unit,
    /** Выбранная в шторке карточка (ещё не применена) — только подсветка. */
    isPicked: Boolean = false
) {
    val accent = AccentColor
    val shape = RoundedCornerShape(GlowTokens.CARD_RADIUS)
    val isSelected = state.isSelected
    val isLocked = state.isLocked
    val title = stringResource(type.titleRes)

    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected || isPicked -> accent
            state is AvatarCardState.AvailableToBuy -> accent.copy(alpha = 0.35f)
            state is AvatarCardState.Locked -> GlassStroke.copy(alpha = 0.70f)
            else -> GlassStroke
        },
        animationSpec = motionTween(MotionTokens.THEME_ACCENT_MS),
        label = "avatarCardBorder"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected || isPicked) 2.dp else 1.dp,
        animationSpec = motionTween(MotionTokens.THEME_ACCENT_MS),
        label = "avatarCardBorderWidth"
    )
    val cardBackground = when (state) {
        AvatarCardState.Selected -> blendColor(GlassBackground, accent, 0.06f)
        is AvatarCardState.AvailableToBuy -> blendColor(GlassBackground, accent, 0.04f)
        is AvatarCardState.Locked -> GlassBackground
        AvatarCardState.Unlocked -> GlassBackground
    }

    // Нажатие «продавливает» карточку в перспективе.
    val interaction = remember { MutableInteractionSource() }

    // «Отказ» вместо простого снека: закрытая карточка коротко дёргается.
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val handleClick: () -> Unit = {
        if (isLocked) {
            scope.launch {
                shake.snapTo(0f)
                shake.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = MotionTokens.SHAKE_MS
                        0f at 0
                        (-MotionTokens.SHAKE_DP) at 60
                        MotionTokens.SHAKE_DP at 120
                        (-MotionTokens.SHAKE_DP * 0.6f) at 180
                        0f at MotionTokens.SHAKE_MS
                    }
                )
            }
        }
        onClick()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectionScale(isSelected, MotionTokens.SELECTED_SCALE)
            .graphicsLayer { translationX = shake.value.dp.toPx() }
            .then(
                if (isSelected) {
                    Modifier.softGlow(
                        color = accent,
                        shape = shape,
                        radius = GlowTokens.MAX_RADIUS,
                        alpha = GlowTokens.MAX_ALPHA
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(cardBackground)
            // Затемнение закрытой карточки: фон + рамка, без второго glow.
            .then(
                if (isLocked) {
                    Modifier.background(Color.Black.copy(alpha = 0.10f))
                } else {
                    Modifier
                }
            )
            .border(borderWidth, borderColor, shape)
            .press3d(
                interactionSource = interaction,
                scaleDown = if (isLocked) MotionTokens.TAP_SCALE_LOCKED else MotionTokens.TAP_SCALE
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = handleClick
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            // Доступный к покупке персонаж подсвечен мягким ореолом —
            // приглашение купить без замка и без внешнего glow.
            if (state is AvatarCardState.AvailableToBuy) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.10f), Color.Transparent)
                            )
                        )
                )
            }
            CloudAvatar(
                avatarId = type.name,
                size = 76.dp,
                expression = when {
                    isSelected -> ClayAvatarExpression.HAPPY
                    isLocked -> ClayAvatarExpression.LOCKED
                    else -> ClayAvatarExpression.NEUTRAL
                }
            )
            if (state is AvatarCardState.Locked) {
                AvatarLockScrim(
                    icon = state.reason.toLockIconKind(),
                    modifier = Modifier.matchParentSize()
                )
            }
            SelectionCheckBadge(
                isSelected = isSelected,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Column(
            modifier = Modifier.heightIn(min = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (state) {
                AvatarCardState.Selected -> Text(
                    text = stringResource(R.string.avatar_selected_label),
                    color = StatusGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                AvatarCardState.Unlocked -> Text(
                    text = stringResource(R.string.avatar_unlocked_label),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1
                )
                is AvatarCardState.AvailableToBuy -> PriceChip(price = state.price, accent = accent)
                is AvatarCardState.Locked -> LockedLabel(
                    reason = state.reason,
                    balance = balance,
                    accent = accent
                )
            }
        }
    }
}

/** Чип цены: мягкая заливка акцентом вместо «неоновой» обводки. */
@Composable
private fun PriceChip(price: Int, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(accent.copy(alpha = GlowTokens.CHIP_FILL_ALPHA))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClayCoinIcon(size = 11.dp, tint = accent)
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = currencyString(R.string.theme_price, price),
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/** Подпись закрытой карточки: дефицит + полоса накопления (или достижение). */
@Composable
private fun LockedLabel(reason: LockReason, balance: Int, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        when (reason) {
            is LockReason.NotEnough -> {
                // Только цена: ребёнку важно «сколько стоит».
                // Сколько не хватает — говорит тост при тапе,
                // а полоса ниже показывает прогресс накопления.
                Text(
                    text = currencyString(R.string.theme_price, reason.price),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(3.dp))
                // Доля balance / price: ребёнок видит, сколько уже накоплено.
                val fraction = (balance.toFloat() / reason.price.coerceAtLeast(1))
                    .coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(GlassStroke.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent.copy(alpha = 0.6f))
                    )
                }
            }
            is LockReason.Achievement -> Text(
                text = stringResource(reason.titleRes),
                color = accent,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            is LockReason.Level -> Text(
                text = stringResource(R.string.avatar_locked_hint),
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Причина блокировки → иконка на затемнении. */
private fun LockReason.toLockIconKind(): LockIconKind = when (this) {
    is LockReason.Achievement -> LockIconKind.TROPHY
    is LockReason.Level -> LockIconKind.STAR
    is LockReason.NotEnough -> LockIconKind.LOCK
}
