package com.example.familibalance.feature.child.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.data.model.QuestStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Превью «Задания на сегодня»: не больше четырёх задач и рабочие действия. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TodayTasksSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    private fun task(index: Int, status: QuestStatus = QuestStatus.AVAILABLE) = TodayTaskItem(
        key = "task-$index",
        title = "Task $index",
        reward = "+10",
        emoji = "⭐",
        status = status
    )

    @Test
    fun `shows only four tasks and opens all tasks`() {
        var allClicked = false
        val tasks = (1..5).map { task(it) }

        composeRule.setContent {
            LocalizedAppContent {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TodayTasksSection(
                        tasks = tasks,
                        onTaskClick = {},
                        onClaim = {},
                        onAllTasksClick = { allClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Task 1").assertIsDisplayed()
        composeRule.onNodeWithText("Task 4").assertIsDisplayed()
        composeRule.onNodeWithText("Task 5").assertDoesNotExist()

        // «Все задания» есть и в заголовке, и в нижней кнопке — жмём нижнюю.
        composeRule.onAllNodesWithText(string(R.string.home_tasks_all))[1]
            .performScrollTo()
            .performClick()
        assertTrue(allClicked)
    }

    @Test
    fun `claim button triggers callback`() {
        var claimedKey: String? = null
        val task = task(1, QuestStatus.READY_TO_CLAIM)

        composeRule.setContent {
            LocalizedAppContent {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TodayTasksSection(
                        tasks = listOf(task),
                        onTaskClick = {},
                        onClaim = { claimedKey = it.key },
                        onAllTasksClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(string(R.string.home_task_claim))
            .performScrollTo()
            .performClick()
        assertEquals("task-1", claimedKey)
    }
}
