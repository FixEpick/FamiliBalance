package com.example.familibalance.data.supabase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Очередь дедупа/дебаунса pull из облака (PullScheduler.Pending).
 *
 * На старте приложения refreshFromCloud вызывается пачкой: полный pull после
 * появления sessionUid, точечные pull'ы после push каждого ребёнка и т.д.
 * Раньше каждый запускал свой сетевой запрос — теперь копится в очередь и
 * склеивается в один проход.
 */
class PullSchedulerTest {

    @Test
    fun `empty pending reports empty and drains to empty batch`() {
        val pending = PullScheduler.Pending()
        assertTrue(pending.isEmpty())

        val batch = pending.drain()
        assertFalse(batch.full)
        assertFalse(batch.general)
        assertFalse(batch.hook)
        assertTrue(batch.children.isEmpty())
    }

    @Test
    fun `general pull without full is general and runs hook`() {
        val pending = PullScheduler.Pending()
        pending.add(full = false, onlyChildId = null)
        assertFalse(pending.isEmpty())

        val batch = pending.drain()
        assertFalse(batch.full)
        assertTrue(batch.general)
        assertTrue(batch.hook)
        assertTrue(batch.children.isEmpty())
    }

    @Test
    fun `full pull wins over child pulls`() {
        val pending = PullScheduler.Pending()
        pending.add(full = false, onlyChildId = "user_1")
        pending.add(full = true, onlyChildId = null)

        val batch = pending.drain()
        assertTrue(batch.full)
        assertTrue(batch.general)
        assertTrue(batch.hook)
        assertEquals(listOf("user_1"), batch.children)
    }

    @Test
    fun `child pull ids are deduplicated`() {
        val pending = PullScheduler.Pending()
        pending.add(full = false, onlyChildId = "user_1")
        pending.add(full = false, onlyChildId = "user_1")
        pending.add(full = false, onlyChildId = "user_2")

        val batch = pending.drain()
        assertFalse(batch.full)
        assertFalse(batch.general)
        assertFalse(batch.hook)
        assertEquals(listOf("user_1", "user_2"), batch.children)
    }

    @Test
    fun `drain clears pending so next batch is empty`() {
        val pending = PullScheduler.Pending()
        pending.add(full = true, onlyChildId = null)
        pending.add(full = false, onlyChildId = "user_1")
        pending.drain()

        assertTrue(pending.isEmpty())
        val second = pending.drain()
        assertFalse(second.general)
        assertTrue(second.children.isEmpty())
    }
}
