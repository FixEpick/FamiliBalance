package com.example.familibalance.ui.theme.avatar

import androidx.annotation.StringRes
import com.example.familibalance.ui.theme.ThemeUnlockRule

/**
 * Что показать ребёнку при тапе по закрытой карточке в магазине стиля.
 *
 * Логика подсказки вынесена из UI в чистую функцию [unlockHint]:
 * раньше правила были размазаны по двум экранам, из-за чего платная
 * рамка в сетке вообще не открывала покупку, а аватар сообщал о цене
 * только после открытия диалога.
 */
sealed interface UnlockHint {
    /** Открывается за достижение — показываем его название. */
    data class Achievement(
        val achievementTitle: String,
        @StringRes val titleRes: Int
    ) : UnlockHint

    /** Платное, и монет не хватает: [missing] — сколько ₽ добрать. */
    data class NeedMore(val missing: Int) : UnlockHint

    /** Открывается автоматически с уровня [minLevel]. */
    data class Level(val minLevel: Int) : UnlockHint

    /** Монет хватает — можно сразу открывать диалог подтверждения. */
    data object CanBuy : UnlockHint

    /** Подсказывать нечего. */
    data object None : UnlockHint
}

/**
 * Подсказка для закрытого элемента.
 *
 * [balance] — текущий баланс ребёнка: для платных правил он определяет,
 * хватает ли денег ([UnlockHint.CanBuy]) или сколько не хватает
 * ([UnlockHint.NeedMore]).
 */
fun unlockHint(rule: ThemeUnlockRule, balance: Int): UnlockHint = when (rule) {
    is ThemeUnlockRule.Free -> UnlockHint.None
    is ThemeUnlockRule.Achievement ->
        UnlockHint.Achievement(rule.achievementTitle, rule.titleRes)
    is ThemeUnlockRule.Level -> UnlockHint.Level(rule.minLevel)
    is ThemeUnlockRule.Paid -> {
        val missing = rule.price - balance
        if (missing > 0) UnlockHint.NeedMore(missing) else UnlockHint.CanBuy
    }
}
