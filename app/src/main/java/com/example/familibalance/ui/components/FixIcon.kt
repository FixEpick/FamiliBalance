package com.example.familibalance.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.CloudIconType

/**
 * Растровые иллюстративные иконки приложения.
 *
 * Два набора:
 *  - `fix_all_icons_complete` — 24 цветные иконки (стеклянный glassmorphism);
 *  - `fix_missing_icons` — 11 цветных иконок + 9 белых моно-силуэтов.
 *
 * Ресурсы лежат в `res/drawable-xxxhdpi/ic_*.png` (256×256). Это
 * единственный размер: он покрывает и 10 dp в бейджах, и 54 dp на экране
 * камеры, при этом на всех плотностях идёт только даунскейл — иконки
 * остаются чёткими.
 *
 * Цветные иконки **не перекрашиваются** под тему: у них собственные
 * градиенты, тень и контур стеклянной грани, рассчитанные на светлый и
 * тёмный фон одновременно. Там, где нужно приглушить иконку, используется
 * `alpha`.
 *
 * Для 9 монохромных иконок (`monoRes != null`) доступно безопасное
 * тонирование через [FixIcon] с параметром `tint`: рисуется белый силуэт
 * с `ColorFilter.tint(цвет)`. Это ровно те иконки, которые в UI обязаны
 * совпадать по цвету с текстом рядом (галочка, замок, звезда, монета…).
 */
enum class FixIconType(
    @DrawableRes val res: Int,
    /** Белый моно-силуэт для тонирования; `null` — иконка не тонируется. */
    @DrawableRes val monoRes: Int? = null,
) {
    // 01_navigation — нижнее меню
    TAB_HOME(R.drawable.ic_tab_home),
    TAB_TASKS(R.drawable.ic_tab_tasks),
    TAB_ACHIEVEMENTS(R.drawable.ic_tab_achievements),
    TAB_HISTORY(R.drawable.ic_tab_history),

    // 02_main_cards — карточки главного экрана и кнопки шапки
    DREAM_GOAL(R.drawable.ic_dream_goal),
    SCREEN_TIME(R.drawable.ic_screen_time),
    STYLE_THEMES(R.drawable.ic_style_themes),
    HONEST_CONFESSION(R.drawable.ic_honest_confession),
    COUPONS(R.drawable.ic_coupons),
    SETTINGS(R.drawable.ic_settings),
    INFO_RULES(R.drawable.ic_info_rules),

    // 03_tasks_and_rates — задания и строки вкладки «Тарифы и награды»
    TASK_WARDROBE(R.drawable.ic_task_wardrobe),
    TASK_BEDROOM(R.drawable.ic_task_bedroom),
    TASK_DIARY(R.drawable.ic_task_diary),
    RATE_XP_BOLT(R.drawable.ic_rate_xp_bolt),
    RATE_STREAK_FIRE(R.drawable.ic_rate_streak_fire),
    RATE_PERFECT_DAY(R.drawable.ic_rate_perfect_day),
    RATE_BONUS_CHEST(R.drawable.ic_rate_bonus_chest),
    RATE_LEVEL_UP(R.drawable.ic_rate_level_up),
    RATE_MULTIPLIER(R.drawable.ic_rate_multiplier),
    PENALTY_WARNING(R.drawable.ic_penalty_warning),
    PENALTY_PARENT_LOCK(R.drawable.ic_penalty_parent_lock),
    CATEGORY_AVATARS(R.drawable.ic_category_avatars),
    CATEGORY_CARD_FRAMES(R.drawable.ic_category_card_frames),

    // fix_missing_icons — общие служебные глифы (были векторными)
    COIN(R.drawable.ic_coin, R.drawable.ic_coin_mono),
    STAR(R.drawable.ic_star, R.drawable.ic_star_mono),
    TROPHY(R.drawable.ic_trophy, R.drawable.ic_trophy_mono),
    CAMERA(R.drawable.ic_camera, R.drawable.ic_camera_mono),
    EYE(R.drawable.ic_eye),
    PENCIL(R.drawable.ic_pencil, R.drawable.ic_pencil_mono),
    TRASH(R.drawable.ic_trash, R.drawable.ic_trash_mono),
    CHECK(R.drawable.ic_check, R.drawable.ic_check_mono),
    CROSS(R.drawable.ic_cross, R.drawable.ic_cross_mono),
    LOCK(R.drawable.ic_lock, R.drawable.ic_lock_mono),
    BANK(R.drawable.ic_bank)
}

/**
 * Иконка набора.
 *
 * [alpha] — способ «приглушить» иконку: перекраска цветных PNG (`tint`)
 * умышленно не поддерживается, чтобы не ломать градиенты.
 * [tint] — работает только для моно-версий ([FixIconType.monoRes]):
 * белый силуэт перекрашивается через [ColorFilter.tint]; для цветных
 * иконок параметр игнорируется.
 */
@Composable
fun FixIcon(
    type: FixIconType,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    alpha: Float = 1f,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val monoRes = type.monoRes
    // Тонируем только белые силуэты: у цветных градиентной иконки
    // ColorFilter убил бы весь объём.
    val useTint = (tint != Color.Unspecified) && (monoRes != null)
    Image(
        painter = painterResource(if (useTint) monoRes else type.res),
        contentDescription = contentDescription,
        modifier = modifier
            .size(size)
            .then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier),
        contentScale = ContentScale.Fit,
        colorFilter = if (useTint) ColorFilter.tint(tint) else null
    )
}

/**
 * Соответствие «глиняного» типа растровой иконке.
 *
 * Нужно там, где тип иконки приходит из модели (`TodayTaskItem.icon`,
 * `TaskCard(icon = ...)`, `EmptyState(icon = ...)`, `IconBadge(icon = ...)`,
 * частицы онбординга) — чтобы не менять тип поля по всему проекту.
 *
 * `null` остаётся только для `CELEBRATION`: конфетти-хлопушки в наборе нет.
 */
fun fixIconFor(type: CloudIconType): FixIconType? = when (type) {
    CloudIconType.HOME -> FixIconType.TAB_HOME
    CloudIconType.TASKS -> FixIconType.TAB_TASKS
    CloudIconType.ACHIEVEMENTS -> FixIconType.TAB_ACHIEVEMENTS
    CloudIconType.HISTORY -> FixIconType.TAB_HISTORY
    CloudIconType.GOAL -> FixIconType.DREAM_GOAL
    CloudIconType.SCREEN_TIME -> FixIconType.SCREEN_TIME
    CloudIconType.STREAK -> FixIconType.RATE_STREAK_FIRE
    CloudIconType.SHOP_THEMES -> FixIconType.STYLE_THEMES
    CloudIconType.SETTINGS -> FixIconType.SETTINGS
    CloudIconType.HONEST_CAT -> FixIconType.HONEST_CONFESSION
    CloudIconType.CLOSET -> FixIconType.TASK_WARDROBE
    CloudIconType.ROOM -> FixIconType.TASK_BEDROOM
    CloudIconType.DIARY -> FixIconType.TASK_DIARY
    CloudIconType.GIFT -> FixIconType.COUPONS
    CloudIconType.INFO -> FixIconType.INFO_RULES
    CloudIconType.COIN -> FixIconType.COIN
    CloudIconType.STAR -> FixIconType.STAR
    CloudIconType.TROPHY -> FixIconType.TROPHY
    CloudIconType.CAMERA -> FixIconType.CAMERA
    CloudIconType.EYE -> FixIconType.EYE
    CloudIconType.PENCIL -> FixIconType.PENCIL
    CloudIconType.TRASH -> FixIconType.TRASH
    CloudIconType.LOCK -> FixIconType.LOCK
    CloudIconType.CHECK -> FixIconType.CHECK
    CloudIconType.CROSS -> FixIconType.CROSS
    CloudIconType.BANK -> FixIconType.BANK
    CloudIconType.CELEBRATION -> null
}
