package com.example.familibalance.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Ошибка PIN не должна появляться до первого действия пользователя. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PlayerLoginFormTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    @Test
    fun `pin error appears only after input and returns after clearing`() {
        composeRule.setContent {
            var email by remember { mutableStateOf("") }
            var name by remember { mutableStateOf("") }
            var pin by remember { mutableStateOf("") }
            LocalizedAppContent {
                PlayerLoginForm(
                    parentEmail = email,
                    onParentEmailChange = { email = it },
                    childName = name,
                    onChildNameChange = { name = it },
                    pin = pin,
                    onPinChange = { pin = it },
                    isLoading = false,
                    serverErrorText = null,
                    onSubmit = {}
                )
            }
        }

        // До ввода PIN ошибки быть не должно.
        composeRule.onNodeWithText(string(R.string.auth_err_pin_required)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.auth_err_pin)).assertDoesNotExist()

        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[2].performTextInput("1")
        composeRule.onNodeWithText(string(R.string.auth_err_pin)).assertIsDisplayed()

        fields[2].performTextClearance()
        composeRule.onNodeWithText(string(R.string.auth_err_pin_required)).assertIsDisplayed()
    }
}
