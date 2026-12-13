package com.example.familibalance.feature.child

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Список заданий: встроенные квесты и пустое состояние. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TasksListTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    private fun child() = ChildProfileState(
        id = "child",
        name = "Hero",
        avatar = "CAT"
    )

    private fun render(child: ChildProfileState) {
        composeRule.setContent {
            LocalizedAppContent {
                TasksList(
                    child = child,
                    isProcessingAction = false,
                    onExecuteQuest = {},
                    onClaimQuest = { _, _ -> }
                )
            }
        }
    }

    @Test
    fun `renders built-in wardrobe room and diary quests`() {
        render(child())

        composeRule.onNodeWithText(string(R.string.tasks_title)).assertExists()
        composeRule.onNodeWithText(string(R.string.sys_quest_wardrobe_title)).assertExists()
        composeRule.onNodeWithText(string(R.string.sys_quest_room_title)).assertExists()

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText(string(R.string.sys_quest_diary_title)))
        composeRule.onNodeWithText(string(R.string.sys_quest_diary_title)).assertExists()
    }

    @Test
    fun `shows empty state when all quests are hidden`() {
        render(
            child().copy(
                isWardrobeVisible = false,
                isRoomVisible = false,
                isDiaryVisible = false
            )
        )

        composeRule.onNodeWithText(string(R.string.tasks_empty_title)).assertExists()
    }
}
