package com.example.familibalance.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.AccentButtonShape
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.AuthErrorText
import com.example.familibalance.ui.theme.AuthHintText
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.accentButtonChrome
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.icons.ClayIcon

/**
 * Иконка замка слева от текста кнопки.
 * Плавно разворачивается вместе с отступом, когда форма не готова,
 * и так же плавно сворачивается, когда все обязательные поля валидны.
 */
@Composable
fun LockIconSlot(
    visible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 200, easing = FastOutSlowInEasing)) +
            expandHorizontally(tween(durationMillis = 200, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(durationMillis = 160, easing = FastOutSlowInEasing)) +
            shrinkHorizontally(tween(durationMillis = 160, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ClayIcon(
                type = CloudIconType.LOCK,
                size = 20.dp,
                baseColor = tint,
                contentDescription = stringResource(R.string.a11y_form_locked)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

/**
 * Акцентная кнопка отправки формы в диалогах и шторках.
 *
 * - [enabled] = false → кнопка приглушена и слева от текста показан замок
 *   (если [locked] = true).
 * - [isLoading] = true → вместо замка показывается спиннер, клик заблокирован.
 * - Градиентная подложка рисуется только у активной кнопки, чтобы
 *   недоступное действие не выглядело готовым к нажатию.
 */
@Composable
fun FormSubmitButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = true,
    isLoading: Boolean = false,
    height: Dp = 48.dp
) {
    val isActive = enabled && !isLoading
    Button(
        onClick = onClick,
        enabled = isActive,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(if (isActive) Modifier.accentButtonChrome() else Modifier)
            .bounceClick(),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = AccentOnColor,
            disabledContainerColor = GlassBackground,
            // Заблокированную кнопку раньше было почти не читать:
            // текст/замок сливались с фоном. Держим контраст
            // «требуется ввод» заметным, но без вида готового действия.
            disabledContentColor = TextPrimary.copy(alpha = 0.72f)
        ),
        shape = AccentButtonShape
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = AccentOnColor,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            LockIconSlot(
                visible = !enabled && locked,
                tint = TextPrimary.copy(alpha = 0.72f)
            )
        }
        Text(text = text, fontWeight = FontWeight.Bold)
    }
}

/**
 * Единое сообщение об ошибке под полем ввода.
 *
 * Крупнее (13 sp) и светлее (коралловый [AuthErrorText]) прежнего 11–12 sp
 * тёмно-красного: на тёмной панели формы он читался плохо. Слева — иконка
 * предупреждения, чтобы ошибка не сливалась с подсказкой под полем.
 */
@Composable
fun FieldErrorText(
    text: String?,
    modifier: Modifier = Modifier
) {
    if (text.isNullOrBlank()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top
    ) {
        GameIcon(
            icon = GameIconType.Warning,
            tint = AuthErrorText,
            size = 16.dp,
            modifier = Modifier.padding(top = 1.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = AuthErrorText,
            fontSize = 13.sp,
            lineHeight = 17.sp
        )
    }
}

/**
 * Единая подсказка под полем ввода (например, «Забыл PIN? …»).
 * Тот же размер и контраст, что у ошибки: подсказки больше не «тонут»
 * на тёмном фоне и не выглядят как случайный мелкий текст.
 */
@Composable
fun FieldHintText(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null
) {
    Text(
        text = text,
        color = AuthHintText,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        textAlign = textAlign,
        modifier = modifier
    )
}
