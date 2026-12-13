package com.example.familibalance.ui.components

import com.example.familibalance.R
import com.example.familibalance.ui.theme.ThemeUnlockRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Матрица состояний карточки аватара.
 *
 * Это единственное место, где пересекаются три источника правды:
 * правило разблокировки, факт покупки и текущий баланс ребёнка. Ошибка
 * здесь стоит дорого: закрытый аватар продаётся повторно или, наоборот,
 * купленный снова показывается с замком. Поэтому — полная таблица.
 */
class AvatarCardStateTest {

    private val paid150 = ThemeUnlockRule.Paid(price = 150)
    private val achievement = ThemeUnlockRule.Achievement(
        achievementTitle = "Босс Первой Парты",
        titleRes = R.string.sys_ach_diary_10_title
    )

    // ---------- Приоритет выбранного и купленного ----------

    @Test
    fun `selected avatar is always selected even if rule says otherwise`() {
        val state = resolveAvatarCardState(paid150, isUnlocked = true, isSelected = true, balance = 0)
        assertEquals(AvatarCardState.Selected, state)
    }

    @Test
    fun `selected wins over locked rule`() {
        // Профиль мог остаться с выбранным аватаром после смены правил.
        val state = resolveAvatarCardState(paid150, isUnlocked = false, isSelected = true, balance = 0)
        assertEquals(AvatarCardState.Selected, state)
    }

    @Test
    fun `purchased avatar is unlocked even with empty balance`() {
        val state = resolveAvatarCardState(paid150, isUnlocked = true, isSelected = false, balance = 0)
        assertEquals(AvatarCardState.Unlocked, state)
    }

    @Test
    fun `free rule is unlocked without ownership record`() {
        val state = resolveAvatarCardState(ThemeUnlockRule.Free, false, false, balance = 0)
        assertEquals(AvatarCardState.Unlocked, state)
    }

    // ---------- Покупка ----------

    @Test
    fun `enough coins makes the card buyable`() {
        assertEquals(
            AvatarCardState.AvailableToBuy(price = 150),
            resolveAvatarCardState(paid150, false, false, balance = 150)
        )
    }

    @Test
    fun `exact price is enough to buy`() {
        val state = resolveAvatarCardState(paid150, false, false, balance = 150)
        assertTrue(state is AvatarCardState.AvailableToBuy)
    }

    @Test
    fun `one coin short is still locked`() {
        val state = resolveAvatarCardState(paid150, false, false, balance = 149)
        assertEquals(
            AvatarCardState.Locked(LockReason.NotEnough(price = 150, missing = 1)),
            state
        )
    }

    @Test
    fun `missing amount is computed from balance`() {
        val state = resolveAvatarCardState(paid150, false, false, balance = 100)
                as AvatarCardState.Locked
        val reason = state.reason as LockReason.NotEnough
        assertEquals(150, reason.price)
        assertEquals(50, reason.missing)
    }

    @Test
    fun `empty balance misses the whole price`() {
        val state = resolveAvatarCardState(paid150, false, false, balance = 0)
                as AvatarCardState.Locked
        assertEquals(LockReason.NotEnough(price = 150, missing = 150), state.reason)
    }

    // ---------- Достижения и уровни ----------

    @Test
    fun `achievement avatar stays locked while the achievement is not claimed`() {
        val state = resolveAvatarCardState(achievement, false, false, balance = 10_000)
                as AvatarCardState.Locked
        val reason = state.reason as LockReason.Achievement
        assertEquals("Босс Первой Парты", reason.achievementTitle)
        assertEquals(R.string.sys_ach_diary_10_title, reason.titleRes)
    }

    @Test
    fun `achievement avatar ignores a huge balance`() {
        // За достижение нельзя заплатить: баланс не должен влиять.
        assertTrue(
            resolveAvatarCardState(achievement, false, false, balance = Int.MAX_VALUE)
                is AvatarCardState.Locked
        )
    }

    @Test
    fun `claimed achievement avatar becomes unlocked`() {
        val state = resolveAvatarCardState(achievement, isUnlocked = true, isSelected = false, balance = 0)
        assertEquals(AvatarCardState.Unlocked, state)
    }

    @Test
    fun `level rule keeps its level in the reason`() {
        val state = resolveAvatarCardState(
            ThemeUnlockRule.Level(minLevel = 5),
            isUnlocked = false,
            isSelected = false,
            balance = 0
        ) as AvatarCardState.Locked
        assertEquals(LockReason.Level(5), state.reason)
    }

    // ---------- Полоса накопления ----------

    @Test
    fun `progress reflects accumulated coins`() {
        val state = resolveAvatarCardState(paid150, false, false, balance = 75)
        assertEquals(0.5f, state.progressFraction(75), 0.0001f)
    }

    @Test
    fun `progress is clamped and never divides by zero`() {
        val freePaid = resolveAvatarCardState(ThemeUnlockRule.Paid(price = 0), false, false, balance = 0)
        assertEquals(1f, freePaid.progressFraction(0), 0.0001f)

        val expensive = resolveAvatarCardState(paid150, false, false, balance = 0)
        assertEquals(0f, expensive.progressFraction(-50), 0.0001f)
        assertEquals(1f, expensive.progressFraction(9_999), 0.0001f)
    }

    @Test
    fun `open cards need no progress bar`() {
        assertEquals(1f, AvatarCardState.Selected.progressFraction(0), 0.0001f)
        assertEquals(1f, AvatarCardState.Unlocked.progressFraction(0), 0.0001f)
        assertEquals(1f, AvatarCardState.AvailableToBuy(150).progressFraction(0), 0.0001f)
    }

    // ---------- Флаги ----------

    @Test
    fun `locked and selected flags match the state`() {
        assertTrue(AvatarCardState.Locked(LockReason.NotEnough(150, 50)).isLocked)
        assertFalse(AvatarCardState.Unlocked.isLocked)
        assertTrue(AvatarCardState.Selected.isSelected)
        assertFalse(AvatarCardState.AvailableToBuy(150).isSelected)
    }
}
