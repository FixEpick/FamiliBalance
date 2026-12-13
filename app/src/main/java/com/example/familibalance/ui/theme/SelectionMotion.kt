package com.example.familibalance.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.components.ClayCheckIcon
import com.example.familibalance.ui.theme.design.MotionTokens

/**
 * Микроанимации магазина стиля: «подскок» выбранной карточки и появление галочки.
 *
 * Отличие от [bounceClick]: тот реагирует на нажатие и сжимает элемент,
 * а этот показывает *состояние выбора* — выбранная карточка мягко
 * увеличивается и остаётся крупнее остальных.
 *
 * Пружины берутся из [MotionTokens]: овершут ограничен так, чтобы
 * подъём не выходил за 3 % сверх целевого масштаба — иначе сетка 3×3
 * начинает «дёргаться» на каждом выборе.
 */

/** Пружинный «подскок» выбранной карточки (scale 1.0 → [selectedScale]). */
@Composable
fun Modifier.selectionScale(
    isSelected: Boolean,
    selectedScale: Float = MotionTokens.SELECTED_SCALE
): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) selectedScale else 1f,
        animationSpec = MotionTokens.SELECT.asSpec(),
        label = "selectionScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Кружок с галочкой «выбрано».
 *
 * Вместо `if (isSelected)` (скачок) масштаб и прозрачность анимируются:
 * галочка «выпрыгивает» на пружине при выборе и так же плавно уходит.
 * Место в layout занято всегда, поэтому сетка не дёргается.
 *
 * Галочка нарисована вектором, а не символом «✓»: размер текстового
 * символа зависит от системного шрифта и базовой линии, из-за чего
 * на разных устройствах она выглядела по-разному.
 */
@Composable
fun SelectionCheckBadge(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    color: Color = StatusGreen,
    checkSize: Dp = 11.dp
) {
    val progress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = MotionTokens.BADGE.asSpec(),
        label = "selectionCheck"
    )
    Box(
        modifier = modifier
            .size(size)
            // Галочка декоративная: состояние выбора озвучивает сама карточка,
            // а «✓» в дереве доступности только мешал бы навигации TalkBack.
            .clearAndSetSemantics {}
            .graphicsLayer {
                scaleX = progress
                scaleY = progress
                alpha = progress.coerceIn(0f, 1f)
            }
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        ClayCheckIcon(size = checkSize, tint = Color.White)
    }
}
