package com.example.familibalance.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.ThemePatternStrip
import com.example.familibalance.ui.theme.design.GlowTokens
import com.example.familibalance.ui.theme.design.MotionTokens
import com.example.familibalance.ui.theme.design.motionTween
import com.example.familibalance.ui.theme.glassEdge
import com.example.familibalance.ui.theme.softGlow
import com.example.familibalance.util.rewardCurrencySymbol

/**
 * Крупная «живая» сцена темы: заголовок с контрастным текстом,
 * мини-карточка баланса, акцентная кнопка и палитра.
 * Цвета плавно перетекают при предпросмотре другой темы.
 */
@Composable
fun ThemeLivePreview(
    theme: AppThemeConfig,
    isPreview: Boolean,
    /** Реальный баланс ребёнка (null — превью без данных: показываем демо-значение). */
    balance: Int? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val background by animateColorAsState(
        targetValue = theme.background,
        animationSpec = motionTween(MotionTokens.THEME_COLOR_MS),
        label = "previewBackground"
    )
    val backgroundEnd by animateColorAsState(
        targetValue = theme.backgroundGradientEnd,
        animationSpec = motionTween(MotionTokens.THEME_COLOR_MS),
        label = "previewBackgroundEnd"
    )
    val cardBackground by animateColorAsState(
        targetValue = theme.cardBackground,
        animationSpec = motionTween(MotionTokens.THEME_COLOR_MS),
        label = "previewCardBackground"
    )
    val accent by animateColorAsState(
        targetValue = theme.accent,
        // Акцент доезжает быстрее фона: иначе кнопка и иконки «отстают».
        animationSpec = motionTween(MotionTokens.THEME_ACCENT_MS),
        label = "previewAccent"
    )
    val currency = rewardCurrencySymbol()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .softGlow(accent, shape = shape, radius = 16.dp, alpha = 0.30f)
            .clip(shape)
            .background(Brush.linearGradient(listOf(background, backgroundEnd)))
            .glassEdge(theme.cardBorder, shape)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Aa",
                color = theme.primaryText,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.theme_preview_live_title),
                    color = theme.primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.theme_preview_live_subtitle),
                    color = theme.secondaryText,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isPreview) {
                // Мягкая плашка вместо сплошной заливки: на светлых
                // темах «Облачный день» и «Бабл-гам» плотный чип
                // съедал картинку превью.
                Text(
                    text = stringResource(R.string.theme_preview_badge),
                    color = accent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlowTokens.BADGE_RADIUS))
                        .background(accent.copy(alpha = GlowTokens.CHIP_FILL_ALPHA))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBackground)
                    .border(1.dp, theme.cardBorder, RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.child_balance),
                        color = theme.secondaryText,
                        fontSize = 9.sp
                    )
                    Text(
                        // С реальным балансом плашка не нужна: в превью те же
                        // цифры, что на главной. Демо-значение помечаем явно.
                        text = if (balance == null) {
                            stringResource(R.string.theme_demo_balance_sample)
                        } else {
                            stringResource(R.string.theme_preview_real_balance)
                        },
                        color = accent,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${balance ?: 120} $currency",
                    color = theme.primaryText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(theme.primaryText.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.home_task_claim),
                        color = theme.onAccentText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Aa",
                    color = theme.primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Aa",
                    color = theme.secondaryText,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaletteDot(background)
            PaletteDot(cardBackground)
            PaletteDot(accent)
            PaletteDot(theme.primaryText)
        }

        Spacer(modifier = Modifier.height(8.dp))
        // «Лупа» паттерна: видно фактуру темы, а не только палитру.
        ThemePatternStrip(
            pattern = theme.pattern,
            accent = accent,
            background = backgroundEnd,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Компактное превью для карточки темы: фон, мини-карточка,
 * акцентная кнопка и палитра. Читается даже на 70 dp.
 */
@Composable
fun ThemeMiniPreview(
    theme: AppThemeConfig,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(theme.background, theme.backgroundGradientEnd)))
            .alpha(if (isUnlocked) 1f else 0.55f)
            .padding(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Aa",
                color = theme.primaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(theme.accent)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(theme.cardBackground)
                    .border(0.5.dp, theme.cardBorder, RoundedCornerShape(5.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(theme.primaryText.copy(alpha = 0.75f))
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(theme.accent)
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(theme.accent),
                contentAlignment = Alignment.Center
            ) {
                // Вектор вместо символа «✓»: размер не зависит
                // от системного шрифта и базовой линии.
                ClayCheckIcon(size = 10.dp, tint = theme.onAccentText)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MiniDot(theme.accent)
            MiniDot(theme.cardBackground)
            MiniDot(theme.primaryText)
            MiniDot(theme.secondaryText)
        }
    }
}

@Composable
private fun PaletteDot(color: Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
    )
}

@Composable
private fun MiniDot(color: Color) {
    Box(
        modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(color)
    )
}
