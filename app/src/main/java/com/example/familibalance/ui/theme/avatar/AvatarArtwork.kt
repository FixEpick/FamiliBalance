package com.example.familibalance.ui.theme.avatar

import androidx.annotation.DrawableRes
import com.example.familibalance.R
import com.example.familibalance.ui.theme.CloudAvatarType

/**
 * Режим отрисовки персонажа-аватара.
 *
 * - [VECTOR] — старая «глиняная» отрисовка на Canvas (`ClayAvatarsCute`,
 *   `ClayAvatarsHeroes`, `ClayFace`, `ClayEffects`): файлы остались в проекте
 *   нетронутыми.
 * - [RASTER] — новые растровые аватары из `res/drawable-nodpi/avatar_*.webp`.
 */
enum class AvatarArtworkMode { VECTOR, RASTER }

/**
 * Единая точка переключения между старой и новой системой аватаров.
 *
 * Чтобы вернуть векторную отрисовку, достаточно поменять [mode]
 * на [AvatarArtworkMode.VECTOR]: ID персонажей, правила покупки и
 * разблокировки, рамки и обесцвечивание закрытых работают в обоих режимах
 * одинаково.
 */
object AvatarArtwork {
    /** Текущий способ отрисовки персонажей. */
    val mode: AvatarArtworkMode = AvatarArtworkMode.RASTER

    /** true — рисуем растром, false — старым вектором. */
    val usesRaster: Boolean get() = mode == AvatarArtworkMode.RASTER
}

/**
 * Растровый арт персонажа.
 *
 * ID не меняются: в профиле (в том числе в облаке) по-прежнему хранится
 * `CloudAvatarType.name` — «CAT», «PANDA» и т. д., поэтому уже сохранённые
 * профили и старые эмодзи-ID открываются без миграции.
 */
@DrawableRes
fun CloudAvatarType.artworkRes(): Int = when (this) {
    CloudAvatarType.CAT -> R.drawable.avatar_cat
    CloudAvatarType.PANDA -> R.drawable.avatar_panda
    CloudAvatarType.ALIEN -> R.drawable.avatar_alien
    CloudAvatarType.UNICORN -> R.drawable.avatar_unicorn
    CloudAvatarType.ROBOT -> R.drawable.avatar_robot
    CloudAvatarType.NINJA -> R.drawable.avatar_ninja
    CloudAvatarType.PIRATE -> R.drawable.avatar_pirate
    CloudAvatarType.ASTRONAUT -> R.drawable.avatar_astronaut
    CloudAvatarType.DRAGON -> R.drawable.avatar_dragon
}

/** Базовая доля высоты контейнера, которую занимает персонаж. */
const val DEFAULT_AVATAR_HEIGHT_FRACTION = 0.92f

/**
 * Предел ширины персонажа в контейнере: широкие фигуры (ниндзя, дракон)
 * упираются в него, чтобы не вылезать за границы карточки.
 */
const val MAX_AVATAR_WIDTH_FRACTION = 0.94f

/**
 * Индивидуальная подгонка растрового персонажа в квадратный контейнер.
 *
 * Картинки нарисованы «в один рост», но с разной шириной (пришелец — 0.60,
 * ниндзя — 1.01 от высоты), поэтому высоту каждому подбираем свою: широкие
 * персонажи чуть меньше, чтобы в сетке 3×3 у всех был одинаковый визуальный
 * вес. Пропорции при этом не искажаются — масштаб всегда равномерный.
 *
 * @param heightFraction доля высоты контейнера, которую занимает персонаж.
 * @param offsetX горизонтальный сдвиг центра (доля стороны контейнера) —
 *   для визуального, а не геометрического центрирования.
 * @param offsetY вертикальный сдвиг центра (доля стороны контейнера).
 */
data class RasterAvatarFit(
    val heightFraction: Float = DEFAULT_AVATAR_HEIGHT_FRACTION,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

/**
 * Коэффициенты подгонки для каждого персонажа (калибровка по скриншотам:
 * сетка магазина 3×3 и крупный маскот на главной).
 */
fun CloudAvatarType.rasterFit(): RasterAvatarFit = when (this) {
    // Узкие персонажи — самые высокие: так они не «теряются» рядом с широкими.
    CloudAvatarType.ALIEN -> RasterAvatarFit(heightFraction = 0.94f)
    CloudAvatarType.ASTRONAUT -> RasterAvatarFit(heightFraction = 0.93f)
    CloudAvatarType.CAT -> RasterAvatarFit(heightFraction = 0.92f)
    CloudAvatarType.PANDA -> RasterAvatarFit(heightFraction = 0.92f)
    CloudAvatarType.UNICORN -> RasterAvatarFit(heightFraction = 0.92f)
    CloudAvatarType.PIRATE -> RasterAvatarFit(heightFraction = 0.92f)
    CloudAvatarType.ROBOT -> RasterAvatarFit(heightFraction = 0.90f)
    // Широкие фигуры (крылья, меч, хвост) — чуть меньше по высоте,
    // чтобы их площадь совпадала с остальными.
    CloudAvatarType.NINJA -> RasterAvatarFit(heightFraction = 0.86f)
    CloudAvatarType.DRAGON -> RasterAvatarFit(heightFraction = 0.86f)
}
