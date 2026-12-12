package com.example.familibalance.feature.child

import kotlinx.coroutines.delay
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.*
import com.example.familibalance.data.model.*
import com.example.familibalance.util.*
import com.example.familibalance.R
import com.example.familibalance.ui.theme.*
import com.example.familibalance.feature.child.components.*
import com.example.familibalance.ui.components.ConfettiOverlay
import com.example.familibalance.viewmodel.actions.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun MainChildScreen(
    modifier: Modifier = Modifier,
    onNavigateToTasks: () -> Unit = {},
    viewModel: MainViewModel
) {
    val dailyLimit = 90
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val isProcessingAction by viewModel.isProcessingAction.collectAsStateWithLifecycle()
    val child = familyState.children[familyState.selectedChildId]
        ?: familyState.children.values.firstOrNull()
    if (child == null) {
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
    val balance = child.balance
    val boughtMinutesToday = child.boughtMinutesToday
    val honestAdmissionStatus = child.honestAdmissionStatus

    // Геймификация: ранг, XP-прогресс и текущий множитель наград.
    val rankName = stringResource(GamificationEngine.rankTitleRes(GamificationEngine.rankForLevel(child.level)))
    val xpForNextLevel = GamificationEngine.xpToNextLevel(child.level)
    val rewardMultiplier = GamificationEngine.totalMultiplier(child.level, child.streakDays)

    // Кулдаун честного признания: 1 раз в 7 дней
    val honestCooldownDaysLeft = remember(child.lastHonestAdmissionDate) {
        val last = runCatching { LocalDate.parse(child.lastHonestAdmissionDate) }.getOrNull()
        if (last == null) 0
        // coerceIn(0,7): при откате времени last может быть «в будущем»
        // и разница стать отрицательной — не показываем >7 дней кулдауна.
        else (7 - ChronoUnit.DAYS.between(last, LocalDate.now()).toInt()).coerceIn(0, 7)
    }

    // Кулдаун смены цели-мечты: 1 раз в 7 дней (или после выполнения цели)
    val dreamCooldownDaysLeft = remember(child.dreamSetDate, child.dreamTarget) {
        if (child.dreamTarget <= 0 || child.dreamSetDate.isBlank()) 0
        else {
            val fmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")
            val last = runCatching { LocalDate.parse(child.dreamSetDate, fmt) }.getOrNull()
            if (last == null) 0
            else (7 - ChronoUnit.DAYS.between(last, LocalDate.now()).toInt()).coerceIn(0, 7)
        }
    }
    var showHonestCatScreen by remember { mutableStateOf(false) }
    var catAdmissionText by remember { mutableStateOf("") }
    var showDreamDialog by remember { mutableStateOf(false) }
    var showXpHistory by remember { mutableStateOf(false) }

    var showCashOutDialog by remember { mutableStateOf(false) }
    var showGiftsSheet by remember { mutableStateOf(false) }

    var lastRecordedDate by remember { mutableStateOf(getCurrentDateString()) }

    val currentDate = getCurrentDateString()
    LaunchedEffect(currentDate) {
        // Хронологическое сравнение: сбрасываем минуты только если текущая
        // дата строго позже последней записанной (защита от отката TZ).
        val fmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")
        val lastParsed = runCatching { LocalDate.parse(lastRecordedDate, fmt) }.getOrNull()
        val currentParsed = runCatching { LocalDate.parse(currentDate, fmt) }.getOrNull()
        if (currentParsed != null && (lastParsed == null || currentParsed.isAfter(lastParsed))) {
            viewModel.resetDailyScreenTime(child.id)
            lastRecordedDate = currentDate
        }
    }

    var showBuyTimeSheet by remember { mutableStateOf(false) }

    // Строки диалога выхода больше не нужны: выход переехал
    // в шапку ChildSection (клик по профилю).

    MainChildTopDialogs(
        child = child,
        showHonestCatScreen = showHonestCatScreen,
        catAdmissionText = catAdmissionText,
        onCatAdmissionTextChange = { catAdmissionText = it },
        onHonestSend = {
            viewModel.submitHonestAdmission(child.id, catAdmissionText)
            catAdmissionText = ""
            showHonestCatScreen = false
        },
        onHonestDismiss = { showHonestCatScreen = false },
        showDreamDialog = showDreamDialog,
        onDreamConfirm = { title, target ->
            viewModel.setDreamGoal(child.id, title, target)
            showDreamDialog = false
        },
        onDreamDismiss = { showDreamDialog = false },
        showXpHistory = showXpHistory,
        onXpHistoryDismiss = { showXpHistory = false },
        showBuyTimeSheet = showBuyTimeSheet,
        dailyLimit = dailyLimit,
        isProcessingAction = isProcessingAction,
        onBuyTime = { cost, minutes ->
            viewModel.buyScreenTime(child.id, cost, minutes)
            showBuyTimeSheet = false
        },
        onBuyTimeDismiss = { showBuyTimeSheet = false }
    )

    val animatedBalance by animateIntAsState(
        targetValue = balance,
        animationSpec = tween(500, easing = FastOutSlowInEasing)
    )

    val progressTarget = (boughtMinutesToday.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var balanceBadgePosition by remember { mutableStateOf(Offset.Zero) }
    var activeCoinFlights by remember { mutableStateOf<List<CoinFlightData>>(emptyList()) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    // Level-up из ViewModel: конфетти + фанфара (8-bit level_up).
    val levelUpEvent by viewModel.levelUpEvent.collectAsStateWithLifecycle()
    LaunchedEffect(levelUpEvent) {
        if (levelUpEvent != null) {
            confettiTrigger++
            FeedbackManager.playLevelUp(context, haptic)
            viewModel.consumeLevelUpEvent()
        }
    }

    // Подарок родителю отправлен: 8-битный звук монетки + конфетти.
    val parentGiftEvent by viewModel.parentGiftEvent.collectAsStateWithLifecycle()
    LaunchedEffect(parentGiftEvent) {
        if (parentGiftEvent != null) {
            confettiTrigger++
            FeedbackManager.playCoin(context, haptic)
            viewModel.consumeParentGiftEvent()
        }
    }
    // Текст Toast для не-composable лямбды — вычисляем здесь.
    val parentGiftNoFundsText = stringResource(R.string.child_parent_gift_no_funds)

    LaunchedEffect(confettiTrigger) {
        if (confettiTrigger > 0) {
            delay(2500)
            confettiTrigger = 0
        }
    }

    val triggerCoinFlight: (Offset, () -> Unit) -> Unit = { buttonOffset, onComplete ->
        confettiTrigger++
        FeedbackManager.playLevelUp(context, haptic)

        lateinit var flight: CoinFlightData
        flight = CoinFlightData(
            startX = if (buttonOffset != Offset.Zero) buttonOffset.x else 200f,
            startY = if (buttonOffset != Offset.Zero) buttonOffset.y else 500f,
            onFinished = {
                onComplete()
                activeCoinFlights = activeCoinFlights.filter { it != flight }
            }
        )
        activeCoinFlights = activeCoinFlights + flight
    }

    val todayTasks = buildTodayTasks(child)

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 36.dp, top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            // Панель отладки — только для встроенного тестового профиля.
            if (child.isSandbox) {
                item {
                    SandboxDebugPanel(child = child, viewModel = viewModel)
                }
            }

            // ================= БЛОК 1: КАРТОЧКА БАЛАНСА =================
            item {
                BalanceCard(
                    animatedBalance = animatedBalance,
                    onBadgePositioned = { balanceBadgePosition = it },
                    onCashOutClick = { showCashOutDialog = true },
                    cashoutEnabled = !child.cashoutRequests.any {
                        it.status == CashoutStatus.PENDING || it.status == CashoutStatus.REJECTED
                    },
                    level = child.level,
                    rankName = rankName,
                    xpIntoLevel = child.xp,
                    xpForNext = xpForNextLevel,
                    multiplier = rewardMultiplier,
                    streakDays = child.streakDays,
                    onLevelClick = { showXpHistory = true }
                )
            }

            item {
                StreakStrip(
                    streakDays = child.streakDays,
                    lastStreakDate = child.lastStreakDate,
                    perfectDaysStreak = child.perfectDaysStreak,
                    onCheckIn = {
                        FeedbackManager.playCoin(context, haptic)
                        confettiTrigger++
                        viewModel.checkInStreak(child.id)
                    }
                )
            }

            if (child.streakBonusMessage.isNotEmpty()) {
                item {
                    StreakBonusBanner(
                        message = RewardCurrency.localize(child.streakBonusMessage, child.rewardCurrency),
                        onDismiss = { viewModel.dismissStreakBonus(child.id) }
                    )
                }
            }

            if (child.cashoutRequests.any {
                    it.status == CashoutStatus.PENDING || it.status == CashoutStatus.REJECTED
                }
            ) {
                item {
                    CashoutStatusSection(
                        cashoutRequests = child.cashoutRequests,
                        onDismissRejected = { requestId ->
                            viewModel.dismissRejectedCashoutRequest(child.id, requestId)
                        }
                    )
                }
            }

            item {
                TodayTasksSection(
                    tasks = todayTasks,
                    onTaskClick = { onNavigateToTasks() },
                    onClaim = { task ->
                        when {
                            task.key == "closet" -> triggerCoinFlight(Offset.Zero) {
                                viewModel.claimQuestReward(child.id, "closet")
                            }
                            task.key == "room" -> triggerCoinFlight(Offset.Zero) {
                                viewModel.claimQuestReward(child.id, "room")
                            }
                            task.key == "diary" -> triggerCoinFlight(Offset.Zero) {
                                viewModel.claimQuestReward(child.id, "diary")
                            }
                            task.key.startsWith("bonus:") -> triggerCoinFlight(Offset.Zero) {
                                viewModel.claimBonusQuestReward(child.id, task.key.removePrefix("bonus:"))
                            }
                            task.key.startsWith("custom:") -> triggerCoinFlight(Offset.Zero) {
                                viewModel.claimCustomQuestReward(child.id, task.key.removePrefix("custom:"))
                            }
                        }
                    },
                    onAllTasksClick = onNavigateToTasks
                )
            }

            item {
                HomeSectionHeader(title = stringResource(R.string.home_goals_title))
            }

            item {
                if (child.dreamTarget > 0) {
                    DreamGoalCard(
                        dreamTitle = child.dreamTitle,
                        dreamTarget = child.dreamTarget,
                        balance = balance,
                        isProcessingAction = isProcessingAction,
                        cooldownDaysLeft = dreamCooldownDaysLeft,
                        onEdit = { showDreamDialog = true },
                        onClaim = {
                            triggerCoinFlight(Offset.Zero) {
                                viewModel.claimDreamGoal(child.id)
                            }
                        }
                    )
                } else {
                    DreamGoalEmptyCard(onClick = { showDreamDialog = true })
                }
            }

            // ================= БЛОК 3: ЭКРАННОЕ ВРЕМЯ =================
            item {
                ScreenTimeCard(
                    boughtMinutesToday = boughtMinutesToday,
                    dailyLimit = dailyLimit,
                    progress = animatedProgress,
                    canBuyTime = balance > 0 && boughtMinutesToday < dailyLimit,
                    onBuyTime = {
                        FeedbackManager.playClick(context, haptic)
                        showBuyTimeSheet = true
                    }
                )
            }

            item {
                HomeSectionHeader(title = stringResource(R.string.home_more_title))
            }

            // ================= БЛОК 5: ЧЕСТНОЕ ПРИЗНАНИЕ (только когда активно) =================
            // На кулдауне и после применения скидки кнопка не занимает место —
            // показываем её только когда функция доступна, есть что забрать
            // или уже заработаны жетоны честности (счётчик виден всегда).
            if (honestCooldownDaysLeft <= 0 || honestAdmissionStatus == QuestStatus.READY_TO_CLAIM || child.honestyTokens > 0 || child.honestyShields > 0) {
                item {
                    HonestCatEntry(
                        status = honestAdmissionStatus,
                        cooldownDaysLeft = honestCooldownDaysLeft,
                        onOpen = { showHonestCatScreen = true },
                        honestyTokens = child.honestyTokens,
                        honestyShields = child.honestyShields
                    )
                }
            }

            item {
                ParentGiftEntry(
                    balance = child.balance,
                    onOpen = { showGiftsSheet = true }
                )
            }
        }

        CoinFlightOverlay(
            flights = activeCoinFlights,
            badgePosition = balanceBadgePosition,
            onFlightFinished = { flight ->
                flight.onFinished()
            }
        )
        if (confettiTrigger > 0) {
            ConfettiOverlay(trigger = confettiTrigger, modifier = Modifier.fillMaxSize())
        }
    }

    MainChildBottomDialogs(
        child = child,
        showCashOutDialog = showCashOutDialog,
        isProcessingAction = isProcessingAction,
        onCashOutSubmit = { amount, comment ->
            viewModel.createCashoutRequest(amount, comment)
            showCashOutDialog = false
        },
        onCashOutDismiss = { showCashOutDialog = false },
        showGiftsSheet = showGiftsSheet,
        onGiftsDismiss = { showGiftsSheet = false },
        onSendGift = { gift ->
            if (!viewModel.sendParentGift(child.id, gift.name)) {
                android.widget.Toast.makeText(
                    context,
                    parentGiftNoFundsText,
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        },
        onInsufficientFunds = {
            android.widget.Toast.makeText(
                context,
                parentGiftNoFundsText,
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    )
}
