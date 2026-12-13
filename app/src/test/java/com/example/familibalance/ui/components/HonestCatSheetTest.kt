package com.example.familibalance.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.feature.child.HonestCatSheet
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Честное признание: пустой текст отправить нельзя, лимит 500 символов. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HonestCatSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId, *args)

    @Test
    fun `submit disabled until admission text is entered`() {
        var sent = false
        composeRule.setContent {
            var text by remember { mutableStateOf("") }
            LocalizedAppContent {
                HonestCatSheet(
                    admissionText = text,
                    onTextChange = { text = it },
                    onSendClick = { sent = true },
                    onDismiss = {}
                )
            }
        }

        val submit = string(R.string.honest_submit)
        composeRule.onNodeWithText(submit).assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextInput("I broke the vase")
        composeRule.onNodeWithText(submit).performScrollTo().assertIsEnabled().performClick()
        assertTrue(sent)
    }

    @Test
    fun `admission text is limited to five hundred characters`() {
        composeRule.setContent {
            var text by remember { mutableStateOf("") }
            LocalizedAppContent {
                HonestCatSheet(
                    admissionText = text,
                    onTextChange = { text = it },
                    onSendClick = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextInput("a".repeat(600))
        composeRule.onNodeWithText(string(R.string.honest_counter, 500, 500))
            .performScrollTo()
            .assertIsDisplayed()
    }
}
