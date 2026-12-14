package com.example.familibalance.ui.components

import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * `rememberBoundTextFieldState` не должен считать начальное содержимое
 * поля действием пользователя: иначе формы показывают ошибку до ввода.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BoundTextFieldStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `initial value does not call onValueChange`() {
        var callbackCount = 0
        var currentValue = "seed"

        composeRule.setContent {
            val state = rememberBoundTextFieldState(
                value = currentValue,
                onValueChange = {
                    callbackCount++
                    currentValue = it
                }
            )
            OutlinedTextField(
                state = state,
                modifier = Modifier.testTag("field")
            )
        }
        composeRule.waitForIdle()

        assertEquals(0, callbackCount)
        assertEquals("seed", currentValue)
    }

    @Test
    fun `typing and clearing emit only user changes`() {
        var callbackCount = 0
        var currentValue = ""

        composeRule.setContent {
            var value by remember { mutableStateOf(currentValue) }
            val state = rememberBoundTextFieldState(
                value = value,
                onValueChange = {
                    callbackCount++
                    currentValue = it
                    value = it
                }
            )
            OutlinedTextField(
                state = state,
                modifier = Modifier.testTag("field")
            )
        }

        composeRule.onNodeWithTag("field").performTextInput("1")
        composeRule.waitForIdle()
        assertEquals(1, callbackCount)
        assertEquals("1", currentValue)

        composeRule.onNodeWithTag("field").performTextClearance()
        composeRule.waitForIdle()
        assertEquals(2, callbackCount)
        assertEquals("", currentValue)
    }

    @Test
    fun `programmatic value reset does not look like user input`() {
        // Регрессия: после неудачного входа экран сбрасывал PIN (`pin = ""`),
        // это уходило в onValueChange, поле считалось «тронутым» и под пустым
        // полем загоралась ошибка «Введите PIN-код».
        var userChanges = 0
        var programmaticChanges = 0
        var value by mutableStateOf("123")

        composeRule.setContent {
            val state = rememberBoundTextFieldState(
                value = value,
                onValueChange = { userChanges++ },
                onProgrammaticChange = { programmaticChanges++ }
            )
            OutlinedTextField(
                state = state,
                modifier = Modifier.testTag("field")
            )
        }
        composeRule.waitForIdle()

        value = ""
        composeRule.waitForIdle()

        assertEquals(0, userChanges)
        assertEquals(1, programmaticChanges)
    }
}
