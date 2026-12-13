package com.example.familibalance.ui.components

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.feature.child.components.DreamGoalDialog
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Цель-мечта: название и положительная сумма обязательны. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DreamGoalDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    @Test
    fun `save requires both title and positive amount`() {
        composeRule.setContent {
            LocalizedAppContent {
                DreamGoalDialog(
                    initialTitle = "",
                    initialTarget = 0,
                    onConfirm = { _, _ -> },
                    onDismiss = {}
                )
            }
        }

        val save = string(R.string.action_save)
        composeRule.onNodeWithText(save).assertIsNotEnabled()

        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("Bike")
        composeRule.onNodeWithText(save).assertIsNotEnabled()

        fields[1].performTextInput("500")
        composeRule.onNodeWithText(save).assertIsEnabled()
    }
}
