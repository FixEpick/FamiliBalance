package com.example.familibalance.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.avatar.cardFrameSpec
import com.example.familibalance.ui.theme.heroGradientColors

/** Высота компактной карточки баланса без рамки (равна самому узкому окну). */
internal val CARD_COMPACT_HEIGHT = 131.dp

/** Пропорции мини-карточки в магазине: как у рамок (≈1.5:1). */
private const val MINI_CARD_ASPECT = 1.5f

/**
 * Раскладка «рамка → карточка в окне → декор поверх».
 *
 * Картинка рамки растягивается на всю доступную ширину (пропорции
 * сохраняются), а [card] получает модификатор ровно под прозрачное окно
 * рамки — с отступами по замерам из [cardFrameSpec]. [overlay] рисуется
 * поверх рамки и может выходить за её границы (маскот на карточке баланса).
 *
 * Для [AvatarFrameType.NONE] картинки нет: [card] занимает всю ширину
 * и рисует компактную карточку сам.
 */
@Composable
internal fun CardFrameBox(
    type: AvatarFrameType,
    modifier: Modifier = Modifier,
    /** Превью 400 px вместо полноразмерной рамки — для сетки магазина. */
    useThumbnail: Boolean = false,
    /**
     * Пропорции карточки без рамки. Если заданы, `NONE` рисуется тем же
     * размером, что и рамки (нужно для плиток магазина); по умолчанию —
     * компактная карточка высотой [CARD_COMPACT_HEIGHT].
     */
    noneAspectRatio: Float? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    card: @Composable (Modifier) -> Unit
) {
    val spec = type.cardFrameSpec()
    if (spec == null) {
        Box(modifier = modifier) {
            card(
                if (noneAspectRatio != null) {
                    Modifier.fillMaxWidth().aspectRatio(noneAspectRatio)
                } else {
                    Modifier.fillMaxWidth().height(CARD_COMPACT_HEIGHT)
                }
            )
            overlay()
        }
        return
    }
    BoxWithConstraints(modifier = modifier) {
        val frameWidth = maxWidth
        val frameHeight = frameWidth / spec.aspectRatio
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(frameHeight)
        ) {
            // Слой 1: сама рамка (прозрачное окно по центру, декор по краям).
            Image(
                painter = painterResource(if (useThumbnail) spec.thumbRes else spec.artworkRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            // Слой 2: карточка строго в окне рамки.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = frameWidth * spec.window.left,
                        top = frameHeight * spec.window.top,
                        end = frameWidth * spec.window.right,
                        bottom = frameHeight * spec.window.bottom
                    )
            ) {
                card(Modifier.fillMaxSize())
            }
            // Слой 3: декор поверх рамки (маскот).
            overlay()
        }
    }
}

/**
 * Мини-карточка баланса в рамке — превью для вкладки «Рамки» в магазине
 * и плиток сетки. Контент условный (полоски вместо текста): на 80–110 dp
 * подписи нечитаемы, а силуэт карточки в рамке узнаётся сразу.
 */
@Composable
internal fun MiniBalanceCard(
    type: AvatarFrameType,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val brush = Brush.linearGradient(
        colors = theme.heroGradientColors(),
        start = Offset.Zero,
        end = Offset.Infinite
    )
    CardFrameBox(
        type = type,
        modifier = modifier,
        useThumbnail = true,
        // «Без рамки» в плитке — такой же прямоугольник, как и рамки.
        noneAspectRatio = MINI_CARD_ASPECT
    ) { cardModifier ->
        Box(
            modifier = cardModifier
                .clip(RoundedCornerShape(percent = 22))
                .background(brush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // «БАЛАНС»
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.32f)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color.White.copy(alpha = 0.75f))
                )
                // «322 ₽»
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                )
                // Шкала XP
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color.White.copy(alpha = 0.35f))
                )
                // Кнопка «Забрать наличными»
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                )
            }
            // Маскот-силуэт справа — как на настоящей карточке.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .width(14.dp)
                    .fillMaxHeight(0.55f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }
    }
}
