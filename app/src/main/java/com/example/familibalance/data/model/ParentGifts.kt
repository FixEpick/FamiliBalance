package com.example.familibalance.data.model

import androidx.annotation.StringRes
import com.example.familibalance.R

/**
 * Каталог купонов, которые ребёнок покупает за монеты
 * и отправляет родителю (см. MainViewModel.sendParentGift).
 * В истории/профиле хранится [ParentGiftType.name].
 */
enum class ParentGiftType(
    @StringRes val titleRes: Int,
    val price: Int
) {
    THANK_YOU(R.string.gift_thank_you, 30),
    MOVIE_NIGHT(R.string.gift_movie_night, 50),
    CAR_MUSIC(R.string.gift_car_music, 50),
    FAMILY_DESSERT(R.string.gift_family_dessert, 80),
    MEAL_CHOICE(R.string.gift_meal_choice, 80),
    PARK_WALK(R.string.gift_park_walk, 80)
}

/** Маппинг сохранённого giftTypeId на тип подарка; неизвестное → fallback. */
fun parentGiftTypeOfOrNull(giftTypeId: String?): ParentGiftType? {
    val id = giftTypeId?.trim().orEmpty()
    if (id.isEmpty()) return null
    return ParentGiftType.entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
        ?: when (id.uppercase()) {
            "HUGS" -> ParentGiftType.MOVIE_NIGHT
            "HELP_CHORES" -> ParentGiftType.FAMILY_DESSERT
            else -> null
        }
}
