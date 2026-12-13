package com.example.familibalance.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.familibalance.R
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.CloudIconType

/** Роль, выбранная на первом экране онбординга. */
enum class OnboardingRole { Parent, Child }

/**
 * Один слайд онбординга.
 *
 * [particles] — небольшие глиняные иконки, которые кружат вокруг главной
 * иллюстрации: так сцена выглядит живее без тяжёлых Lottie-ассетов.
 * Раньше здесь были эмодзи, но они по-разному выглядят на разных
 * прошивках и выбивались из общего стиля приложения.
 */
data class OnboardingSlide(
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val icon: GameIconType,
    val accent: Color,
    val particles: List<CloudIconType>
)

internal val parentOnboardingSlides = listOf(
    OnboardingSlide(
        titleRes = R.string.onboarding_p_welcome_title,
        descRes = R.string.onboarding_p_welcome_desc,
        icon = GameIconType.Family,
        accent = Color(0xFF5CE1E6),
        particles = listOf(CloudIconType.HOME, CloudIconType.HONEST_CAT, CloudIconType.STAR)
    ),
    OnboardingSlide(
        titleRes = R.string.onboarding_p_quests_achievements_title,
        descRes = R.string.onboarding_p_quests_achievements_desc,
        icon = GameIconType.Trophy,
        accent = Color(0xFFFF5252),
        particles = listOf(CloudIconType.CHECK, CloudIconType.CAMERA, CloudIconType.TROPHY)
    ),
    OnboardingSlide(
        titleRes = R.string.onboarding_p_coins_rewards_title,
        descRes = R.string.onboarding_p_coins_rewards_desc,
        icon = GameIconType.Coin,
        accent = Color(0xFFFFD700),
        particles = listOf(CloudIconType.COIN, CloudIconType.GOAL, CloudIconType.GIFT)
    ),
    OnboardingSlide(
        titleRes = R.string.onboarding_p_diary_screentime_title,
        descRes = R.string.onboarding_p_diary_screentime_desc,
        icon = GameIconType.Book,
        accent = Color(0xFFB79CFF),
        particles = listOf(CloudIconType.DIARY, CloudIconType.SCREEN_TIME, CloudIconType.STREAK)
    )
)

internal val childOnboardingSlides = listOf(
    OnboardingSlide(
        titleRes = R.string.onboarding_c_missions_title,
        descRes = R.string.onboarding_c_missions_desc,
        icon = GameIconType.Rocket,
        accent = Color(0xFF5CE1E6),
        particles = listOf(CloudIconType.TASKS, CloudIconType.CAMERA, CloudIconType.STAR)
    ),
    OnboardingSlide(
        titleRes = R.string.onboarding_c_coins_title,
        descRes = R.string.onboarding_c_coins_desc,
        icon = GameIconType.Coin,
        accent = Color(0xFFFFD700),
        particles = listOf(CloudIconType.COIN, CloudIconType.GOAL, CloudIconType.STREAK)
    ),
    OnboardingSlide(
        titleRes = R.string.onboarding_c_diary_time_title,
        descRes = R.string.onboarding_c_diary_time_desc,
        icon = GameIconType.Book,
        accent = Color(0xFFB79CFF),
        particles = listOf(CloudIconType.DIARY, CloudIconType.SCREEN_TIME, CloudIconType.TASKS)
    ),
    OnboardingSlide(
        titleRes = R.string.onboarding_c_style_title,
        descRes = R.string.onboarding_c_style_desc,
        icon = GameIconType.Palette,
        accent = Color(0xFFFF8C00),
        particles = listOf(CloudIconType.SHOP_THEMES, CloudIconType.STAR, CloudIconType.CLOSET)
    )
)

/** Возвращает слайды для выбранной роли. */
fun onboardingSlidesFor(role: OnboardingRole): List<OnboardingSlide> =
    if (role == OnboardingRole.Parent) parentOnboardingSlides else childOnboardingSlides
