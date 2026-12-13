package com.example.familibalance.feature.admin

import com.example.familibalance.feature.child.screens.*
import com.example.familibalance.feature.admin.verification.VerificationAdminContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.familibalance.navigation.AdminAchievementsEditorRoute
import com.example.familibalance.navigation.AdminAchievementsRoute
import com.example.familibalance.navigation.AdminHistoryRoute
import com.example.familibalance.navigation.AdminProgressRoute
import com.example.familibalance.navigation.AdminQuestsEditorRoute
import com.example.familibalance.navigation.AdminSettingsRoute
import com.example.familibalance.navigation.AdminVerificationRoute
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import com.example.familibalance.R
import com.example.familibalance.MainViewModel
import com.example.familibalance.ui.theme.*
import com.example.familibalance.*
import com.example.familibalance.data.model.*
import com.example.familibalance.data.push.PushNavBus
import com.example.familibalance.data.push.PushChannels
import com.example.familibalance.data.push.rememberPushPermissionRequester
import com.example.familibalance.data.supabase.SupabaseManager
import com.example.familibalance.util.*
import com.example.familibalance.viewmodel.actions.*
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onEnterChildMode: (String) -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val parentPanelDesc = stringResource(R.string.a11y_parent_panel)
    val adminNavController = rememberNavController()
    var showCashOutDialog by remember { mutableStateOf(false) }
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val isSynced by viewModel.isSynced.collectAsStateWithLifecycle()
    val isProcessingAction by viewModel.isProcessingAction.collectAsStateWithLifecycle()

    // uid текущего родителя из сессии Supabase — для изоляции детей в админке
    val currentUid by produceState<String?>(initialValue = null) {
        val auth = SupabaseManager.client?.auth ?: return@produceState
        auth.sessionStatus.collect { status ->
            value = (status as? SessionStatus.Authenticated)?.session?.user?.id
        }
    }

    // Показываем только детей, привязанных к текущему родителю.
    // Гость (uid == null) видит всех — как раньше.
    // Режим бенчмарка: Supabase-сессии родителя нет, показываем
    // всех тестовых детей независимо от uid.
    val rawVisibleChildren = if (
        com.example.familibalance.util.BenchmarkSession.adminRequested || currentUid == null
    ) {
        familyState.children.values.toList()
    } else {
        // Тестовый профиль (isSandbox) — локальный, parentUserId пуст:
        // показываем его всегда, чтобы родитель мог переключаться на него.
        familyState.children.values.filter {
            it.parentUserId == currentUid || it.isSandbox
        }
    }
    val visibleChildren = rawVisibleChildren.filter { it.status != "pending" }

    val child = visibleChildren.firstOrNull { it.id == familyState.selectedChildId }
        ?: visibleChildren.firstOrNull()
        ?: ChildProfileState(id = "user_1", name = stringResource(R.string.child_player_role), avatar = "🧒")

    var isRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isSynced) {
        if (isSynced) isRefreshing = false
    }
    // Страховка от «вечного» индикатора: forceSync() асинхронный,
    // а isSynced (StateFlow) не эмитит, если значение не изменилось
    // (всё уже синхронизировано или офлайн). Сбрасываем по таймауту.
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(15_000)
            isRefreshing = false
        }
    }

    val navBackStackEntry by adminNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val selectedTabRoute = when {
        currentDestination?.hasRoute<AdminProgressRoute>() == true -> AdminProgressRoute
        currentDestination?.hasRoute<AdminAchievementsRoute>() == true -> AdminAchievementsRoute
        currentDestination?.hasRoute<AdminHistoryRoute>() == true -> AdminHistoryRoute
        currentDestination?.hasRoute<AdminSettingsRoute>() == true ||
            currentDestination?.hasRoute<AdminQuestsEditorRoute>() == true ||
            currentDestination?.hasRoute<AdminAchievementsEditorRoute>() == true -> AdminSettingsRoute
        else -> AdminVerificationRoute
    }

    val tabs = listOf(
        AdminTab(AdminScreenType.Verification, AdminVerificationRoute),
        AdminTab(AdminScreenType.Progress, AdminProgressRoute),
        AdminTab(AdminScreenType.History, AdminHistoryRoute),
        AdminTab(AdminScreenType.Settings, AdminSettingsRoute)
    )

    fun navigateToTab(route: Any) {
        adminNavController.navigate(route) {
            popUpTo<AdminVerificationRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Deep-link из пуша: переключаем вкладку по роли и экрану.
    val pushNav by PushNavBus.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pushNav) {
        val nav = pushNav ?: return@LaunchedEffect
        PushNavBus.consume()
        if (nav.role != "parent") return@LaunchedEffect
        navigateToTab(
            when (nav.screen) {
                "progress" -> AdminProgressRoute
                "history" -> AdminHistoryRoute
                "settings" -> AdminSettingsRoute
                else -> AdminVerificationRoute
            }
        )
    }

    // Разрешение на уведомления — в момент появления первого ребёнка
    // (не при холодном старте, чтобы не спалить системный диалог).
    val requestNotifPermission = rememberPushPermissionRequester()
    var notifPermissionAsked by remember { mutableStateOf(false) }
    LaunchedEffect(visibleChildren.isNotEmpty()) {
        // В режиме бенчмарка системный диалог разрешения сломал бы
        // сценарий генератора профиля — пропускаем.
        if (!com.example.familibalance.util.BenchmarkSession.adminRequested &&
            !notifPermissionAsked && visibleChildren.isNotEmpty()
        ) {
            notifPermissionAsked = true
            requestNotifPermission()
        }
    }
    LaunchedEffect(Unit) { PushChannels.ensureChannels(context) }

    // Бейдж на вкладке «Проверка»: горит, если у ЛЮБОГО видимого ребёнка
    // есть ожидающие заявки (а не только у выбранного в переключателе).
    fun ChildProfileState.hasPendingItems(): Boolean =
        closetStatus == QuestStatus.PENDING
            || roomStatus == QuestStatus.PENDING
            || diaryStatus == QuestStatus.PENDING
            || bonusQuests.any { it.status == QuestStatus.PENDING }
            || customQuests.any { it.status == QuestStatus.PENDING }
            || cashoutRequests.any { it.status == CashoutStatus.PENDING }
            || honestAdmissionStatus == QuestStatus.PENDING

    val hasPending = visibleChildren.any { it.hasPendingItems() }

    // При входе на вкладку «Проверка» сразу запускаем синхронизацию —
    // родитель видит актуальные заявки без pull-to-refresh.
    LaunchedEffect(selectedTabRoute) {
        if (selectedTabRoute == AdminVerificationRoute) {
            viewModel.forceSync()
        }
    }

    // Диалог выдачи наличных: сумма + «Макс», валидация и замок вынесены
    // в отдельный composable, чтобы экран оставался компактным.
    if (showCashOutDialog) {
        AdminCashoutDialog(
            balance = child.balance,
            isProcessingAction = isProcessingAction,
            onConfirm = { amount ->
                viewModel.adminCashoutAmount(child.id, amount)
                showCashOutDialog = false
            },
            onDismiss = { showCashOutDialog = false }
        )
    }

    // Панель родителя не зависит от темы ребёнка: фиксируем
    // стабильную сине-голубую палитру (COSMIC_BLUE) для всего кабинета.
    // Валюта — от выбранного ребёнка (семейная настройка, синхронизируется).
    CompositionLocalProvider(
        LocalAppPalette provides AppThemePalette(
            id = "COSMIC_BLUE",
            primaryNeon = Color(0xFF38BDF8),
            secondaryNeon = Color(0xFF38BDF8).copy(alpha = 0.6f)
        ),
        LocalRewardCurrency provides child.rewardCurrency
    ) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        ThemedBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AdminTopBar(
                    visibleChildren = visibleChildren,
                    selectedChildId = familyState.selectedChildId,
                    onSelectChild = { viewModel.selectChild(it, pushRemote = true) },
                    onEnterChildMode = {
                        val target = visibleChildren.firstOrNull { it.id == familyState.selectedChildId }
                            ?: visibleChildren.firstOrNull()
                        target?.let { onEnterChildMode(it.id) }
                    },
                    showEnterChildButton = selectedTabRoute is AdminVerificationRoute
                )
            },
            bottomBar = {
                AdminBottomBar(
                    tabs = tabs,
                    selectedTabRoute = selectedTabRoute,
                    hasPending = hasPending,
                    onTabClick = { navigateToTab(it) }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val coroutineScope = rememberCoroutineScope()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        isRefreshing = true
                        coroutineScope.launch {
                            try {
                                SupabaseManager.pullFromCloud(context)
                                viewModel.forceSync()
                            } finally {
                                isRefreshing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    NavHost(navController = adminNavController, startDestination = AdminVerificationRoute) {
                    composable<AdminVerificationRoute> {
                        VerificationAdminContent(
                            onCashOutClick = { showCashOutDialog = true },
                            viewModel = viewModel
                        )
                    }
                    composable<AdminProgressRoute> {
                        ProgressAdminContent(viewModel = viewModel)
                    }
                    composable<AdminAchievementsRoute> {
                        AdminAchievementsScreen(viewModel = viewModel)
                    }
                    composable<AdminHistoryRoute> {
                        HistoryScreen(viewModel = viewModel, showVerificationCard = false)
                    }
                    composable<AdminSettingsRoute> {
                        AdminSettingsScreen(
                            viewModel = viewModel,
                            onOpenQuestsEditor = { adminNavController.navigate(AdminQuestsEditorRoute) },
                            onOpenAchievementsEditor = { adminNavController.navigate(AdminAchievementsEditorRoute) },
                            onLogout = onLogout
                        )
                    }
                    composable<AdminQuestsEditorRoute> {
                        QuestsEditorSubScreen(
                            onBack = { adminNavController.popBackStack() },
                            viewModel = viewModel
                        )
                    }
                    composable<AdminAchievementsEditorRoute> {
                        AchievementsEditorSubScreen(
                            onBack = { adminNavController.popBackStack() },
                            viewModel = viewModel
                        )
                    }
                    }
                }
            }
        }
        }
    }
    }
}
