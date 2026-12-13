package com.example.familibalance.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.random.Random

/** Модель лёгкого «взрыва» частиц: размер и безопасные диапазоны. */
class ParticleBurstTest {

    @Test
    fun `default burst has fixed particle count`() {
        assertEquals(PARTICLE_BURST_COUNT, buildBurstParticles().size)
        assertEquals(24, PARTICLE_BURST_COUNT)
    }

    @Test
    fun `particles stay within safe ranges`() {
        val particles = buildBurstParticles(
            count = 24,
            colorCount = 4,
            random = Random(42)
        )
        val maxAngle = 2f * PI.toFloat() + 0.2f
        particles.forEach { particle ->
            assertTrue(particle.angleRad in 0f..maxAngle)
            assertTrue(particle.speed in 0.22f..0.90f)
            assertTrue(particle.size in 1.2f..3.4f)
            assertTrue(particle.colorIndex in 0..3)
        }
    }

    @Test
    fun `zero or negative count produces empty list`() {
        assertTrue(buildBurstParticles(count = 0).isEmpty())
        assertTrue(buildBurstParticles(count = -5).isEmpty())
    }
}
