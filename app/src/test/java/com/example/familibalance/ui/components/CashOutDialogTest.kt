package com.example.familibalance.ui.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.familibalance.AppLocaleState
import com.example.familibalance.LocalizedAppContent
import com.example.familibalance.R
import com.example.familibalance.feature.child.components.CashOutDialog
import com.example.familibalance.util.LocalRewardCurrency
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Критический путь «вывод средств» (ребёнок): валидация суммы
 * по доступному балансу, замок на неактивной кнопке и вызов onSubmit.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CashOutDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setLocale() {
        AppLocaleState.set(ApplicationProvider.getApplicationContext(), "en")
    }

    private fun string(resId: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId)

    private fun string(resId: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(resId, *args)

    @Test
    fun `submit disabled until valid amount entered`() {
        var submitted = false
        composeRule.setContent {
            LocalizedAppContent {
                CashOutDialog(
                    balance = 100,
                    pendingTotal = 0,
                    isProcessing = false,
                    onSubmit = { _, _ ->
                        submitted = true
                        true
                    },
                    onDismiss = {}
                )
            }
        }

        val submitText = string(R.string.child_cashout_submit)
        val lockDesc = string(R.string.a11y_form_locked)
        composeRule.onNodeWithText(submitText).assertIsDisplayed().assertIsNotEnabled()
        // Незаполненная сумма — обычная валидация, а не «замок»:
        // иконка замка на пустой форме не показывается.
        composeRule.onNodeWithContentDescription(lockDesc).assertDoesNotExist()

        // Сумма больше баланса — понятное сообщение и кнопка остаётся выключенной.
        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("150")
        composeRule.onNodeWithText(string(R.string.cashout_err_exceeds_available, 100))
            .assertIsDisplayed()
        composeRule.onNodeWithText(submitText).assertIsNotEnabled()

        // Валидная сумма — замок исчезает, кнопка активна, клик вызывает onSubmit.
        fields[0].performTextClearance()
        fields[0].performTextInput("50")
        composeRule.onNodeWithContentDescription(lockDesc).assertDoesNotExist()
        composeRule.onNodeWithText(submitText).assertIsEnabled().performClick()
        assertTrue(submitted)
    }

    @Test
    fun `pending request blocks a new one`() {
        composeRule.setContent {
            LocalizedAppContent {
                CashOutDialog(
                    balance = 100,
                    pendingTotal = 80,
                    isProcessing = false,
                    onSubmit = { _, _ -> true },
                    onDismiss = {}
                )
            }
        }

        // Уже есть ожидающая заявка: кнопка показывает статус, замок
        // (внешняя блокировка) и остаётся выключенной.
        composeRule.onNodeWithText(string(R.string.cashout_btn_pending))
            .assertIsDisplayed()
            .assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(string(R.string.a11y_form_locked))
            .assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.cashout_err_pending_exists))
            .assertCountEquals(1)
    }

    @Test
    fun `amount error uses selected reward currency`() {
        composeRule.setContent {
            LocalizedAppContent {
                CompositionLocalProvider(LocalRewardCurrency provides "USD") {
                    CashOutDialog(
                        balance = 100,
                        pendingTotal = 0,
                        isProcessing = false,
                        onSubmit = { _, _ -> true },
                        onDismiss = {}
                    )
                }
            }
        }

        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("150")
        val expected = string(R.string.cashout_err_exceeds_available, 100).replace("₽", "$")
        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun `zero amount shows positive amount hint`() {
        composeRule.setContent {
            LocalizedAppContent {
                CashOutDialog(
                    balance = 100,
                    pendingTotal = 0,
                    isProcessing = false,
                    onSubmit = { _, _ -> true },
                    onDismiss = {}
                )
            }
        }

        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("0")
        composeRule.onNodeWithText(string(R.string.cashout_err_amount_positive))
            .assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.child_cashout_submit)).assertIsNotEnabled()
    }
}
