package com.example.familibalance.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.LanguageSelectorButton
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.press3d
import com.example.familibalance.ui.theme.rememberDeviceTilt
import com.example.familibalance.ui.theme.rememberReducedMotion
import com.example.familibalance.util.FeedbackManager

private const val REVEAL_DURATION_MS = 520

private val ParentAccent = Color(0xFF3B82F6)
private val ChildAccent = Color(0xFFA3E635)
private val RoleCardBase = Color(0xFF0F172A)

/**
 * Первый экран онбординга: выбор роли.
 *
 * Вместо двух плоских кнопок — две карточки-персонажа с иконкой,
 * подзаголовком и откликом на нажатие (продавливание + наклон).
 * Это превращает выбор из «нажать кнопку» в «выбрать, кто ты»,
 * что и нужно на первом экране детско-родительского приложения.
 */
@Composable
fun OnboardingRoleSelect(
    onParentClick: () -> Unit,
    onChildClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val reduced = rememberReducedMotion()
    val tilt = rememberDeviceTilt(maxPitchDegrees = 6f, maxRollDegrees = 8f)

    val pulse by rememberInfiniteTransition(label = "rolePulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rolePulseValue"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Герой: иконка семьи в круге. Наклоняется за устройством —
            // на экране выбора персонажа это читается как «живая» картинка.
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        scaleX = if (reduced) 1f else pulse
                        scaleY = if (reduced) 1f else pulse
                        rotationX = tilt.pitch.value
                        rotationY = tilt.roll.value
                        cameraDistance = 14f * density
                    }
                    .shadow(24.dp, CircleShape, ambientColor = AccentColor, spotColor = AccentColor)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                AccentColor.copy(alpha = 0.32f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(2.dp, AccentColor.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                GameIcon(icon = GameIconType.Family, tint = AccentColor, size = 62.dp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(REVEAL_DURATION_MS)) +
                    slideInVertically(tween(REVEAL_DURATION_MS)) { it / 4 }
            ) {
                Text(
                    text = stringResource(R.string.onboarding_role_title),
                    color = AccentColor,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(REVEAL_DURATION_MS, delayMillis = 90)) +
                    slideInVertically(tween(REVEAL_DURATION_MS, delayMillis = 90)) { it / 4 }
            ) {
                Text(
                    text = stringResource(R.string.onboarding_role_desc),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(REVEAL_DURATION_MS, delayMillis = 180)) +
                    slideInVertically(tween(REVEAL_DURATION_MS, delayMillis = 180)) { it / 3 }
            ) {
                RoleCard(
                    title = stringResource(R.string.onboarding_role_parent),
                    subtitle = stringResource(R.string.onboarding_role_parent_desc),
                    icon = GameIconType.Family,
                    accent = ParentAccent,
                    onClick = onParentClick
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(REVEAL_DURATION_MS, delayMillis = 260)) +
                    slideInVertically(tween(REVEAL_DURATION_MS, delayMillis = 260)) { it / 3 }
            ) {
                RoleCard(
                    title = stringResource(R.string.onboarding_role_child),
                    subtitle = stringResource(R.string.onboarding_role_child_desc),
                    icon = GameIconType.Gamepad,
                    accent = ChildAccent,
                    onClick = onChildClick
                )
            }
        }

        LanguageSelectorButton(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20.dp, end = 16.dp)
        )
    }
}

/**
 * Карточка роли: иконка в цветном круге, название, пояснение и стрелка.
 * На нажатие реагирует продавливанием в перспективе ([press3d]).
 */
@Composable
private fun RoleCard(
    title: String,
    subtitle: String,
    icon: GameIconType,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .press3d(interaction)
            .shadow(14.dp, shape, ambientColor = accent, spotColor = accent)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), RoleCardBase)
                )
            )
            .border(1.dp, accent.copy(alpha = 0.5f), shape)
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                FeedbackManager.playClick(context, haptic)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.10f))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            GameIcon(icon = icon, tint = accent, size = 24.dp)
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }

        GameIcon(
            icon = GameIconType.ArrowForward,
            tint = accent.copy(alpha = 0.85f),
            size = 18.dp
        )
    }
}
