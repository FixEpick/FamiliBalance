package com.example.familibalance.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Набор слайдов онбординга для каждой роли. */
class OnboardingSlidesTest {

    @Test
    fun `each role has four slides`() {
        assertEquals(4, onboardingSlidesFor(OnboardingRole.Parent).size)
        assertEquals(4, onboardingSlidesFor(OnboardingRole.Child).size)
    }

    @Test
    fun `slide titles are unique inside a role`() {
        listOf(OnboardingRole.Parent, OnboardingRole.Child).forEach { role ->
            val titles = onboardingSlidesFor(role).map { it.titleRes }
            assertEquals(titles.size, titles.distinct().size)
        }
    }

    @Test
    fun `every slide has an animated particle set`() {
        listOf(OnboardingRole.Parent, OnboardingRole.Child).forEach { role ->
            assertTrue(onboardingSlidesFor(role).all { it.particles.isNotEmpty() })
        }
    }
}
