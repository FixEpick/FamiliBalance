package com.example.familibalance.ui.theme.avatar

import androidx.annotation.DrawableRes
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AvatarFrameType

/**
 * Прозрачное окно внутри картинки рамки: сюда вписывается карточка баланса.
 *
 * Доли от ширины/высоты изображения рамки, замерены по альфа-каналу
 * исходных PNG (заливка от центра). Например у `03_royal_crown`
 * окно начинается на 14.4 % ширины и 31.6 % высоты — сверху корона.
 */
data class CardFrameWindow(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    /** Доля справа от окна. */
    val right: Float get() = (1f - left - width).coerceAtLeast(0f)

    /** Доля снизу от окна. */
    val bottom: Float get() = (1f - top - height).coerceAtLeast(0f)
}

/**
 * Описание растровой рамки карточки баланса.
 *
 * @param aspectRatio ширина / высота картинки — по нему считается высота
 *   блока рамки при известной ширине.
 * @param window прозрачное окно, в которое кладётся карточка.
 * @param artworkRes полноразмерная рамка (WebP, ~1200×800).
 * @param thumbRes превью для сетки магазина (PNG, 400 px по ширине):
 *   восемь полноразмерных рамок в сетке — это ~34 МБ декодированных
 *   битмапов, превью в 9 раз легче.
 */
data class CardFrameSpec(
    val aspectRatio: Float,
    val window: CardFrameWindow,
    @DrawableRes val artworkRes: Int,
    @DrawableRes val thumbRes: Int
)

/**
 * Геометрия конкретной рамки. `null` — у `NONE` картинки нет,
 * карточка рисуется без обрамления.
 */
fun AvatarFrameType.cardFrameSpec(): CardFrameSpec? = when (this) {
    AvatarFrameType.NONE -> null
    AvatarFrameType.NEON_TECH -> CardFrameSpec(
        aspectRatio = 1.5496f,
        window = CardFrameWindow(left = 0.087f, top = 0.160f, width = 0.824f, height = 0.723f),
        artworkRes = R.drawable.frame_card_neon_tech,
        thumbRes = R.drawable.frame_card_neon_tech_thumb
    )
    AvatarFrameType.FIRE -> CardFrameSpec(
        aspectRatio = 1.5150f,
        window = CardFrameWindow(left = 0.087f, top = 0.254f, width = 0.836f, height = 0.608f),
        artworkRes = R.drawable.frame_card_fire,
        thumbRes = R.drawable.frame_card_fire_thumb
    )
    AvatarFrameType.ROYAL_CROWN -> CardFrameSpec(
        aspectRatio = 1.4767f,
        window = CardFrameWindow(left = 0.144f, top = 0.316f, width = 0.690f, height = 0.520f),
        artworkRes = R.drawable.frame_card_royal_crown,
        thumbRes = R.drawable.frame_card_royal_crown_thumb
    )
    AvatarFrameType.SPACE_GALAXY -> CardFrameSpec(
        aspectRatio = 1.5207f,
        window = CardFrameWindow(left = 0.142f, top = 0.208f, width = 0.733f, height = 0.655f),
        artworkRes = R.drawable.frame_card_space_galaxy,
        thumbRes = R.drawable.frame_card_space_galaxy_thumb
    )
    AvatarFrameType.NATURE_WOOD -> CardFrameSpec(
        aspectRatio = 1.5193f,
        window = CardFrameWindow(left = 0.118f, top = 0.214f, width = 0.764f, height = 0.606f),
        artworkRes = R.drawable.frame_card_nature_wood,
        thumbRes = R.drawable.frame_card_nature_wood_thumb
    )
    AvatarFrameType.ICE_CRYSTAL -> CardFrameSpec(
        aspectRatio = 1.4858f,
        window = CardFrameWindow(left = 0.128f, top = 0.237f, width = 0.744f, height = 0.626f),
        artworkRes = R.drawable.frame_card_ice_crystal,
        thumbRes = R.drawable.frame_card_ice_crystal_thumb
    )
    AvatarFrameType.PURPLE_WINGED -> CardFrameSpec(
        aspectRatio = 1.5169f,
        window = CardFrameWindow(left = 0.111f, top = 0.246f, width = 0.779f, height = 0.622f),
        artworkRes = R.drawable.frame_card_purple_winged,
        thumbRes = R.drawable.frame_card_purple_winged_thumb
    )
    AvatarFrameType.GREEN_VINES -> CardFrameSpec(
        aspectRatio = 1.4789f,
        window = CardFrameWindow(left = 0.096f, top = 0.184f, width = 0.794f, height = 0.649f),
        artworkRes = R.drawable.frame_card_green_vines,
        thumbRes = R.drawable.frame_card_green_vines_thumb
    )
}
