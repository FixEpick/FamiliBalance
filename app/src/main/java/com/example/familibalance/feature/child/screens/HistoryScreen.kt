package com.example.familibalance.feature.child.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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


/** Маппинг записей истории и сводка дневника — см. HistoryEntryMapping.kt. */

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
                        FixIcon(type = FixIconType.SCREEN_TIME, size = 24.dp)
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
            // Строка фильтров: горизонтальные contentPadding, чтобы крайние
            // чипсы не подрезались у границ экрана; градиент справа —
            // только когда список реально можно прокрутить дальше.
            val filterListState = rememberLazyListState()
            val canScrollForward by remember(filterListState) {
                derivedStateOf { filterListState.canScrollForward }
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    state = filterListState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(start = 4.dp, end = 44.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(
                        items = filterLabels,
                        key = { index, _ -> "history_filter_$index" },
                        contentType = { _, _ -> "history_filter" }
                    ) { index, label ->
                        FilterChip(
                            selected = selectedFilter == index,
                            onClick = { selectedFilter = index },
                            label = { Text(label, fontSize = 14.sp, maxLines = 1) },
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
                if (canScrollForward) {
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
        }

        if (filteredItems.isEmpty()) {
            item {
                // Заглушка по центру доступной области + контрастный текст:
                // раньше она «тонула» внизу экрана мелким серым.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillParentMaxHeight(0.55f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Приглушаем прозрачностью: иконка набора не перекрашивается.
                        FixIcon(
                            type = FixIconType.TAB_HISTORY,
                            size = 40.dp,
                            alpha = 0.55f
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.history_empty_filter),
                            color = TextPrimary.copy(alpha = 0.85f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Группировка по дням: заголовок-разделитель + карточки только со временем.
            groupedHistory.forEach { (date, dayItems) ->
                item(key = "hist_header_$date") {
                    HistoryDateHeader(date = date)
                }
                // У записи истории нет id: ключ — дата+время+тип+индекс.
                // Индекс в конце гарантирует уникальность при совпадении времени.
                itemsIndexed(
                    items = dayItems,
                    key = { index, item ->
                        "${item.date}|${item.time}|${item.type ?: item.title}|$index"
                    },
                    // Записи одного типа переиспользуют слоты при скролле.
                    contentType = { _, item -> item.type ?: item.title }
                ) { _, item ->
                    // У сводки дневника amountValue = null (не дублировать
                    // начисления за оценки), но итог считаем из формулы в arg
                    // и показываем справа — как у остальных операций.
                    val diaryTotal = if (item.type == HistoryType.DIARY_SUMMARY) {
                        diarySummaryTotal(item.arg)
                    } else null
                    val title = localizedHistoryTitle(item)
                    val amountText = when {
                        item.type == HistoryType.HONEST_APPROVED ->
                            stringResource(R.string.hist_honest_amount)
                        diaryTotal != null -> RewardCurrency.localize(
                            (if (diaryTotal >= 0) "+" else "") + "$diaryTotal ₽",
                            currentChild.rewardCurrency
                        )
                        else -> RewardCurrency.localize(item.amount, currentChild.rewardCurrency)
                    }
                    val isIncome = diaryTotal?.let { it >= 0 } ?: item.isIncome
                    val details = item.details
                    if (!details.isNullOrEmpty()) {
                        // Дневник: одна строка с итогом + раскрытие «что за что».
                        HistoryItemExpandable(
                            modifier = Modifier.animateItem(),
                            title = title,
                            time = item.time,
                            amount = amountText,
                            isIncome = isIncome,
                            details = details
                        )
                    } else {
                        HistoryItem(
                            // При смене фильтра карточки плавно перестраиваются.
                            modifier = Modifier.animateItem(),
                            title = title,
                            time = item.time,
                            amount = amountText,
                            isIncome = isIncome
                        )
                    }
                }
            }
        }

        item {
            // Версия приложения — аккуратная служебная строка внизу
            // с разделителем, а не мелкий полупрозрачный текст в ленте.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                HorizontalDivider(color = GlassStroke, thickness = 1.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.history_version, com.example.familibalance.BuildConfig.VERSION_NAME),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
