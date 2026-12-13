package com.example.familibalance.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Мягкое аппаратное свечение вокруг элемента.
 * Использует `shadow` с ambient/spot-цветом — дешевле, чем blur-слои.
 */
fun Modifier.softGlow(
    color: Color,
    shape: Shape = RoundedCornerShape(24.dp),
    radius: Dp = 18.dp,
    alpha: Float = 0.35f
): Modifier = shadow(
    elevation = radius,
    shape = shape,
    ambientColor = color.copy(alpha = alpha),
    spotColor = color.copy(alpha = alpha)
)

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
