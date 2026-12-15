package com.example.familibalance.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.ui.theme.DEFAULT_THEME_ID
import com.example.familibalance.ui.theme.DefaultUnlockedThemeIds
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Вкладка тем: тап по карточке — только выбор, без немедленного применения
 * и без запуска предпросмотра.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ThemeShopContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    @Test
    fun `tapping a theme card only selects it`() {
        var selected: String? = null

        composeRule.setContent {
            LocalizedAppContent {
                Column(modifier = Modifier.height(900.dp)) {
                    ThemeShopContent(
                        currentThemeId = "CLOUD_LIGHT",
                        selectedThemeId = "CLOUD_LIGHT",
                        unlockedThemes = DefaultUnlockedThemeIds,
                        claimedAchievementTitles = emptySet(),
                        balance = 0,
                        onSelectTheme = { selected = it }
                    )
                }
            }
        }

        composeRule.onNodeWithText(string(R.string.theme_name_cosmic_blue))
            .performScrollTo()
            .performClick()

        assertEquals("COSMIC_BLUE", selected)
    }

    @Test
    fun `default chip selects the default theme`() {
        var selected: String? = null

        composeRule.setContent {
            LocalizedAppContent {
                Column(modifier = Modifier.height(900.dp)) {
                    ThemeShopContent(
                        currentThemeId = "CLOUD_LIGHT",
                        selectedThemeId = "CLOUD_LIGHT",
                        unlockedThemes = DefaultUnlockedThemeIds,
                        claimedAchievementTitles = emptySet(),
                        balance = 0,
                        onSelectTheme = { selected = it }
                    )
                }
            }
        }

        composeRule.onNodeWithText(string(R.string.theme_default)).performClick()

        assertEquals(DEFAULT_THEME_ID, selected)
    }

    @Test
    fun `russian labels are rendered in theme shop`() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "ru")
        composeRule.setContent {
            LocalizedAppContent {
                Column(modifier = Modifier.height(900.dp)) {
                    ThemeShopContent(
                        currentThemeId = "CLOUD_LIGHT",
                        selectedThemeId = "CLOUD_LIGHT",
                        unlockedThemes = DefaultUnlockedThemeIds,
                        claimedAchievementTitles = emptySet(),
                        balance = 0,
                        onSelectTheme = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Живое превью").assertExists()
        composeRule.onNodeWithText("По умолчанию").assertExists()
    }
}
