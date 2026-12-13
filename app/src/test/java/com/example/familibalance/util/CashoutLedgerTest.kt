package com.example.familibalance.util

import com.example.familibalance.data.model.CashoutRequest
import com.example.familibalance.data.model.CashoutStatus
import com.example.familibalance.data.model.ChildProfileState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Леджер заявок на вывод: баланс и история должны меняться согласованно
 * (Σ history.amountValue == Δbalance), а ошибочные операции — не менять профиль.
 */
class CashoutLedgerTest {

    private val time = "12:00"
    private val date = "13.12.2026"

    private fun child(
        balance: Int,
        requests: List<CashoutRequest> = emptyList()
    ) = ChildProfileState(
        id = "child",
        name = "Hero",
        avatar = "CAT",
        balance = balance,
        cashoutRequests = requests
    )

    private fun request(
        amount: Int,
        id: String = "req",
        status: CashoutStatus = CashoutStatus.PENDING
    ) = CashoutRequest(id = id, amount = amount, comment = "cash", status = status)

    private fun assertLedgerInvariant(before: ChildProfileState, after: ChildProfileState) {
        assertEquals(
            after.balance - before.balance,
            historyAmountSum(after.historyItems) - historyAmountSum(before.historyItems)
        )
    }

    @Test
    fun `approval deducts amount and keeps ledger invariant`() {
        val before = child(balance = 100, requests = listOf(request(30)))
        val result = applyCashoutApproval(before, "req", time, date)

        val after = (result as CashoutApplyResult.Success).profile
        assertEquals(70, after.balance)
        assertEquals(0, after.cashoutRequests.size)
        assertEquals(-30, after.historyItems.first().amountValue)
        assertLedgerInvariant(before, after)
    }

    @Test
    fun `approval fails when request exceeds current balance`() {
        val before = child(balance = 10, requests = listOf(request(30)))
        val result = applyCashoutApproval(before, "req", time, date)

        assertTrue(result is CashoutApplyResult.InsufficientBalance)
        assertEquals(10, (result as CashoutApplyResult.InsufficientBalance).balance)
    }

    @Test
    fun `approval fails for already processed request`() {
        val before = child(
            balance = 100,
            requests = listOf(request(30, status = CashoutStatus.REJECTED))
        )
        val result = applyCashoutApproval(before, "req", time, date)
        assertTrue(result is CashoutApplyResult.RequestNotPending)
    }

    @Test
    fun `rejection changes status but not balance`() {
        val before = child(balance = 100, requests = listOf(request(30)))
        val result = applyCashoutRejection(before, "req", "Исправь комментарий")

        val after = (result as CashoutApplyResult.Success).profile
        assertEquals(100, after.balance)
        assertEquals(CashoutStatus.REJECTED, after.cashoutRequests.single().status)
        assertEquals("Исправь комментарий", after.cashoutRequests.single().rejectReason)
        assertEquals(0, historyAmountSum(after.historyItems))
    }

    @Test
    fun `admin cashout all zeroes balance and writes matching history`() {
        val before = child(balance = 120, requests = listOf(request(30)))
        val after = applyAdminCashoutAll(before, time, date)

        assertEquals(0, after.balance)
        assertTrue(after.cashoutRequests.isEmpty())
        assertEquals(-120, after.historyItems.first().amountValue)
        assertLedgerInvariant(before, after)
    }

    @Test
    fun `partial admin cashout keeps requests until balance reaches zero`() {
        val before = child(balance = 100, requests = listOf(request(30)))

        val partial = (applyAdminCashoutAmount(before, 40, time, date) as CashoutApplyResult.Success).profile
        assertEquals(60, partial.balance)
        assertEquals(1, partial.cashoutRequests.size)
        assertLedgerInvariant(before, partial)

        val full = (applyAdminCashoutAmount(partial, 60, time, date) as CashoutApplyResult.Success).profile
        assertEquals(0, full.balance)
        assertTrue(full.cashoutRequests.isEmpty())
        assertLedgerInvariant(before, full)
    }

    @Test
    fun `admin cashout fails for amount above balance`() {
        val before = child(balance = 100)
        val result = applyAdminCashoutAmount(before, 101, time, date)
        assertTrue(result is CashoutApplyResult.InsufficientBalance)
    }
}
