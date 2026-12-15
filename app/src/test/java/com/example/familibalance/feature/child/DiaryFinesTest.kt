package com.example.familibalance.feature.child

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Фактические штрафы дневника: щит честности гасит штраф целиком (0 ₽),
 * скидка 50% за честное признание срабатывает один раз, остальное — по номиналу.
 */
class DiaryFinesTest {

    @Test
    fun `without shields and discount fines are nominal`() {
        val plan = planDiaryFines(count3 = 1, count2 = 1, shields = 0, honestDiscountActive = false)

        assertEquals(2, plan.lines.size)
        assertEquals(20 + 50, plan.total)
        assertTrue(plan.lines.all { !it.shielded && !it.discounted })
        assertEquals(0, plan.shieldsLeft)
    }

    @Test
    fun `shield cancels one fine completely and is consumed`() {
        val plan = planDiaryFines(count3 = 1, count2 = 1, shields = 1, honestDiscountActive = false)

        assertEquals(50, plan.total)
        assertEquals(0, plan.shieldsLeft)
        val shielded = plan.lines.single { it.shielded }
        assertEquals(3, shielded.grade)
        assertEquals(0, shielded.actual)
    }

    @Test
    fun `honest admission discount halves exactly one fine`() {
        val plan = planDiaryFines(count3 = 1, count2 = 1, shields = 0, honestDiscountActive = true)

        // Первый штраф (тройка) — 20 / 2 = 10, вторая двойка — полные 50.
        assertEquals(60, plan.total)
        assertEquals(1, plan.lines.count { it.discounted })
        assertEquals(10, plan.lines.first { it.discounted }.actual)
    }

    @Test
    fun `threes are charged before twos`() {
        val plan = planDiaryFines(count3 = 2, count2 = 1, shields = 1, honestDiscountActive = false)

        // Щит тратится на первую тройку, вторая тройка и двойка — по номиналу.
        assertEquals(listOf(3, 3, 2), plan.lines.map { it.grade })
        assertEquals(20 + 50, plan.total)
    }

    @Test
    fun `no bad grades means no fines`() {
        val plan = planDiaryFines(count3 = 0, count2 = 0, shields = 3, honestDiscountActive = true)

        assertTrue(plan.lines.isEmpty())
        assertEquals(0, plan.total)
        assertEquals(3, plan.shieldsLeft)
        assertFalse(plan.lines.any { it.shielded || it.discounted })
    }

    @Test
    fun `zero shields and no discount never yield a free fine`() {
        val plan = planDiaryFines(count3 = 0, count2 = 2, shields = 0, honestDiscountActive = false)

        assertEquals(100, plan.total)
        assertTrue(plan.lines.none { it.actual == 0 })
    }
}
