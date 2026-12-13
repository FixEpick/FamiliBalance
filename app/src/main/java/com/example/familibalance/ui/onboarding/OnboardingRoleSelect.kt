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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.GameButton
import com.example.familibalance.ui.components.GameButtonVariant
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.LanguageSelectorButton
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.TextPrimary

private const val REVEAL_DURATION_MS = 520

/**
 * Первый экран онбординга: выбор роли.
 * Элементы появляются каскадом, иконка мягко пульсирует.
 */
@Composable
fun OnboardingRoleSelect(
    onParentClick: () -> Unit,
    onChildClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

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
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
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
                GameIcon(icon = GameIconType.Family, tint = AccentColor, size = 68.dp)
            }

            Spacer(modifier = Modifier.height(28.dp))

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

            Spacer(modifier = Modifier.height(14.dp))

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

            Spacer(modifier = Modifier.height(36.dp))

            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(REVEAL_DURATION_MS, delayMillis = 180)) +
                    slideInVertically(tween(REVEAL_DURATION_MS, delayMillis = 180)) { it / 3 }
            ) {
                GameButton(
                    text = stringResource(R.string.onboarding_role_parent),
                    icon = GameIconType.Family,
                    variant = GameButtonVariant.Electric,
                    onClick = onParentClick,
                    modifier = Modifier
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0xFF3B82F6),
                            spotColor = Color(0xFF3B82F6)
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(REVEAL_DURATION_MS, delayMillis = 260)) +
                    slideInVertically(tween(REVEAL_DURATION_MS, delayMillis = 260)) { it / 3 }
            ) {
                GameButton(
                    text = stringResource(R.string.onboarding_role_child),
                    icon = GameIconType.Gamepad,
                    variant = GameButtonVariant.Lime,
                    onClick = onChildClick,
                    modifier = Modifier
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0xFFA3E635),
                            spotColor = Color(0xFFA3E635)
                        )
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
