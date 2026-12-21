package com.example.familibalance.data.supabase

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Секрет устройства ребёнка: длина (>= 32 символов — этого же требует
 * bind_child_device на сервере), стабильность (повторный вызов не меняет
 * значение) и раздельность по профилям.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileRebindSecretTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun `ensureSecret is stable and long enough`() {
        val first = ProfileRebind.ensureSecret(context, "child_a")
        val second = ProfileRebind.ensureSecret(context, "child_a")

        assertEquals("повторный вызов не должен менять секрет", first, second)
        assertTrue("длина секрета ${first.length} < 32", first.length >= 32)
        // Читается тем же ключом SecurePrefs.
        assertEquals(first, ProfileRebind.secret(context, "child_a"))
    }

    @Test
    fun `secrets differ per child profile`() {
        val a = ProfileRebind.ensureSecret(context, "child_a")
        val b = ProfileRebind.ensureSecret(context, "child_b")

        assertNotEquals(a, b)
        assertTrue(b.length >= 32)
    }

    @Test
    fun `secret is null before first use`() {
        assertNull(ProfileRebind.secret(context, "child_never_bound"))
    }
}
