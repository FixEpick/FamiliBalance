package com.example.familibalance.util

import com.example.familibalance.data.model.CashoutRequest
import com.example.familibalance.data.model.CashoutStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Правила заявок на вывод наличных: одна активная заявка,
 * доступный остаток с учётом ожидающих заявок и валидация суммы.
 */
class CashoutRulesTest {

    private fun request(
        amount: Int,
        status: CashoutStatus = CashoutStatus.PENDING
    ) = CashoutRequest(amount = amount, comment = "", status = status)

    @Test
    fun `pending total ignores processed and rejected requests`() {
        val requests = listOf(
            request(20),
            request(30, CashoutStatus.REJECTED),
            request(40, CashoutStatus.PROCESSED)
        )
        assertEquals(20, pendingCashoutTotal(requests))
    }

    @Test
    fun `available balance subtracts pending and never goes negative`() {
        assertEquals(60, availableCashoutBalance(balance = 100, pendingTotal = 40))
        assertEquals(0, availableCashoutBalance(balance = 30, pendingTotal = 50))
    }

    @Test
    fun `blank amount is required`() {
        assertEquals(CashoutValidationError.AmountRequired, validateCashoutAmount("", available = 100))
        assertEquals(CashoutValidationError.AmountRequired, validateCashoutAmount("   ", available = 100))
    }

    @Test
    fun `non positive amount is rejected`() {
        assertEquals(CashoutValidationError.NotPositive, validateCashoutAmount("0", available = 100))
        assertEquals(CashoutValidationError.NotPositive, validateCashoutAmountValue(-5, available = 100))
    }

    @Test
    fun `amount above available reports available remainder`() {
        val error = validateCashoutAmount("50", available = 20)
        assertTrue(error is CashoutValidationError.ExceedsAvailable)
        assertEquals(20, (error as CashoutValidationError.ExceedsAvailable).available)
    }

    @Test
    fun `amount equal to available is valid`() {
        assertNull(validateCashoutAmount("20", available = 20))
        assertNull(validateCashoutAmountValue(20, available = 20))
    }

    @Test
    fun `pending request blocks a new one but rejected does not`() {
        assertTrue(hasPendingCashout(listOf(request(20))))
        assertFalse(hasPendingCashout(listOf(request(20, CashoutStatus.REJECTED))))
    }
}
