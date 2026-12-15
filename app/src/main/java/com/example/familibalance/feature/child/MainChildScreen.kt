package com.example.familibalance.feature.child

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.model.CashoutStatus
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.data.model.getAchievements
import com.example.familibalance.feature.child.components.AchievementsPreviewSection
import com.example.familibalance.feature.child.components.BalanceCard
import com.example.familibalance.feature.child.components.CashoutStatusSection
import com.example.familibalance.feature.child.components.ChildHomeGoalsSection
import com.example.familibalance.feature.child.components.ChildHomeMoreSection
import com.example.familibalance.feature.child.components.CoinFlightOverlay
import com.example.familibalance.feature.child.components.DreamGoalMode
import com.example.familibalance.feature.child.components.SandboxDebugPanel
import com.example.familibalance.feature.child.components.StreakBonusBanner
import com.example.familibalance.feature.child.components.StreakFlameCard
import com.example.familibalance.feature.child.components.StyleShopShortcut
import com.example.familibalance.feature.child.components.TodayTasksSection
import com.example.familibalance.feature.child.components.buildTodayTasks
import com.example.familibalance.ui.components.ChildHomeSkeleton
import com.example.familibalance.ui.components.ConfettiOverlay
import com.example.familibalance.ui.components.StyleShopTab
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.FramePreviewState
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.GamificationEngine
import com.example.familibalance.util.RewardCurrency
import com.example.familibalance.util.ScreenTimeTariffs
import com.example.familibalance.viewmodel.actions.checkInStreak
import com.example.familibalance.viewmodel.actions.claimAchievementReward
import com.example.familibalance.viewmodel.actions.claimBonusQuestReward
import com.example.familibalance.viewmodel.actions.claimCustomQuestReward
import com.example.familibalance.viewmodel.actions.claimDreamGoal
import com.example.familibalance.viewmodel.actions.claimQuestReward
import com.example.familibalance.viewmodel.actions.dismissRejectedCashoutRequest
import com.example.familibalance.viewmodel.actions.migrateDreamSavingsIfNeeded

/**
 * Главный экран ребёнка: hero-карточка с аватаром и балансом,
 * компактный стрик, задания на сегодня, цели, достижения и магазин стиля.
 */
@Composable
fun MainChildScreen(
    modifier: Modifier = Modifier,
    onNavigateToTasks: () -> Unit = {},
    /** Переход сразу к конкретному заданию (ключ из TodayTaskItem.key). */
    onOpenTask: (String) -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onOpenStyleShop: (StyleShopTab) -> Unit = {},
    viewModel: MainViewModel
) {
    val dailyLimit = ScreenTimeTariffs.DAILY_LIMIT_MINUTES
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val isProcessingAction by viewModel.isProcessingAction.collectAsStateWithLifecycle()
    val child = familyState.children[familyState.selectedChildId]
        ?: familyState.children.values.firstOrNull()
    if (child == null) {
        // Данные ещё не пришли (холодный старт, синхронизация): показываем
        // скелетон экрана вместо текста «Нет данных» — сразу видно,
        // что приложение работает, а не сломалось.
        Box(modifier = modifier.fillMaxSize()) {
            ChildHomeSkeleton(modifier = Modifier.align(Alignment.TopCenter))
        }
        return
    }

    val balance = child.balance
    val boughtMinutesToday = child.boughtMinutesToday
    val honestAdmissionStatus = child.honestAdmissionStatus
    // Правило: одна активная заявка на вывод. Отклонённые не блокируют новую.
    val hasPendingCashout = child.cashoutRequests.any { it.status == CashoutStatus.PENDING }

    val xpForNextLevel = GamificationEngine.xpToNextLevel(child.level)
    val rewardMultiplier = GamificationEngine.totalMultiplier(child.level, child.streakDays)

    val honestCooldownDaysLeft = remember(child.lastHonestAdmissionDate) {
        honestCooldownDaysLeft(child.lastHonestAdmissionDate)
    }
    val dreamCooldownDaysLeft = remember(child.dreamSetDate, child.dreamTarget) {
        dreamCooldownDaysLeft(child.dreamSetDate, child.dreamTarget)
    }

    val dialogs = remember { MainChildDialogState() }

    DailyScreenTimeResetEffect(viewModel, child.id)

    // Одноразовая миграция старого прогресса цели на копилку
    // (идемпотентно: подробности в migrateDreamSavingsIfNeeded).
    LaunchedEffect(child.id, child.dreamTarget, child.dreamSaved, child.balance) {
        viewModel.migrateDreamSavingsIfNeeded(child.id)
    }

    MainChildTopDialogHost(
        child = child,
        viewModel = viewModel,
        dialogs = dialogs,
        isProcessingAction = isProcessingAction,
        dailyLimit = dailyLimit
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
    val effects = rememberChildHomeEffects(viewModel, context, haptic)
    val parentGiftNoFundsText = stringResource(R.string.child_parent_gift_no_funds)

    val todayTasks = buildTodayTasks(child)
    val achievements = remember(child) { getAchievements(child) }
    // Блок достижений на главной показываем только когда есть что забрать.
    val claimableAchievementItems = remember(achievements) { claimableAchievements(achievements) }
    // Без remember: тема должна читаться из актуального состояния
    // при каждой рекомпозиции (в т.ч. после live-превью).
    val selectedTheme = AllAppThemes.firstOrNull { it.id == child.selectedThemeId }
        ?: AllAppThemes.first()
    val showHonesty = honestCooldownDaysLeft <= 0 ||
        honestAdmissionStatus == QuestStatus.READY_TO_CLAIM ||
        child.honestyTokens > 0 ||
        child.honestyShields > 0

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
            if (child.isSandbox) {
                item(key = "sandbox") { SandboxDebugPanel(child = child, viewModel = viewModel) }
            }

            item(key = "balance") {
                BalanceCard(
                    animatedBalance = animatedBalance,
                    onBadgePositioned = { effects.updateBadgePosition(it) },
                    onCashOutClick = { dialogs.showCashOutDialog = true },
                    cashoutEnabled = !hasPendingCashout,
                    cashoutPending = hasPendingCashout,
                    avatarId = child.avatar,
                    // Живой предпросмотр рамки из магазина важнее сохранённого выбора.
                    frameId = FramePreviewState.previewFrameId ?: child.selectedFrameId,
                    level = child.level,
                    xpIntoLevel = child.xp,
                    xpForNext = xpForNextLevel,
                    multiplier = rewardMultiplier,
                    onLevelClick = { dialogs.showXpHistory = true }
                )
            }

            item(key = "streak") {
                StreakFlameCard(
                    streakDays = child.streakDays,
                    lastStreakDate = child.lastStreakDate,
                    onCheckIn = {
                        FeedbackManager.playCoin(context, haptic)
                        effects.launchConfetti()
                        viewModel.checkInStreak(child.id)
                    }
                )
            }

            if (child.streakBonusMessage.isNotEmpty()) {
                item(key = "streakBonus") {
                    StreakBonusBanner(
                        message = RewardCurrency.localize(child.streakBonusMessage, child.rewardCurrency),
                        onDismiss = { viewModel.dismissStreakBonus(child.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            if (child.cashoutRequests.any {
                    it.status == CashoutStatus.PENDING || it.status == CashoutStatus.REJECTED
                }
            ) {
                item(key = "cashout") {
                    CashoutStatusSection(
                        modifier = Modifier.animateItem(),
                        cashoutRequests = child.cashoutRequests,
                        onDismissRejected = { requestId ->
                            viewModel.dismissRejectedCashoutRequest(child.id, requestId)
                        }
                    )
                }
            }

            item(key = "todayTasks") {
                TodayTasksSection(
                    modifier = Modifier.animateItem(),
                    tasks = todayTasks,
                    onTaskClick = { task -> onOpenTask(task.key) },
                    onClaim = { task ->
                        when {
                            task.key == "closet" -> effects.triggerCoinFlight(Offset.Zero) {
                                viewModel.claimQuestReward(child.id, "closet")
                            }
                            task.key == "room" -> effects.triggerCoinFlight(Offset.Zero) {
                                viewModel.claimQuestReward(child.id, "room")
                            }
                            task.key == "diary" -> effects.triggerCoinFlight(Offset.Zero) {
                                viewModel.claimQuestReward(child.id, "diary")
                            }
                            task.key.startsWith("bonus:") -> effects.triggerCoinFlight(Offset.Zero) {
                                viewModel.claimBonusQuestReward(child.id, task.key.removePrefix("bonus:"))
                            }
                            task.key.startsWith("custom:") -> effects.triggerCoinFlight(Offset.Zero) {
                                viewModel.claimCustomQuestReward(child.id, task.key.removePrefix("custom:"))
                            }
                        }
                    },
                    onAllTasksClick = onNavigateToTasks
                )
            }

            item(key = "goals") {
                ChildHomeGoalsSection(
                    modifier = Modifier.animateItem(),
                    dreamTitle = child.dreamTitle,
                    dreamTarget = child.dreamTarget,
                    dreamSaved = child.dreamSaved,
                    isProcessingAction = isProcessingAction,
                    dreamCooldownDaysLeft = dreamCooldownDaysLeft,
                    boughtMinutesToday = boughtMinutesToday,
                    dailyLimit = dailyLimit,
                    screenTimeProgress = { animatedProgress },
                    canBuyTime = balance > 0 && boughtMinutesToday < dailyLimit,
                    onEditDream = { dialogs.showDreamDialog = true },
                    onDepositDream = { dialogs.openDreamSheet(DreamGoalMode.DEPOSIT) },
                    onWithdrawDream = { dialogs.openDreamSheet(DreamGoalMode.WITHDRAW) },
                    onClaimDream = {
                        effects.triggerCoinFlight(Offset.Zero) { viewModel.claimDreamGoal(child.id) }
                    },
                    onBuyTime = { dialogs.showBuyTimeSheet = true }
                )
            }

            if (claimableAchievementItems.isNotEmpty()) {
                item(key = "achievementsPreview") {
                    AchievementsPreviewSection(
                        modifier = Modifier.animateItem(),
                        achievements = claimableAchievementItems,
                        onOpenAll = onNavigateToAchievements,
                        onClaim = { item ->
                            if (item.id.isNotBlank()) {
                                effects.triggerCoinFlight(Offset.Zero) {
                                    viewModel.claimAchievementReward(child.id, item.id)
                                }
                            }
                        }
                    )
                }
            }

            item(key = "styleShop") {
                StyleShopShortcut(
                    modifier = Modifier.animateItem(),
                    themeTitle = if (selectedTheme.titleRes != 0) {
                        stringResource(selectedTheme.titleRes)
                    } else {
                        selectedTheme.title
                    },
                    onOpenThemes = { onOpenStyleShop(StyleShopTab.THEMES) }
                )
            }

            item(key = "more") {
                ChildHomeMoreSection(
                    modifier = Modifier.animateItem(),
                    showHonesty = showHonesty,
                    honestyStatus = honestAdmissionStatus,
                    honestCooldownDaysLeft = honestCooldownDaysLeft,
                    honestyTokens = child.honestyTokens,
                    honestyShields = child.honestyShields,
                    balance = balance,
                    onOpenHonesty = { dialogs.showHonestCat = true },
                    onOpenGifts = { dialogs.showGiftsSheet = true }
                )
            }
        }

        CoinFlightOverlay(
            flights = effects.activeCoinFlights,
            // Обычное поле, а не state: читается только при появлении полёта
            // и не инвалидирует экран на каждом кадре прокрутки.
            badgePosition = effects.balanceBadgePosition.value,
            onFlightFinished = { flight -> flight.onFinished() }
        )
        if (effects.confettiTrigger > 0) {
            ConfettiOverlay(trigger = effects.confettiTrigger, modifier = Modifier.fillMaxSize())
        }
    }

    MainChildBottomDialogHost(
        child = child,
        viewModel = viewModel,
        dialogs = dialogs,
        isProcessingAction = isProcessingAction,
        giftNoFundsText = parentGiftNoFundsText,
        onToast = { text ->
            android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
        }
    )
}
