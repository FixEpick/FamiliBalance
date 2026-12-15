package com.example.familibalance.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.ui.theme.DefaultUnlockedAvatarIds
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Вкладка аватаров: тап по карточке — только выбор в шторке,
 * ни применение, ни покупка сразу не происходят.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AvatarShopContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    @Test
    fun `tapping a paid avatar only selects it in the sheet`() {
        var selected: String? = null

        composeRule.setContent {
            LocalizedAppContent {
                Column(modifier = Modifier.height(900.dp)) {
                    AvatarShopContent(
                        currentAvatar = "CAT",
                        selectedAvatarId = "CAT",
                        unlockedAvatars = DefaultUnlockedAvatarIds,
                        claimedAchievementTitles = emptySet(),
                        balance = 200,
                        onSelectAvatar = { selected = it }
                    )
                }
            }
        }

        composeRule.onNodeWithText(string(R.string.avatar_robot)).performClick()

        assertEquals("ROBOT", selected)
    }
}
