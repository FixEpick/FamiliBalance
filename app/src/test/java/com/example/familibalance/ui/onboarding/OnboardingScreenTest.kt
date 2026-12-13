package com.example.familibalance.ui.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Онбординг: выбор роли, переход по слайдам и пропуск. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class OnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    @Test
    fun `child role opens child slides and skip finishes onboarding`() {
        var childFinished = false
        composeRule.setContent {
            LocalizedAppContent {
                OnboardingScreen(
                    onParentClick = {},
                    onChildClick = { childFinished = true }
                )
            }
        }

        composeRule.onNodeWithText(string(R.string.onboarding_role_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.onboarding_role_child)).performClick()
        composeRule.onNodeWithText(string(R.string.onboarding_c_missions_title)).assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.onboarding_skip)).performClick()
        assertTrue(childFinished)
    }

    @Test
    fun `russian onboarding renders role and slide labels`() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "ru")
        var childFinished = false
        composeRule.setContent {
            LocalizedAppContent {
                OnboardingScreen(
                    onParentClick = {},
                    onChildClick = { childFinished = true }
                )
            }
        }

        composeRule.onNodeWithText("Кто за пультом?").assertIsDisplayed()
        composeRule.onNodeWithText("Я ребёнок").performClick()
        composeRule.onNodeWithText("Миссии и фотоотчёт").assertIsDisplayed()
        composeRule.onNodeWithText("Пропустить").performClick()
        assertTrue(childFinished)
    }

    @Test
    fun `next button moves forward and start finishes onboarding`() {
        var parentFinished = false
        composeRule.setContent {
            LocalizedAppContent {
                OnboardingScreen(
                    onParentClick = { parentFinished = true },
                    onChildClick = {}
                )
            }
        }

        composeRule.onNodeWithText(string(R.string.onboarding_role_parent)).performClick()
        composeRule.onNodeWithText(string(R.string.onboarding_p_welcome_title)).assertIsDisplayed()

        repeat(3) {
            composeRule.onNodeWithText(string(R.string.onboarding_next)).performClick()
        }
        composeRule.onNodeWithText(string(R.string.onboarding_start)).performClick()
        // Финальный переход не мгновенный: сначала проигрывается конфетти
        // (FINISH_CELEBRATION_MS), и только потом вызывается onFinish.
        composeRule.waitUntil(timeoutMillis = 5_000) { parentFinished }
        assertTrue(parentFinished)
    }
}
