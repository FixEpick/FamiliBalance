package com.example.familibalance.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.ui.theme.getThemeById
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Живое превью темы: читаемые подписи и примеры UI. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ThemeLivePreviewTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    @Test
    fun `dark theme live preview shows sample card and accent button`() {
        composeRule.setContent {
            LocalizedAppContent {
                ThemeLivePreview(
                    theme = getThemeById("COSMIC_BLUE"),
                    isPreview = true
                )
            }
        }

        composeRule.onNodeWithText(string(R.string.theme_preview_live_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.child_balance)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.home_task_claim)).assertIsDisplayed()
    }

    @Test
    fun `light theme mini preview renders typography sample`() {
        composeRule.setContent {
            LocalizedAppContent {
                ThemeMiniPreview(
                    theme = getThemeById("CLOUD_LIGHT"),
                    isUnlocked = true
                )
            }
        }

        composeRule.onNodeWithText("Aa").assertIsDisplayed()
    }
}
