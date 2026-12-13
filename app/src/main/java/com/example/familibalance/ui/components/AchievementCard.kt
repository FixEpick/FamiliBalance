package com.example.familibalance.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.*
import com.example.familibalance.data.model.*
import com.example.familibalance.util.*

@Composable
fun AchievementCard(
    title: String,
    condition: String,
    description: String,
    reward: String,
    progress: String,
    isLocked: Boolean,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    isReadyToClaim: Boolean = false,
    onClaimClick: (() -> Unit)? = null,
    conditionKind: AchievementConditionKind? = null,
    conditionCount: Int = 0,
    progressCurrent: Int = 0,
    progressTarget: Int = 0
) {
    val displayTitle = title
    val displayCondition = when (conditionKind) {
        AchievementConditionKind.FIVES -> pluralStringResource(R.plurals.ach_condition_fives, conditionCount, conditionCount)
        AchievementConditionKind.WARDROBE_CLEAN -> pluralStringResource(R.plurals.ach_condition_wardrobe, conditionCount, conditionCount)
        AchievementConditionKind.ROOM_CLEAN -> pluralStringResource(R.plurals.ach_condition_room, conditionCount, conditionCount)
        null -> condition
    }
    val displayDescription = if (isLocked) stringResource(R.string.ach_locked_desc) else description
    val displayReward = if (isLocked) "??? ${rewardCurrencySymbol()}" else reward
    val lockedDesc = stringResource(R.string.a11y_locked_achievement)
    val completedDesc = stringResource(R.string.a11y_achievement_completed)

    // Рамка карточки: зелёная у выполненной ачивки, обычная у остальных.
    // Цвет плавно перетекает в момент получения.
    val borderColor by animateColorAsState(
        targetValue = if (isCompleted) StatusGreen else GlassStroke,
        animationSpec = tween(durationMillis = 320),
        label = "achievementBorder"
    )

    // Праздник в момент получения: карточка коротко «вспыхивает»,
    // а из области награды разлетаются частицы. На первом показе
    // не срабатывает — сравниваем с предыдущим состоянием.
    val reduced = rememberReducedMotion()
    var wasReady by remember { mutableStateOf(isReadyToClaim) }
    val claimPulse = remember { Animatable(0f) }
    var burstTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(isReadyToClaim) {
        if (isReadyToClaim && !wasReady) {
            if (!reduced) {
                claimPulse.snapTo(0f)
                claimPulse.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
            }
            burstTrigger += 1
        }
        wasReady = isReadyToClaim
    }

    Box(modifier = modifier.fillMaxWidth()) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isLocked) Modifier.alpha(0.4f) else Modifier)
            .graphicsLayer {
                val p = claimPulse.value
                scaleX = 1f + p * 0.02f
                scaleY = 1f + p * 0.02f
            }
            .glassCard(),
        shape = GlassCardShape,
        colors = CardDefaults.cardColors(containerColor = GlassBackground),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!isLocked && condition.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = displayCondition,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = displayDescription,
                    color = TextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayReward,
                        color = if (isLocked) TextSecondary else AccentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isLocked && progress.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = progress,
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isLocked) {
                CloudGlyph(
                    type = CloudIconType.LOCK,
                    size = 24.dp,
                    tint = TextSecondary,
                    contentDescription = lockedDesc
                )
            } else if (isCompleted) {
                CloudGlyph(
                    type = CloudIconType.CHECK,
                    size = 24.dp,
                    tint = StatusGreen,
                    contentDescription = completedDesc
                )
            }
        }

        if (!isLocked && !isCompleted && progressTarget > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (progressCurrent.toFloat() / progressTarget).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = AccentColor,
                trackColor = GlassStroke
            )
        }

        if (isReadyToClaim && onClaimClick != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onClaimClick() },
                modifier = Modifier
                    .fillMaxWidth()
                    .accentButtonChrome()
                    .bounceClick(),
                shape = AccentButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = AccentOnColor
                )
            ) {
                Text(
                    text = stringResource(R.string.ach_claim_reward, reward),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

        // matchParentSize, а не fillMaxSize: внутри LazyColumn высота
        // не ограничена, и fillMaxSize сжал бы слой частиц до нуля.
        ParticleBurstOverlay(
            trigger = burstTrigger,
            modifier = Modifier.matchParentSize(),
            originX = 0.85f,
            originY = 0.35f
        )
    }
}
