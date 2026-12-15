package com.example.familibalance.feature.child.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.familibalance.R
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.HistoryType
import com.example.familibalance.data.model.parentGiftTypeOfOrNull
import com.example.familibalance.ui.theme.avatarFrameTypeOf
import com.example.familibalance.ui.theme.cloudAvatarTypeOf
import com.example.familibalance.ui.theme.getThemeById
import com.example.familibalance.util.SystemContent
import com.example.familibalance.util.systemTitle

/**
 * Маппинг записей истории: тип → локализованный заголовок и фильтр вкладки.
 * Вынесено из [HistoryScreen], чтобы экран оставался компактным.
 */

/**
 * Итоговая сумма сводки дневника из arg вида
 * «5×2 (+50), 4×1 (+30), 3×1 (-20)»: суммируются все знаковые
 * слагаемые в скобках. null/пустой arg → null (нечисловая запись).
 */
internal fun diarySummaryTotal(arg: String?): Int? {
    if (arg.isNullOrBlank()) return null
    var total = 0
    var found = false
    Regex("""[+-]\d+""").findAll(arg).forEach {
        total += it.value.toInt()
        found = true
    }
    return if (found) total else null
}

/** Спецификация локализованного заголовка: resId + аргументы для stringResource. resId == null → показываем title как есть. */
internal data class HistoryTitleSpec(val resId: Int?, val args: List<Any> = emptyList())

/**
 * Маппинг [HistoryData] → [HistoryTitleSpec].
 *
 * Приоритет аргумента:
 * 1. [HistoryData.arg] != null → используем его напрямую (новые записи,
 *    пользовательский контент не парсим);
 * 2. arg == null → legacy-экстракция из сохранённого title по фиксированным
 *    русским префиксам (записи, созданные до появления arg);
 * 3. type == null или неизвестный → resId = null → fallback на title.
 */
internal fun historyTitleSpec(item: HistoryData): HistoryTitleSpec {
    val title = item.title
    val arg = item.arg
    return when (item.type) {
        HistoryType.SCREEN_TIME_PURCHASE -> {
            val minutes = arg?.toIntOrNull()
                ?: title.substringAfter('(', "").substringBefore(" мин", "").toIntOrNull()
            if (minutes != null) HistoryTitleSpec(R.string.hist_screen_time_purchase, listOf(minutes))
            else HistoryTitleSpec(null)
        }
        HistoryType.STREAK_BONUS -> HistoryTitleSpec(R.string.hist_streak_bonus)
        HistoryType.ACHIEVEMENT_UNLOCKED ->
            HistoryTitleSpec(R.string.hist_achievement_unlocked, listOf(arg ?: title.removePrefix("Достижение открыто: ")))
        HistoryType.CASHOUT_GIVEN ->
            HistoryTitleSpec(R.string.hist_cashout_given, listOf(arg ?: title.substringAfter('(', "").substringBefore(')', "")))
        HistoryType.CASHOUT_REQUEST ->
            HistoryTitleSpec(R.string.hist_cashout_request, listOf(arg ?: title.substringAfter('(', "").substringBefore(')', "")))
        HistoryType.CUSTOM_QUEST_DONE ->
            HistoryTitleSpec(R.string.hist_custom_quest_done, listOf(arg ?: title.removePrefix("Квест выполнен: ")))
        HistoryType.ADMIN_REWARD ->
            if (arg != null) {
                HistoryTitleSpec(R.string.hist_admin_reward, listOf(arg))
            } else if (title.startsWith("Пополнение: ")) {
                HistoryTitleSpec(R.string.hist_admin_reward, listOf(title.removePrefix("Пополнение: ")))
            } else {
                HistoryTitleSpec(R.string.hist_admin_reward_plain)
            }
        HistoryType.ADMIN_WITHDRAW ->
            if (arg != null) {
                HistoryTitleSpec(R.string.hist_admin_withdraw, listOf(arg))
            } else if (title.startsWith("Списание: ")) {
                HistoryTitleSpec(R.string.hist_admin_withdraw, listOf(title.removePrefix("Списание: ")))
            } else {
                HistoryTitleSpec(R.string.hist_admin_withdraw_plain)
            }
        HistoryType.FINE -> {
            val discounted = title.endsWith("(Скидка 50% за честное признание)")
            // Щит честности гасит штраф целиком — в истории это видно как « -0 ₽»
            // с явной расшифровкой, иначе ребёнок видит только «0 ₽» без причины.
            val shielded = title.contains("Щит честности")
            when {
                shielded && arg != null ->
                    HistoryTitleSpec(R.string.hist_fine_shield, listOf(arg))
                shielded -> HistoryTitleSpec(R.string.hist_fine_plain_shield)
                arg != null -> {
                    val resId = if (discounted) R.string.hist_fine_discount else R.string.hist_fine
                    HistoryTitleSpec(resId, listOf(arg))
                }
                else -> {
                    val base = title.removeSuffix(" (Скидка 50% за честное признание)")
                    when {
                        base.startsWith("Штраф: ") -> {
                            val reason = base.removePrefix("Штраф: ")
                            val resId = if (discounted) R.string.hist_fine_discount else R.string.hist_fine
                            HistoryTitleSpec(resId, listOf(reason))
                        }
                        base == "Штраф от папы" || base == "Штраф от родителя" -> {
                            val resId = if (discounted) R.string.hist_fine_plain_discount else R.string.hist_fine_plain
                            HistoryTitleSpec(resId)
                        }
                        else -> HistoryTitleSpec(null)
                    }
                }
            }
        }
        HistoryType.BONUS_QUEST_APPROVED ->
            HistoryTitleSpec(R.string.hist_bonus_quest_approved, listOf(arg ?: title.removePrefix("Одобрен бонус-квест: ")))
        HistoryType.QUEST_APPROVED ->
            HistoryTitleSpec(R.string.hist_quest_approved, listOf(arg ?: title.removePrefix("Одобрен квест: ")))
        HistoryType.HONEST_APPROVED -> HistoryTitleSpec(R.string.hist_honest_approved)
        HistoryType.DIARY_GRADE_5 -> HistoryTitleSpec(R.string.hist_diary_grade5)
        HistoryType.DIARY_GRADE_4 -> HistoryTitleSpec(R.string.hist_diary_grade4)
        HistoryType.DIARY_SUMMARY ->
            HistoryTitleSpec(R.string.hist_diary_summary, listOf(arg ?: ""))
        HistoryType.QUEST_REWARD ->
            HistoryTitleSpec(R.string.hist_quest_reward, listOf(arg ?: title.removePrefix("Награда получена: ")))
        HistoryType.BONUS_QUEST_DONE ->
            HistoryTitleSpec(R.string.hist_bonus_quest_done, listOf(arg ?: title.removePrefix("Бонус-квест выполнен: ")))
        HistoryType.DREAM_SET ->
            HistoryTitleSpec(R.string.hist_dream_set, listOf(arg ?: title.removePrefix("Заложена цель: ")))
        HistoryType.DREAM_DEPOSIT ->
            HistoryTitleSpec(
                R.string.hist_dream_deposit,
                listOf(arg ?: title.removePrefix("Отложено на мечту: "))
            )
        HistoryType.DREAM_WITHDRAW ->
            HistoryTitleSpec(
                R.string.hist_dream_withdraw,
                listOf(
                    arg ?: title
                        .removePrefix("Возвращено из мечты: ")
                        .removePrefix("Возврат из мечты: ")
                )
            )
        HistoryType.DREAM_CLAIMED ->
            HistoryTitleSpec(
                R.string.hist_dream_claimed,
                listOf(arg ?: title.removePrefix("Мечта получена: "))
            )
        HistoryType.THEME_PURCHASE -> HistoryTitleSpec(R.string.hist_theme_purchase)
        HistoryType.REWARD_MULTIPLIER ->
            HistoryTitleSpec(R.string.hist_reward_multiplier, listOf(arg ?: ""))
        HistoryType.BONUS_CHEST ->
            if (arg != null) {
                HistoryTitleSpec(R.string.hist_bonus_chest_xp, listOf(arg))
            } else {
                HistoryTitleSpec(R.string.hist_bonus_chest)
            }
        HistoryType.PERFECT_DAY -> HistoryTitleSpec(R.string.hist_perfect_day)
        HistoryType.WEEKLY_LIMIT -> HistoryTitleSpec(R.string.hist_weekly_limit)
        else -> HistoryTitleSpec(null)
    }
}

/** Индексы фильтров истории — позиции чипсов в [HistoryScreen]. */
internal const val HIST_FILTER_ALL = 0
internal const val HIST_FILTER_QUESTS = 1
internal const val HIST_FILTER_ACHIEVEMENTS = 2
internal const val HIST_FILTER_SCREEN_TIME = 3
internal const val HIST_FILTER_FINES = 4
internal const val HIST_FILTER_OTHER = 5
internal const val HIST_FILTER_MANUAL = 6

/**
 * Маппинг записи истории на индекс фильтра — по [HistoryData.type],
 * а не по локализуемой строке category.
 *
 * Для legacy-записей (type == null или неизвестный тип) — fallback на
 * русскую строку category: это data-контракт старых записей, которые
 * создавались до появления поля type.
 */
internal fun historyFilterIndex(item: HistoryData): Int = when (item.type) {
    HistoryType.QUEST_REWARD, HistoryType.QUEST_APPROVED,
    HistoryType.CUSTOM_QUEST_DONE, HistoryType.BONUS_QUEST_DONE,
    HistoryType.BONUS_QUEST_APPROVED, HistoryType.DIARY_GRADE_5,
    HistoryType.DIARY_GRADE_4, HistoryType.DIARY_SUMMARY,
    HistoryType.HONEST_APPROVED -> HIST_FILTER_QUESTS
    HistoryType.ACHIEVEMENT_UNLOCKED, HistoryType.STREAK_BONUS,
    HistoryType.LEVEL_UP, HistoryType.REWARD_MULTIPLIER,
    HistoryType.BONUS_CHEST, HistoryType.PERFECT_DAY -> HIST_FILTER_ACHIEVEMENTS
    HistoryType.SCREEN_TIME_PURCHASE -> HIST_FILTER_SCREEN_TIME
    HistoryType.FINE -> HIST_FILTER_FINES
    // Ручные пополнения/списания родителя — не квесты и не штрафы:
    // показываем только в «Все» и отдельном фильтре «Ручные операции».
    HistoryType.ADMIN_REWARD, HistoryType.ADMIN_WITHDRAW -> HIST_FILTER_MANUAL
    HistoryType.CASHOUT_GIVEN, HistoryType.CASHOUT_REQUEST,
    HistoryType.DREAM_SET, HistoryType.DREAM_DEPOSIT,
    HistoryType.DREAM_WITHDRAW, HistoryType.DREAM_CLAIMED,
    HistoryType.AVATAR_PURCHASE,
    HistoryType.FRAME_PURCHASE, HistoryType.WEEKLY_LIMIT,
    HistoryType.PARENT_GIFT -> HIST_FILTER_OTHER
    else -> when (item.category) {
        "Квесты", "Дневник", "Бонус-квесты", "Кастомные квесты" -> HIST_FILTER_QUESTS
        "Достижения", "Бонусы" -> HIST_FILTER_ACHIEVEMENTS
        "Экранное время" -> HIST_FILTER_SCREEN_TIME
        "Штрафы" -> HIST_FILTER_FINES
        else -> HIST_FILTER_OTHER
    }
}

/** Локализованный заголовок записи истории; fallback — сохранённый title. */
@Composable
internal fun localizedHistoryTitle(item: HistoryData): String {
    // Покупка темы: arg хранит themeId — название резолвим через тему,
    // чтобы оно локализовалось вместе с интерфейсом.
    if (item.type == HistoryType.THEME_PURCHASE) {
        val themeTitle = item.arg?.let { id ->
            getThemeById(id).let { t ->
                if (t.titleRes != 0) stringResource(t.titleRes) else t.title
            }
        } ?: item.title.removePrefix("Покупка темы: ")
        return stringResource(R.string.hist_theme_purchase, themeTitle)
    }
    // Покупка аватара: arg хранит avatarId — название резолвим через тип.
    if (item.type == HistoryType.AVATAR_PURCHASE) {
        val avatarTitle = item.arg?.let { id ->
            stringResource(cloudAvatarTypeOf(id).titleRes)
        } ?: item.title.removePrefix("Покупка аватара: ")
        return stringResource(R.string.hist_avatar_purchase, avatarTitle)
    }
    // Покупка рамки: arg хранит frameId — название резолвим через тип.
    if (item.type == HistoryType.FRAME_PURCHASE) {
        val frameTitle = item.arg?.let { id ->
            stringResource(avatarFrameTypeOf(id).titleRes)
        } ?: item.title.removePrefix("Покупка рамки: ")
        return stringResource(R.string.hist_frame_purchase, frameTitle)
    }
    // Подарок родителю: arg хранит giftTypeId — название резолвим через тип.
    if (item.type == HistoryType.PARENT_GIFT) {
        val giftTitle = item.arg?.let { id ->
            parentGiftTypeOfOrNull(id)?.let { stringResource(it.titleRes) }
        } ?: item.title.removePrefix("Подарок родителю: ")
        return stringResource(R.string.hist_parent_gift, giftTitle)
    }
    // Повышение уровня: arg хранит имя ранга (enum) — резолвим в строку.
    if (item.type == HistoryType.LEVEL_UP) {
        val rankName = item.arg?.let { rankKey ->
            val rankRes = when (rankKey) {
                "HOME_HELPER" -> R.string.gamification_rank_helper
                "ORDER_KEEPER" -> R.string.gamification_rank_keeper
                "BALANCE_MASTER" -> R.string.gamification_rank_master
                "FAMILY_HERO" -> R.string.gamification_rank_hero
                "HOUSE_LEGEND" -> R.string.gamification_rank_legend
                else -> R.string.gamification_rank_novice
            }
            stringResource(rankRes)
        } ?: item.title
        return stringResource(R.string.hist_level_up, rankName)
    }
    val spec = historyTitleSpec(item)
    if (spec.resId == null) return item.title
    // Аргументы могут содержать системные строки (названия квестов/достижений,
    // дефолтный комментарий вывода) — переводим их; пользовательский текст
    // не совпадает с ключами и остаётся как есть.
    val args = spec.args.map { arg ->
        when {
            arg !is String -> arg
            arg == SystemContent.DEFAULT_CASHOUT_COMMENT -> stringResource(R.string.cashout_default_comment)
            else -> systemTitle(arg)
        }
    }
    return stringResource(spec.resId, *args.toTypedArray())
}
