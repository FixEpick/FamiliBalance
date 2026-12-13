package com.example.familibalance.ui.theme

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Мягкое аппаратное свечение вокруг элемента.
 *
 * На API 28+ используется цветная тень (`shadow` с ambient/spot цветом) —
 * это дешевле, чем blur-слои. Но на API 24–27 цветные тени система
 * игнорирует: тень рисуется чёрной, и все «неоновые» ореолы просто
 * пропадали. Поэтому там свечение рисуется вручную — несколькими
 * расширяющимися обводками контура с падающей прозрачностью.
 */
fun Modifier.softGlow(
    color: Color,
    shape: Shape = RoundedCornerShape(24.dp),
    radius: Dp = 18.dp,
    alpha: Float = 0.35f
): Modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
    shadow(
        elevation = radius,
        shape = shape,
        ambientColor = color.copy(alpha = alpha),
        spotColor = color.copy(alpha = alpha)
    )
} else {
    drawBehind {
        drawGlowOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            color = color,
            radiusPx = radius.toPx(),
            alpha = alpha
        )
    }
}

/** Сколько колец рисует «мягкое» свечение: 5 хватает, чтобы не было полос. */
private const val GLOW_STEPS = 5

/**
 * Приближение размытой тени: несколько расширяющихся обводок контура.
 * Чем дальше кольцо — тем шире штрих и ниже прозрачность.
 */
private fun DrawScope.drawGlowOutline(
    outline: Outline,
    color: Color,
    radiusPx: Float,
    alpha: Float
) {
    val path = when (outline) {
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        is Outline.Generic -> outline.path
    }
    for (step in 1..GLOW_STEPS) {
        val width = radiusPx * step / GLOW_STEPS
        val ringAlpha = alpha * (1f - step.toFloat() / (GLOW_STEPS + 1)) * 0.35f
        drawPath(
            path = path,
            color = color.copy(alpha = ringAlpha),
            style = Stroke(width = width)
        )
    }
}

/**
 * Тонкая «стеклянная» грань: светлый блик сверху и цветной акцент снизу.
 */
fun Modifier.glassEdge(
    color: Color,
    shape: Shape = RoundedCornerShape(24.dp)
): Modifier = border(
    width = 1.dp,
    brush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.30f),
            color.copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.12f)
        )
    ),
    shape = shape
)
