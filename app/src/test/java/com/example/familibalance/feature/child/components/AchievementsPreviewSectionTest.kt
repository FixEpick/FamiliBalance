package com.example.familibalance.feature.child.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.data.model.AchievementItemData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Блок достижений на главной: только награды, которые можно забрать. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AchievementsPreviewSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    private fun achievement(
        id: String,
        target: Int,
        current: Int,
        ready: Boolean = false,
        completed: Boolean = false,
        locked: Boolean = false
    ) = AchievementItemData(
        title = id,
        condition = "",
        description = "",
        reward = "+50",
        progress = "$current/$target",
        isLocked = locked,
        isCompleted = completed,
        id = id,
        isReadyToClaim = ready,
        conditionCount = target,
        progressCurrent = current
    )

    @Test
    fun `shows only claimable achievements and claim action`() {
        var allClicked = false
        var claimedId: String? = null
        val achievements = listOf(
            achievement("Ready", target = 5, current = 5, ready = true),
            achievement("Near", target = 5, current = 3),
            achievement("Completed", target = 5, current = 5, completed = true),
            achievement("Locked", target = 5, current = 4, locked = true)
        )

        composeRule.setContent {
            LocalizedAppContent {
                AchievementsPreviewSection(
                    achievements = achievements,
                    onOpenAll = { allClicked = true },
                    onClaim = { claimedId = it.id }
                )
            }
        }

        composeRule.onNodeWithText("Ready").assertExists()
        // Незавершённые цели на главной не показываем — только готовые к награде.
        composeRule.onNodeWithText("Near").assertDoesNotExist()
        composeRule.onNodeWithText("Completed").assertDoesNotExist()
        composeRule.onNodeWithText("Locked").assertDoesNotExist()

        composeRule.onNodeWithText(string(R.string.home_task_claim)).performClick()
        assertEquals("Ready", claimedId)

        composeRule.onNodeWithText(string(R.string.home_achievements_all)).performClick()
        assertTrue(allClicked)
    }
}
