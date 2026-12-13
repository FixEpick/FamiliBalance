package com.example.familibalance.ui.theme.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Единый источник правды для «глиняного» света, материалов и геометрии.
 *
 * Зачем: раньше свет, блики и tени были зашиты числами в `ClayAvatar3D`,
 * в каждом персонаже и в карточках магазина. Из-за этого правка одного
 * параметра (например, силы AO) требовала обойти десяток файлов, а
 * проверять инвариант «свет всегда сверху-слева» приходилось глазами.
 *
 * Здесь только чистые значения (Float/Color/Dp), без Android-рантайма,
 * поэтому все правила покрываются обычными JVM-тестами
 * (см. `ClayDesignTokensTest`).
 */
object ClayLighting {

    /** Свет всегда сверху-слева: азимут 135°, наклон к зрителю ~55°. */
    const val AZIMUTH_DEGREES = 135f

    /** Смещение центра света относительно центра формы (доля радиуса). */
    const val BIAS_X = 0.34f
    const val BIAS_Y = 0.38f

    /** Радиус радиального градиента в долях радиуса формы. */
    const val GRADIENT_RADIUS_FACTOR = 1.7f

    /** Профиль глины: светлое пятно → ровная середина → плавная тень. */
    val GRADIENT_STOPS = floatArrayOf(0f, 0.38f, 0.80f, 1f)

    /** Насыщенность «терминатора» — мягкой тени снизу-справа. */
    const val TERMINATOR_ALPHA = 0.42f

    /** Верхне-левый блик по контуру (rim key). */
    const val RIM_KEY_START_ANGLE = 104f
    const val RIM_KEY_SWEEP_ANGLE = 170f
    const val RIM_KEY_ALPHA = 0.28f

    /** Добавка к rim на мелких размерах: объём иначе «схлопывается». */
    const val RIM_KEY_ALPHA_TINY_BOOST = 0.20f

    /** Толщина rim в долях радиуса формы. */
    const val RIM_KEY_WIDTH_FACTOR = 0.13f

    /**
     * Цветной отсвет темы на правом краю — отделяет силуэт от тёмного фона
     * без тяжёлых blur-слоёв. Единственный источник «неона» у маскота.
     */
    const val RIM_ACCENT_START_ANGLE = -20f
    const val RIM_ACCENT_SWEEP_ANGLE = 90f
    const val RIM_ACCENT_ALPHA = 0.18f
    const val RIM_ACCENT_WIDTH = 2.0f

    /** Контактное затенение (ambient occlusion) на стыках деталей. */
    const val AO_ALPHA = 0.22f

    /** Радиус AO в долях радиуса меньшего из соприкасающихся элементов. */
    const val AO_RADIUS_FACTOR = 0.55f

    /** Смещение AO от источника света — тень «сползает» вниз-вправо. */
    const val AO_OFFSET_FACTOR = 0.25f

    /** Максимальный размер глянцевого блика (доля радиуса формы). */
    const val GLOSS_MAX_SIZE_FACTOR = 0.34f
}

/** Пара «блик/тень» для одного материала глины. */
data class ClayMaterialSpec(
    val lightAmount: Float,
    val darkAmount: Float
) {
    /**
     * Глина, а не пластик: тень всегда не слабее блика.
     * Исключение — металл, у которого блик жёстче тени.
     */
    val isClay: Boolean get() = darkAmount >= lightAmount
}

/** Материалы поверхностей: одни и те же для всех 9 персонажей. */
object ClayMaterials {

    /** Базовый мех / ткань / кожа: Котик, Пришелец, Ниндзя, Пират, Дракончик. */
    val BASE = ClayMaterialSpec(lightAmount = 0.34f, darkAmount = 0.40f)

    /** Светлая шерсть и скафандр: Панда, Космонавт — избегаем «пересвета». */
    val LIGHT = ClayMaterialSpec(lightAmount = 0.06f, darkAmount = 0.28f)

    /** Металл корпуса робота: жёсткий узкий блик. */
    val METAL = ClayMaterialSpec(lightAmount = 0.40f, darkAmount = 0.36f)

    /** Золото: рог Единорога, рога и шипы Дракончика. */
    val GOLD = ClayMaterialSpec(lightAmount = 0.42f, darkAmount = 0.26f)
}

/** Толщины линий и пороги детализации. */
object ClayGeometry {

    /** Базовый внешний контур персонажа. */
    const val OUTLINE_STROKE = 1.8f

    /** Штрихи лица — половина контура. */
    const val THIN_FACE = 0.9f

    /** Тоньше этого на малом размере рисовать нельзя — получается «грязь». */
    const val MIN_STROKE = 0.3f

    /** Зазор между нижним краем головы и краем облака-подложки (юниты 100×100). */
    const val HEAD_CLOUD_GAP = 6f

    /** Границы детализации: до 30 dp — простые формы, с 76 dp — все штрихи. */
    const val DETAIL_MIN_DP = 30f
    const val DETAIL_RANGE_DP = 46f
}

/**
 * Лимиты свечения и радиусы поверхностей.
 *
 * Правило «один glow на карточку» — не вкусовщина: несколько светящихся
 * карточек в одном ряду сетки 3×3 дают «ёлочную гирлянду», а на глубоком
 * синем фоне ещё и цветные ореолы вокруг мелкого текста.
 */
object GlowTokens {

    /** Максимальная непрозрачность свечения. */
    const val MAX_ALPHA = 0.42f

    /** Максимальный радиус мягкого свечения карточки. */
    val MAX_RADIUS: Dp = 12.dp

    /** Радиус скругления карточек сетки магазина. */
    val CARD_RADIUS: Dp = 16.dp

    /** Радиус маленьких плашек (бейджи, чипы «Предпросмотр»). */
    val BADGE_RADIUS: Dp = 6.dp

    /** Мягкая подложка акцентного чипа: заливка вместо «неоновой» обводки. */
    const val CHIP_FILL_ALPHA = 0.14f
}

/**
 * Затемнение фона в модальных окнах и шторках.
 *
 * Чистый чёрный на тёмно-синей теме выглядит как «провал» и убивает
 * глубину палитры, поэтому затемняем оттенком фона темы.
 */
object ScrimTokens {

    /** Базовый оттенок затемнения (совпадает с фоном «Космического синего»). */
    val BASE = Color(0xFF0B0F19)

    /** Плотность затемнения. */
    const val ALPHA = 0.62f

    /** Готовый цвет скрима для `scrimColor` / `background`. */
    val color: Color get() = BASE.copy(alpha = ALPHA)
}
