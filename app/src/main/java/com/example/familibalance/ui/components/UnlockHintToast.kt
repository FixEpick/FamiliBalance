package com.example.familibalance.ui.components

import android.content.Context
import android.widget.Toast
import com.example.familibalance.R
import com.example.familibalance.ui.theme.avatar.UnlockHint

/**
 * Единая реакция на тап по закрытой карточке в магазине стиля.
 *
 * Раньше правила жили в двух экранах по-разному: аватар за достижение
 * показывал Toast, платный сразу открывал диалог (и только там сообщал
 * о нехватке денег), а закрытая рамка в сетке не открывала покупку вовсе.
 *
 * Теперь логика одна на оба экрана и опирается на [UnlockHint]:
 * хватает монет — сразу диалог покупки ([UnlockHint.CanBuy] → [onCanBuy]),
 * иначе короткая подсказка: сколько ₽ добрать, какое нужно достижение
 * или с какого уровня откроется.
 */
internal fun showUnlockHint(
    context: Context,
    hint: UnlockHint,
    onCanBuy: () -> Unit
) {
    when (hint) {
        is UnlockHint.CanBuy -> onCanBuy()

        is UnlockHint.NeedMore -> toast(
            context,
            context.getString(R.string.unlock_need_more, hint.missing)
        )

        is UnlockHint.Achievement -> toast(
            context,
            context.getString(
                R.string.avatar_locked_hint_ach,
                context.getString(hint.titleRes)
            )
        )

        is UnlockHint.Level -> toast(
            context,
            context.getString(R.string.frame_level_req, hint.minLevel)
        )

        UnlockHint.None -> Unit
    }
}

private fun toast(context: Context, text: String) {
    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}
