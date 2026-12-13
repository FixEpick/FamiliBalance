package com.example.familibalance.ui.theme.avatar

import com.example.familibalance.R
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.ThemeUnlockRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit-тесты подсказок для закрытых карточек магазина стиля.
 *
 * Правило проверяем здесь, а не в UI: раньше платный аватар открывал
 * диалог всегда (и только внутри сообщал о нехватке денег), а закрытая
 * рамка в сетке вообще не открывала покупку. Теперь решение принимает
 * [unlockHint] — значит оно покрывается обычным JVM-тестом.
 */
class AvatarUnlockHintTest {

    private val achievement = ThemeUnlockRule.Achievement(
        achievementTitle = "Босс Первой Парты",
        titleRes = R.string.sys_ach_diary_10_title
    )

    @Test
    fun `free rule gives no hint`() {
        assertEquals(UnlockHint.None, unlockHint(ThemeUnlockRule.Free, balance = 0))
        assertEquals(UnlockHint.None, unlockHint(ThemeUnlockRule.Free, balance = 999))
    }

    @Test
    fun `achievement rule carries title and display name`() {
        val hint = unlockHint(achievement, balance = 999)
        assertTrue("ожидали подсказку о достижении, получили $hint", hint is UnlockHint.Achievement)
        hint as UnlockHint.Achievement
        assertEquals("Босс Первой Парты", hint.achievementTitle)
        assertEquals(R.string.sys_ach_diary_10_title, hint.titleRes)
    }

    @Test
    fun `level rule reports required level`() {
        assertEquals(
            UnlockHint.Level(25),
            unlockHint(ThemeUnlockRule.Level(minLevel = 25), balance = 0)
        )
    }

    @Test
    fun `paid rule reports missing amount`() {
        val paid = ThemeUnlockRule.Paid(price = 150)
        assertEquals(UnlockHint.NeedMore(50), unlockHint(paid, balance = 100))
        assertEquals(UnlockHint.NeedMore(1), unlockHint(paid, balance = 149))
        assertEquals(UnlockHint.NeedMore(150), unlockHint(paid, balance = 0))
    }

    @Test
    fun `paid rule allows buying when balance is enough`() {
        val paid = ThemeUnlockRule.Paid(price = 150)
        assertEquals(UnlockHint.CanBuy, unlockHint(paid, balance = 150))
        assertEquals(UnlockHint.CanBuy, unlockHint(paid, balance = 500))
    }

    @Test
    fun `negative balance still produces a hint, not a crash`() {
        // Баланс не может быть отрицательным, но правило должно быть устойчивым:
        // недостача просто вырастет на величину долга.
        assertEquals(
            UnlockHint.NeedMore(160),
            unlockHint(ThemeUnlockRule.Paid(price = 150), balance = -10)
        )
    }

    @Test
    fun `hint matches real avatar and frame rules`() {
        val robot = CloudAvatarType.ROBOT.unlockRule
        assertEquals(UnlockHint.NeedMore(150), unlockHint(robot, balance = 0))
        assertEquals(UnlockHint.CanBuy, unlockHint(robot, balance = 150))

        val astronaut = CloudAvatarType.ASTRONAUT.unlockRule
        assertTrue(unlockHint(astronaut, balance = 10_000) is UnlockHint.Achievement)
    }
}
