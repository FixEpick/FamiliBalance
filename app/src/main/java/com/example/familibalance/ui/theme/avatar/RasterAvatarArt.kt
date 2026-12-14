package com.example.familibalance.ui.theme.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudAvatarType

/**
 * Радиус кольца рамки в растровом режиме (система координат 100×100).
 * Кольцо рисуется под персонажем — как аура вокруг фигуры, поэтому
 * не перекрывает лицо и детали.
 */
internal const val RASTER_FRAME_RADIUS = 43f

/** Центр кольца рамки в растровом режиме — ровно центр контейнера. */
internal val RASTER_FRAME_CENTER = Offset(50f, 50f)

/**
 * Замена мимики для растровых аватаров.
 *
 * У картинки нет вариантов лица (в векторном режиме `HAPPY`/`EXCITED` меняли
 * глаза и улыбку), поэтому настроение передаём пластикой: довольный персонаж
 * чуть приподнимается и наклоняется в одну сторону, восторженный — сильнее.
 * `NEUTRAL` и `LOCKED` остаются строго без изменений.
 */
internal data class RasterAvatarEmotion(val scale: Float, val tiltDegrees: Float) {
    companion object {
        fun of(expression: ClayAvatarExpression): RasterAvatarEmotion = when (expression) {
            ClayAvatarExpression.HAPPY -> RasterAvatarEmotion(scale = 1.04f, tiltDegrees = -2f)
            ClayAvatarExpression.EXCITED -> RasterAvatarEmotion(scale = 1.07f, tiltDegrees = 2.5f)
            ClayAvatarExpression.NEUTRAL,
            ClayAvatarExpression.LOCKED -> RasterAvatarEmotion(scale = 1f, tiltDegrees = 0f)
        }
    }
}

/**
 * Растровый персонаж в квадратном контейнере [side].
 *
 * Порядок слоёв: рамка (под фигурой, как аура) → персонаж. Облако-подложка,
 * ореол и мини-облачка векторного режима не рисуются: у новых картинок
 * прозрачный фон и собственная композиция.
 *
 * Пропорции не искажаются: `ContentScale.Fit` вписывает картинку в область,
 * у которой высота равна [RasterAvatarFit.heightFraction], а ширина ограничена
 * [MAX_AVATAR_WIDTH_FRACTION] — так широкие персонажи (ниндзя, дракон) не
 * вылезают за карточку и не перевешивают остальных в сетке 3×3.
 * Закрытый аватар обесцвечивается тем же [clayMuted], что и в векторном режиме.
 */
@Composable
internal fun RasterAvatarArt(
    type: CloudAvatarType,
    expression: ClayAvatarExpression,
    frameType: AvatarFrameType,
    framePulse: Float,
    frameSpin: Float,
    side: Dp,
    modifier: Modifier = Modifier
) {
    val (heightFraction, offsetX, offsetY) = type.rasterFit()
    val emotion = RasterAvatarEmotion.of(expression)
    // Отступы задают «сцену» персонажа внутри квадрата: по вертикали —
    // доля высоты, по горизонтали — предел ширины.
    val horizontalPadding = side * ((1f - MAX_AVATAR_WIDTH_FRACTION) / 2f)
    val verticalPadding = side * ((1f - heightFraction) / 2f)

    Box(
        modifier = modifier
            .size(side)
            .clayMuted(expression == ClayAvatarExpression.LOCKED),
        contentAlignment = Alignment.Center
    ) {
        // Слой 1: рамка под персонажем (не перекрывает фигуру).
        if (frameType != AvatarFrameType.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val unit = size.width / 100f
                withTransform({ scale(unit, unit, Offset.Zero) }) {
                    drawAvatarFrame(
                        type = frameType,
                        pulse = framePulse,
                        spin = frameSpin,
                        center = RASTER_FRAME_CENTER,
                        ringRadius = RASTER_FRAME_RADIUS
                    )
                }
            }
        }

        // Слой 2: сам персонаж. Пропорции сохраняет ContentScale.Fit.
        Image(
            painter = painterResource(type.artworkRes()),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                .offset(x = side * offsetX, y = side * offsetY)
                .graphicsLayer {
                    scaleX = emotion.scale
                    scaleY = emotion.scale
                    rotationZ = emotion.tiltDegrees
                }
        )
    }
}
