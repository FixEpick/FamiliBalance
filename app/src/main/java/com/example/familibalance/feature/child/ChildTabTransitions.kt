package com.example.familibalance.feature.child

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.familibalance.navigation.ChildAchievementsRoute
import com.example.familibalance.navigation.ChildHistoryRoute
import com.example.familibalance.navigation.ChildTasksRoute

/** Кривая замедления одна на вход и выход — переключение не «дёргается». */
private const val TAB_FADE_MS = 200
private const val TAB_SLIDE_MS = 220

/**
 * Насколько далеко уезжает вкладка: 1/10 ширины экрана.
 * Больше — экран «улетает», меньше — сдвиг незаметен.
 */
private const val TAB_SLIDE_FRACTION = 10

/**
 * Позиция вкладки в нижней навигации: 0 — Главная, 1 — Задания,
 * 2 — Достижения, 3 — История. По ней определяется направление перехода.
 */
internal fun tabIndexForDestination(destination: NavDestination?): Int = when {
    destination?.hasRoute<ChildTasksRoute>() == true -> 1
    destination?.hasRoute<ChildAchievementsRoute>() == true -> 2
    destination?.hasRoute<ChildHistoryRoute>() == true -> 3
    else -> 0
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isForwardTab(): Boolean =
    tabIndexForDestination(targetState.destination) >=
        tabIndexForDestination(initialState.destination)

/**
 * Вход вкладки: плавный fade + горизонтальный сдвиг в сторону движения.
 *
 * Раньше вкладки просто перекрывались кроссфейдом на 120 мс — контент
 * (например, секция заданий с карточками) «висел» поверх нового экрана.
 * Направленный сдвиг делает переключение читаемым: вправо по вкладкам —
 * контент приезжает справа, влево — слева.
 */
internal val ChildTabEnterTransition:
    AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    val forward = isForwardTab()
    fadeIn(tween(TAB_FADE_MS, easing = FastOutSlowInEasing)) +
        slideInHorizontally(tween(TAB_SLIDE_MS, easing = FastOutSlowInEasing)) { width ->
            if (forward) width / TAB_SLIDE_FRACTION else -width / TAB_SLIDE_FRACTION
        }
}

/** Выход вкладки: fade + сдвиг в противоположную сторону. */
internal val ChildTabExitTransition:
    AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    val forward = isForwardTab()
    fadeOut(tween(TAB_FADE_MS, easing = FastOutSlowInEasing)) +
        slideOutHorizontally(tween(TAB_SLIDE_MS, easing = FastOutSlowInEasing)) { width ->
            if (forward) -width / TAB_SLIDE_FRACTION else width / TAB_SLIDE_FRACTION
        }
}
