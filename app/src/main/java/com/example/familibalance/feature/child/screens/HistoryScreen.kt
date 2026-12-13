package com.example.familibalance.feature.child.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.*
import com.example.familibalance.data.model.*
import com.example.familibalance.data.storage.*
import com.example.familibalance.util.*
import com.example.familibalance.R
import com.example.familibalance.feature.child.QuestDeliveryScreen
import com.example.familibalance.feature.child.rememberQuestDeliveryTarget
import com.example.familibalance.feature.child.components.*
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.components.*
import com.example.familibalance.viewmodel.actions.*
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date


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
            when {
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
    HistoryType.DREAM_SET, HistoryType.AVATAR_PURCHASE,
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

/**
 * Итоговая сумма сводки дневника из arg вида
 * «5×2 (+50), 4×1 (+30), 3×1 (-20)»: суммируются все знаковые
 * слагаемые в скобках. null/пустой arg → null (нечисловая запись).
 */
private fun diarySummaryTotal(arg: String?): Int? {
    if (arg.isNullOrBlank()) return null
    var total = 0
    var found = false
    Regex("""[+-]\d+""").findAll(arg).forEach {
        total += it.value.toInt()
        found = true
    }
    return if (found) total else null
}

/** Заголовок-разделитель дня: «Сегодня»/«Вчера»/«19 ноября» (или «19 November»). */
@Composable
private fun HistoryDateHeader(date: String) {
    val parsedDate = remember(date) {
        val parts = date.split(".")
        if (parts.size == 3) {
            runCatching {
                LocalDate.of(parts[2].toInt(), parts[1].toInt(), parts[0].toInt())
            }.getOrNull()
        } else {
            null
        }
    }
    val label = when {
        parsedDate == null -> date
        parsedDate == LocalDate.now() -> stringResource(R.string.history_today)
        parsedDate == LocalDate.now().minusDays(1) -> stringResource(R.string.history_yesterday)
        else -> {
            // getBestDateTimePattern подбирает падеж месяца под локаль
            // («22 ноября» в RU, «22 November» в EN).
            // LocalConfiguration — наблюдаемое состояние: дата перерисуется при смене языка.
            val locale = LocalConfiguration.current.locales[0]
            val pattern = DateFormat.getBestDateTimePattern(locale, "dMMMM")
            SimpleDateFormat(pattern, locale).format(
                Date.from(parsedDate.atStartOfDay(ZoneId.systemDefault()).toInstant())
            )
        }
    }
    Text(
        text = label,
        color = TextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    showVerificationCard: Boolean = true
) {
    var selectedFilter by remember { mutableIntStateOf(0) }
    var showPendingSheet by remember { mutableStateOf(false) }
    // Пересъёмка квеста из BottomSheet: в rememberSaveable — только
    // String-ключ (как в TasksScreen), цель резолвится из child.
    var editingQuestKey by rememberSaveable { mutableStateOf<String?>(null) }
    val filterLabels = listOf(
        stringResource(R.string.history_filter_all),
        stringResource(R.string.history_filter_quests),
        stringResource(R.string.history_filter_achievements),
        stringResource(R.string.history_filter_screentime),
        stringResource(R.string.history_filter_fines),
        stringResource(R.string.history_filter_other),
        stringResource(R.string.history_filter_manual)
    )
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val currentChild = familyState.children[familyState.selectedChildId]
        ?: familyState.children.values.firstOrNull()
    if (currentChild == null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.admin_no_data),
                color = TextSecondary,
                fontSize = 14.sp
            )
        }
        return
    }
    val rawHistoryItems = currentChild.historyItems
    // Ключ по содержимому списка, а не по размеру: правка title/amount
    // без изменения количества записей тоже должна пересчитать фильтр.
    val historyItems = remember(rawHistoryItems) {
        rawHistoryItems.filterNot {
            it.title.startsWith("Квест на проверке:") || it.title.startsWith("Одобрен квест:") ||
                // Чисто информационные XP/множитель записи (без денежной
                // дельты) в общей ленте не показываем — они живут в
                // «Истории уровня и опыта». В historyItems остаются:
                // trimHistoryItems/derivedBalance и XP-диалог их читают.
                (it.amountValue == null &&
                    (it.type == HistoryType.REWARD_MULTIPLIER || it.type == HistoryType.BONUS_CHEST))
        }
    }

    val filteredItems = remember(selectedFilter, historyItems) {
        if (selectedFilter == HIST_FILTER_ALL) {
            historyItems
        } else {
            historyItems.filter { historyFilterIndex(it) == selectedFilter }
        }
    }

    // Группировка по дате (строка "dd.MM.yyyy") с сохранением порядка:
    // история отсортирована от новых к старым, LinkedHashMap groupBy
    // даёт группы в том же порядке.
    val groupedHistory = remember(filteredItems) {
        filteredItems.groupBy { it.date }
    }

    // Количество квестов, ожидающих проверки папой
    val pendingCount = remember(currentChild) {
        listOf(currentChild.closetStatus, currentChild.roomStatus, currentChild.diaryStatus)
            .count { it == QuestStatus.PENDING } +
            currentChild.bonusQuests.count { it.status == QuestStatus.PENDING } +
            currentChild.customQuests.count { it.status == QuestStatus.PENDING }
    }

    // Полноэкранная отправка/пересъёмка квеста из BottomSheet
    val activeEdit = rememberQuestDeliveryTarget(currentChild, editingQuestKey)
    if (activeEdit != null) {
        QuestDeliveryScreen(
            questName = activeEdit.displayName,
            rewardText = activeEdit.rewardText,
            photoRequired = activeEdit.requiresPhoto,
            initialPhotoUrl = activeEdit.initialPhotoUrl,
            initialComment = activeEdit.initialComment,
            questDescription = activeEdit.questDescription,
            onSendClick = { comment, photoUri ->
                val photoUrlStr = photoUri?.toString()
                when {
                    activeEdit.key == "closet" || activeEdit.key == "room" || activeEdit.key == "diary" -> {
                        viewModel.submitQuestForReview(currentChild.id, activeEdit.key, photoUrlStr, comment)
                    }
                    activeEdit.key.startsWith("bonus:") -> {
                        viewModel.submitBonusQuestByChild(currentChild.id, activeEdit.key.removePrefix("bonus:"), photoUri, comment)
                    }
                    activeEdit.key.startsWith("custom:") -> {
                        viewModel.submitCustomQuestPhoto(currentChild.id, activeEdit.key.removePrefix("custom:"), photoUrlStr.orEmpty(), comment)
                    }
                }
                editingQuestKey = null
            },
            onBackClick = { editingQuestKey = null },
            modifier = modifier
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showVerificationCard) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPendingSheet = true }
                        .glassCard(),
                    shape = GlassCardShape,
                    colors = CardDefaults.cardColors(containerColor = GlassBackground)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CloudGlyph(type = CloudIconType.SCREEN_TIME, size = 24.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.child_pending_title),
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (pendingCount > 0) {
                                Text(
                                    text = pluralStringResource(R.plurals.history_pending_waiting, pendingCount, pendingCount),
                                    color = StatusYellow,
                                    fontSize = 14.sp
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.child_pending_empty),
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text("›", color = TextSecondary, fontSize = 20.sp)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        item {
            // Строка фильтров с фейдом справа — намёк на горизонтальный скролл.
            Box(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filterLabels.size) { index ->
                        FilterChip(
                            selected = selectedFilter == index,
                            onClick = { selectedFilter = index },
                            label = { Text(filterLabels[index], fontSize = 14.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentColor,
                                selectedLabelColor = AccentOnColor,
                                containerColor = GlassBackground,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedFilter == index,
                                borderColor = GlassStroke,
                                selectedBorderColor = AccentColor
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(40.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, SpaceBgStart)
                            )
                        )
                )
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.history_empty_filter),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Группировка по дням: заголовок-разделитель + карточки только со временем.
            groupedHistory.forEach { (date, dayItems) ->
                item(key = "hist_header_$date") {
                    HistoryDateHeader(date = date)
                }
                items(dayItems) { item ->
                    // У сводки дневника amountValue = null (не дублировать
                    // начисления за оценки), но итог считаем из формулы в arg
                    // и показываем справа — как у остальных операций.
                    val diaryTotal = if (item.type == HistoryType.DIARY_SUMMARY) {
                        diarySummaryTotal(item.arg)
                    } else null
                    HistoryItem(
                        // При смене фильтра карточки плавно перестраиваются.
                        modifier = Modifier.animateItem(),
                        title = localizedHistoryTitle(item),
                        time = item.time,
                        amount = when {
                            item.type == HistoryType.HONEST_APPROVED ->
                                stringResource(R.string.hist_honest_amount)
                            diaryTotal != null -> RewardCurrency.localize(
                                (if (diaryTotal >= 0) "+" else "") + "$diaryTotal ₽",
                                currentChild.rewardCurrency
                            )
                            else -> RewardCurrency.localize(item.amount, currentChild.rewardCurrency)
                        },
                        isIncome = diaryTotal?.let { it >= 0 } ?: item.isIncome
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.history_version, com.example.familibalance.BuildConfig.VERSION_NAME),
                color = TextSecondary.copy(alpha = 0.5f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
            )
        }

    }
    }

    if (showPendingSheet) {
        PendingQuestsBottomSheet(
            child = currentChild,
            onDismiss = { showPendingSheet = false },
            onEditQuest = { key ->
                showPendingSheet = false
                editingQuestKey = key
            },
            viewModel = viewModel
        )
    }
}
