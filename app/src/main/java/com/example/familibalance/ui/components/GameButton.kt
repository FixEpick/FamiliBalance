package com.example.familibalance.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class GameButtonVariant(
    val background: Color,
    val shadow: Color,
    val border: Color?,
    val text: Color
) {
    Lime(Color(0xFFA3E635), Color(0xFF4D7C0F), null, Color(0xFF0F172A)),
    Slate(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF334155), Color(0xFFE2E8F0)),
    Electric(Color(0xFF3B82F6), Color(0xFF1D4ED8), null, Color(0xFFFFFFFF)),
    Amber(Color(0xFFF59E0B), Color(0xFFB45309), null, Color(0xFF0F172A))
}

/**
 * Киберпанк-кнопка с 3D-эффектом: при нажатии «вдавливается»
 * (смещается вниз, нижняя тень уменьшает толщину).
 *
 * Если [showLock] = true и кнопка неактивна ([enabled] = false),
 * слева от текста отображается анимированная иконка замочка.
 * Неактивная кнопка приглушена (пониженная прозрачность), активная — яркая.
 */
@Composable
fun GameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    icon: GameIconType? = null,
    variant: GameButtonVariant = GameButtonVariant.Lime,
    enabled: Boolean = true,
    showLock: Boolean = false,
    /** Запрос выполняется: кнопка заблокирована и показывает спиннер. */
    loading: Boolean = false,
    height: Dp = 56.dp,
    cornerRadius: Dp = 12.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    // Загрузка сама по себе делает кнопку неактивной: повторное нажатие
    // не отправит форму второй раз.
    val active = enabled && !loading

    // Анимация прозрачности контента при отключении/включении кнопки.
    // Не ниже 0.72: раньше текст и замок у заблокированной кнопки
    // сливались с фоном, и состояние «требуется ввод» не читалось.
    val contentAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0.72f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "buttonContentAlpha"
    )

    val faceOffset by animateDpAsState(
        targetValue = if (pressed && active) 4.dp else 0.dp,
        label = "faceOffset"
    )
    val depth by animateDpAsState(
        targetValue = if (pressed && enabled) 2.dp else 6.dp,
        label = "depth"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height + 8.dp)
    ) {
        // «Дно» кнопки — создаёт 3D-толщину
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(height)
                .offset { IntOffset(0, depth.roundToPx()) }
                .clip(shape)
                .background(if (active) variant.shadow else variant.shadow.copy(alpha = 0.55f))
        )
        // Лицевая часть
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(height)
                .offset { IntOffset(0, faceOffset.roundToPx()) }
                .clip(shape)
                .background(if (active) variant.background else variant.background.copy(alpha = 0.66f))
                .then(
                    if (variant.border != null) {
                        Modifier.border(1.dp, variant.border, shape)
                    } else Modifier
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = active,
                    onClick = onClick
                )
                // Одна семантическая нода для TalkBack и UI-тестов:
                // текст, состояние и клик читаются как единая кнопка.
                .semantics(mergeDescendants = true) {},
            contentAlignment = Alignment.Center
        ) {
            // Внутренние отступы + центрирование группы «иконка + текст».
            // Раньше текст растягивался через weight(1f) на всю ширину, из-за
            // чего иконка прижималась к самому краю кнопки и выглядела
            // «выпавшей» из неё (особенно на коротких подписях онбординга).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
                    // Альфа — в Draw-фазе: анимация 200 мс не пересобирает
                    // композицию кнопки со всем содержимым.
                    .graphicsLayer { alpha = contentAlpha },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (loading) {
                        // Спиннер вместо иконки/замка: видно, что запрос ушёл.
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = variant.text,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        // Замок плавно разворачивается слева от текста, пока форма не готова.
                        LockIconSlot(
                            visible = showLock && !active,
                            tint = variant.text.copy(alpha = 0.9f)
                        )
                        // Основная иконка/эмодзи скрывается на время блокировки,
                        // чтобы не дублировать акцент и не «прыгала» ширина текста.
                        AnimatedVisibility(
                            visible = !(showLock && !active),
                            enter = fadeIn(tween(durationMillis = 200, easing = FastOutSlowInEasing)) +
                                expandHorizontally(tween(durationMillis = 200, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(durationMillis = 160, easing = FastOutSlowInEasing)) +
                                shrinkHorizontally(tween(durationMillis = 160, easing = FastOutSlowInEasing))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (icon != null) {
                                    GameIcon(
                                        icon = icon,
                                        tint = if (active) variant.text else variant.text.copy(alpha = 0.82f),
                                        size = 22.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else if (!emoji.isNullOrBlank()) {
                                    Text(text = emoji, fontSize = 20.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                            }
                        }
                    }
                    Text(
                        text = text,
                        color = if (active) variant.text else variant.text.copy(alpha = 0.86f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
