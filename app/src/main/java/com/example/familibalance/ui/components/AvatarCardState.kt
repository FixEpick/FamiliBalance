package com.example.familibalance.ui.components

import androidx.annotation.StringRes
import com.example.familibalance.ui.theme.ThemeUnlockRule

/**
 * Визуальное состояние карточки аватара в сетке 3×3.
 *
 * Раньше карточка принимала три независимых флага (`isSelected`,
 * `isUnlocked`, `canAfford`) и сама решала, что рисовать. Из-за этого
 * состояние «куплен, но денег всё равно не хватает» было выразимо,
 * но бессмысленно, а добавлять четвёртое состояние (например,
 * «покупка в процессе») приходилось через новые булевы флаги.
 *
 * Теперь состояние — явная модель, а переход из правил разблокировки
 * в состояние — чистая функция [resolveAvatarCardState], покрытая
 * юнит-тестами (`AvatarCardStateTest`).
 */
sealed interface AvatarCardState {

    /** Активный аватар: зелёная галочка, подъём и мягкое свечение. */
    data object Selected : AvatarCardState

    /** Куплен/открыт, но не выбран: обычная карточка, тап = выбрать. */
    data object Unlocked : AvatarCardState

    /** Закрыт, но монет хватает: приглашение к покупке без замка. */
    data class AvailableToBuy(val price: Int) : AvatarCardState

    /** Недоступен: не хватает монет, нужно достижение или уровень. */
    data class Locked(val reason: LockReason) : AvatarCardState
}

/** Почему карточка закрыта — от этого зависит иконка и подпись. */
sealed interface LockReason {

    /** Не хватает монет: показываем цену, дефицит и прогресс накопления. */
    data class NotEnough(val price: Int, val missing: Int) : LockReason

    /** Открывается за достижение — показываем его название. */
    data class Achievement(
        val achievementTitle: String,
        @StringRes val titleRes: Int
    ) : LockReason

    /** Открывается автоматически с уровня [minLevel]. */
    data class Level(val minLevel: Int) : LockReason
}

/** Закрытая карточка: нет смысла показывать на ней цену как приглашение. */
val AvatarCardState.isLocked: Boolean
    get() = this is AvatarCardState.Locked

/** Активный аватар: единственная карточка сетки, которой разрешено свечение. */
val AvatarCardState.isSelected: Boolean
    get() = this is AvatarCardState.Selected

/**
 * Разрешение состояния карточки.
 *
 * Порядок важен: выбранный аватар всегда открыт (иначе профиль мог бы
 * остаться с «выбранным, но закрытым» персонажем после смены правил),
 * а закрытое платное сначала проверяет баланс — и только потом
 * превращается в «не хватает».
 */
fun resolveAvatarCardState(
    rule: ThemeUnlockRule,
    isUnlocked: Boolean,
    isSelected: Boolean,
    balance: Int
): AvatarCardState {
    if (isSelected) return AvatarCardState.Selected
    if (isUnlocked) return AvatarCardState.Unlocked
    return when (rule) {
        is ThemeUnlockRule.Free -> AvatarCardState.Unlocked
        is ThemeUnlockRule.Paid -> if (balance >= rule.price) {
            AvatarCardState.AvailableToBuy(rule.price)
        } else {
            AvatarCardState.Locked(
                LockReason.NotEnough(price = rule.price, missing = rule.price - balance)
            )
        }
        is ThemeUnlockRule.Achievement -> AvatarCardState.Locked(
            LockReason.Achievement(rule.achievementTitle, rule.titleRes)
        )
        is ThemeUnlockRule.Level -> AvatarCardState.Locked(LockReason.Level(rule.minLevel))
    }
}

/**
 * Доля накопленного для полосы прогресса под ценой (0..1).
 *
 * Для всего, что не требует накоплений, возвращает 1 — полосы не будет.
 */
fun AvatarCardState.progressFraction(balance: Int): Float = when (this) {
    is AvatarCardState.Locked -> when (val r = reason) {
        is LockReason.NotEnough -> if (r.price <= 0) {
            1f
        } else {
            (balance.toFloat() / r.price).coerceIn(0f, 1f)
        }
        else -> 1f
    }
    else -> 1f
}
