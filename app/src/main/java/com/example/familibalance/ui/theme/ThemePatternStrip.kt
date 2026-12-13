package com.example.familibalance.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Полоса-«лупа» фонового паттерна темы.
 *
 * Переключение темы не должно ограничиваться цветом кнопки: фактура фона
 * (звёзды, неоновая сетка, чешуя дракона) — самая заметная часть
 * атмосферы после акцента. Здесь она показана «под увеличением»,
 * тем же алгоритмом, что и настоящий фон ([drawThemePattern]), поэтому
 * превью не врёт.
 */
@Composable
internal fun ThemePatternStrip(
    pattern: BackgroundPattern,
    accent: Color,
    background: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
    ) {
        drawThemePattern(pattern, accent.copy(alpha = 0.45f))
    }
}
