package com.example.familibalance.ui.auth

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.components.ClayCheckIcon
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.design.MotionTokens
import com.example.familibalance.ui.theme.rememberReducedMotion
import kotlin.math.roundToInt

private val TabTrackBg = Color(0xFF1E293B)
private val TabTrackBorder = Color(0xFF334155)
private val TabAccent = Color(0xFFA3E635)
private val TabInactive = Color(0xFF94A3B8)

/** Высота переключателя «Вход / Регистрация» вместе с рамкой. */
private val AUTH_TABS_HEIGHT = 46.dp

/**
 * Переключатель «Вход / Регистрация» с переезжающей «пилюлей».
 *
 * Раньше активный таб просто перекрашивался — глаз не понимал, что
 * произошло переключение. Теперь подложка физически переезжает на новую
 * позицию, поэтому смена режима читается как единое движение.
 */
@Composable
fun AuthTabs(
    isRegisterMode: Boolean,
    onModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackShape = RoundedCornerShape(12.dp)
    val pillShape = RoundedCornerShape(9.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(AUTH_TABS_HEIGHT)
            .clip(trackShape)
            .background(TabTrackBg)
            .border(1.dp, TabTrackBorder, trackShape)
            .padding(3.dp)
    ) {
        val tabWidth: Dp = maxWidth / 2
        val pillX by animateDpAsState(
            targetValue = if (isRegisterMode) tabWidth else 0.dp,
            animationSpec = MotionTokens.SELECT.asSpec(),
            label = "authTabPill"
        )

        Box(
            modifier = Modifier
                // Смещение — в Layout-фазе: анимация не пересобирает композицию.
                .offset { IntOffset(pillX.roundToPx(), 0) }
                .width(tabWidth)
                .fillMaxHeight()
                .clip(pillShape)
                .background(TabAccent.copy(alpha = 0.16f))
                .border(1.dp, TabAccent, pillShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            AuthTabItem(
                titleRes = R.string.parent_login,
                icon = GameIconType.Lock,
                selected = !isRegisterMode,
                onClick = { onModeChange(false) },
                modifier = Modifier.weight(1f)
            )
            AuthTabItem(
                titleRes = R.string.parent_register,
                icon = GameIconType.Rocket,
                selected = isRegisterMode,
                onClick = { onModeChange(true) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AuthTabItem(
    @StringRes titleRes: Int,
    icon: GameIconType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (selected) TabAccent else TabInactive,
        animationSpec = tween(200),
        label = "authTabTint"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameIcon(icon = icon, tint = tint, size = 16.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(titleRes),
                color = tint,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

/**
 * «Отказ» формы: панель коротко дёргается по горизонтали.
 *
 * Триггер — любое новое значение ошибки (например, текст серверной ошибки).
 * При повторной такой же ошибке значение не меняется, поэтому панель
 * не трясётся без причины: сбрасывайте состояние ошибки в null перед
 * повторной попыткой.
 */
@Composable
fun Modifier.shakeOn(
    trigger: Any?,
    amplitude: Float = MotionTokens.SHAKE_DP,
    enabled: Boolean = true
): Modifier {
    val reduced = rememberReducedMotion()
    val offsetX = remember { Animatable(0f) }
    val density = LocalDensity.current

    LaunchedEffect(trigger, enabled, reduced) {
        if (trigger == null || !enabled || reduced) return@LaunchedEffect
        val peak = with(density) { amplitude.dp.toPx() }
        offsetX.snapTo(0f)
        // Затухающая амплитуда — движение «рессоры», а не равномерное качание.
        listOf(1f, -0.8f, 0.55f, -0.3f, 0f).forEach { factor ->
            offsetX.animateTo(
                targetValue = factor * peak,
                animationSpec = tween(
                    durationMillis = MotionTokens.SHAKE_MS / 5,
                    easing = LinearEasing
                )
            )
        }
    }

    return this.offset { IntOffset(offsetX.value.roundToInt(), 0) }
}

/**
 * Подсветка поля в фокусе: мягкое свечение и лёгкий подъём над панелью.
 * Помогает понять, в какое поле сейчас попадает ввод, особенно на тёмном фоне.
 */
@Composable
fun Modifier.fieldFocusLift(
    shape: Shape,
    glowColor: Color,
    enabled: Boolean = true
): Modifier {
    val reduced = rememberReducedMotion()
    var focused by remember { mutableStateOf(false) }

    val lift by animateDpAsState(
        targetValue = if (focused && enabled && !reduced) 10.dp else 0.dp,
        animationSpec = tween(200),
        label = "fieldLift"
    )
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled && !reduced) 1.01f else 1f,
        animationSpec = tween(200),
        label = "fieldScale"
    )

    return this
        .onFocusChanged { focused = it.isFocused }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            cameraDistance = 12f * density
        }
        .shadow(elevation = lift, shape = shape, ambientColor = glowColor, spotColor = glowColor)
}

/**
 * Помечает поле «тронутым» только при потере фокуса (onBlur).
 *
 * Раньше формы взводили флаг прямо в `onValueChange` — ошибка под полем
 * загоралась на первом же введённом символе и даже при программной
 * очистке поля. Теперь ошибка появляется, когда пользователь закончил
 * ввод или ушёл с поля.
 */
@Composable
fun Modifier.onFieldBlur(onBlur: () -> Unit): Modifier {
    val callback by rememberUpdatedState(onBlur)
    var wasFocused by remember { mutableStateOf(false) }
    return this.onFocusChanged { state ->
        if (wasFocused && !state.isFocused) callback()
        wasFocused = state.isFocused
    }
}

/**
 * Короткое празднование успешного входа.
 *
 * Раньше после нажатия «Войти» пользователь мгновенно оказывался на главном
 * экране — без подтверждения, что вход действительно прошёл. Оверлей
 * показывает галочку и расходящиеся кольца, затем экран уходит дальше.
 */
@Composable
fun LoginSuccessOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = TabAccent,
    onAccentText: Color = Color(0xFF0F172A)
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) },
        contentAlignment = Alignment.Center
    ) {
        // Затемнение: акцент только на галочке.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF020617).copy(alpha = 0.82f))
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            repeat(2) { index ->
                val local = ((p - index * 0.16f) / 0.84f).coerceIn(0f, 1f)
                if (local > 0f) {
                    drawCircle(
                        color = accent.copy(alpha = (1f - local) * 0.45f),
                        radius = size.minDimension * (0.06f + local * 0.40f),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(96.dp)
                .graphicsLayer {
                    val p = progress.value
                    scaleX = p
                    scaleY = p
                }
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            ClayCheckIcon(size = 48.dp, tint = onAccentText, strokeWidth = 5.dp)
        }
    }
}
