package com.example.familibalance.feature.child

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.familibalance.AppLocaleState
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.SecurePrefs
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.model.QuestStatus
import com.example.familibalance.data.model.getAchievements
import com.example.familibalance.data.push.PushNavBus
import com.example.familibalance.data.supabase.SupabaseManager
import com.example.familibalance.feature.child.screens.AchievementsScreen
import com.example.familibalance.feature.child.screens.HistoryScreen
import com.example.familibalance.navigation.ChildAchievementsRoute
import com.example.familibalance.navigation.ChildHistoryRoute
import com.example.familibalance.navigation.ChildMainRoute
import com.example.familibalance.navigation.ChildTasksRoute
import com.example.familibalance.ui.components.StyleShopTab
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.FramePreviewState
import com.example.familibalance.ui.theme.ThemePreviewState
import com.example.familibalance.ui.theme.avatarFrameTypeOf
import com.example.familibalance.ui.theme.ThemedBackground
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.LocalRewardCurrency
import com.example.familibalance.viewmodel.actions.*
import kotlinx.coroutines.launch

/**
 * Корневой экран детского раздела: навигация, chrome и host шторок.
 *
 * Тяжёлые части вынесены в отдельные файлы:
 * [ChildTopBar], [ChildBottomBar], [ChildSectionSheets],
 * [ThemePreviewBar], а lifecycle/refresh-эффекты —
 * в `ChildSectionEffects.kt`.
 */
@Composable
fun ChildSection(
    viewModel: MainViewModel,
    onSwitchProfile: () -> Unit,
    onLogout: () -> Unit = {},
    isParentPreview: Boolean = false,
    onBackToAdmin: () -> Unit = {}
) {
    val childNavController = rememberNavController()
    var showThemeSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var styleSheetTab by remember { mutableStateOf(StyleShopTab.THEMES) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    // Ключ задания, к которому нужно перейти из превью на главной
    // ("closet"/"room"/"diary"/"bonus:<id>"/"custom:<id>").
    var pendingTaskKey by remember { mutableStateOf<String?>(null) }

    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val isSynced by viewModel.isSynced.collectAsStateWithLifecycle()
    val child = familyState.children[familyState.selectedChildId]
        ?: familyState.children.values.firstOrNull()
        ?: ChildProfileState(
            id = "user_1",
            name = stringResource(R.string.child_player_role),
            avatar = "🧒"
        )

    val previewSecondsLeft = rememberThemePreviewCountdown(child.id, showThemeSheet)
    val syncRefreshState = rememberSyncRefreshState(isSynced)

    // Возврат из кабинета родителя / из фона: перечитываем снимок семейного
    // состояния, чтобы экраны не держали устаревшие счётчики и состояние.
    // Локализованные строки пересчитываются сами: AppLocaleState.tag —
    // наблюдаемое состояние (см. LocalizedAppContent в MainActivity).
    LaunchedEffect(Unit) { viewModel.emitFamilyState() }

    val navBackStackEntry by childNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val selectedTabRoute = when {
        currentDestination?.hasRoute<ChildTasksRoute>() == true -> ChildTasksRoute
        currentDestination?.hasRoute<ChildAchievementsRoute>() == true -> ChildAchievementsRoute
        currentDestination?.hasRoute<ChildHistoryRoute>() == true -> ChildHistoryRoute
        else -> ChildMainRoute
    }

    // Облачные иллюстрации проекта — тот же набор, что в карточках и
    // онбординге: навигация больше не выбивается системными иконками.
    val tabs = listOf(
        ChildTab(ChildMainRoute, R.string.nav_home, R.string.a11y_nav_home, CloudIconType.HOME),
        ChildTab(ChildTasksRoute, R.string.nav_quests, R.string.a11y_nav_quests, CloudIconType.TASKS),
        ChildTab(
            ChildAchievementsRoute,
            R.string.nav_achievements,
            R.string.a11y_nav_achievements,
            CloudIconType.ACHIEVEMENTS
        ),
        ChildTab(ChildHistoryRoute, R.string.nav_history, R.string.a11y_nav_history, CloudIconType.HISTORY)
    )

    val hasClaimableAchievements = remember(
        child.achievements,
        child.fivesCount,
        child.wardrobeCount,
        child.roomCount,
        child.balance,
        child.streakDays
    ) {
        getAchievements(child).any { it.isReadyToClaim }
    }
    val hasClaimableTasks = remember(child) {
        child.closetStatus == QuestStatus.READY_TO_CLAIM ||
            child.roomStatus == QuestStatus.READY_TO_CLAIM ||
            child.diaryStatus == QuestStatus.READY_TO_CLAIM ||
            child.bonusQuests.any { it.status == QuestStatus.READY_TO_CLAIM } ||
            child.customQuests.any { it.status == QuestStatus.READY_TO_CLAIM }
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val appPrefs = remember { SecurePrefs.get(context, "app_prefs") }
    var soundEnabled by remember { mutableStateOf(appPrefs.getBoolean("sound_enabled", true)) }
    var vibrationEnabled by remember { mutableStateOf(appPrefs.getBoolean("vibration_enabled", true)) }

    fun navigateToTab(route: Any) {
        FeedbackManager.playClick(context, haptic)
        childNavController.navigate(route) {
            popUpTo<ChildMainRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Deep-link из пуша: переключаем вкладку по роли и экрану.
    val pushNav by PushNavBus.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pushNav) {
        val nav = pushNav ?: return@LaunchedEffect
        PushNavBus.consume()
        if (nav.role != "child") return@LaunchedEffect
        navigateToTab(
            when (nav.screen) {
                "tasks" -> ChildTasksRoute
                "history" -> ChildHistoryRoute
                "achievements" -> ChildAchievementsRoute
                else -> ChildMainRoute
            }
        )
    }

    val previewTheme = AllAppThemes.firstOrNull { it.id == ThemePreviewState.previewThemeId }
    // Примеряемая рамка карточки баланса (живой предпросмотр, как у тем).
    val previewFrame = FramePreviewState.previewFrameId
        ?.let { avatarFrameTypeOf(it) }
        ?.takeIf { it != AvatarFrameType.NONE }

    CompositionLocalProvider(LocalRewardCurrency provides child.rewardCurrency) {
        ThemedBackground(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    ChildTopBar(
                        child = child,
                        // Ник и уровень живут в шапке на всех вкладках, включая
                        // «Главную»: в hero-карточке имя убрано, чтобы баланс
                        // поднялся выше и блок стал компактнее.
                        showProfile = true,
                        isSynced = isSynced,
                        onInfoClick = { showInfoSheet = true },
                        onSettingsClick = { showSettingsSheet = true },
                        onAvatarClick = {
                            styleSheetTab = StyleShopTab.AVATARS
                            showThemeSheet = true
                        }
                    )
                },
                bottomBar = {
                    ChildBottomBar(
                        selectedTabRoute = selectedTabRoute,
                        tabs = tabs,
                        balance = child.balance,
                        previewTheme = previewTheme,
                        previewSecondsLeft = previewSecondsLeft,
                        previewFrame = previewFrame,
                        showThemeSheet = showThemeSheet,
                        hasClaimableTasks = hasClaimableTasks,
                        hasClaimableAchievements = hasClaimableAchievements,
                        onNavigateToTab = { navigateToTab(it) },
                        onBuyPreviewTheme = {
                            val theme = previewTheme
                            if (theme != null && viewModel.purchaseTheme(child.id, theme.id)) {
                                FeedbackManager.playCoin(context, haptic)
                                ThemePreviewState.previewThemeId = null
                            }
                        },
                        onClosePreview = { ThemePreviewState.previewThemeId = null },
                        onBuyPreviewFrame = {
                            val frame = previewFrame
                            if (frame != null && viewModel.purchaseFrame(child.id, frame.name)) {
                                FeedbackManager.playCoin(context, haptic)
                                FramePreviewState.previewFrameId = null
                            }
                        },
                        onCloseFramePreview = { FramePreviewState.previewFrameId = null }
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
                        isRefreshing = syncRefreshState.isRefreshing,
                        onRefresh = {
                            syncRefreshState.isRefreshing = true
                            coroutineScope.launch {
                                try {
                                    SupabaseManager.pullFromCloud(context)
                                    viewModel.forceSync()
                                } finally {
                                    syncRefreshState.isRefreshing = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Направленный переход между вкладками (fade + сдвиг):
                        // раньше простое наложение двух экранов на 120 мс
                        // выглядело как «плывущая» поверх контента секция.
                        val tabFadeIn = ChildTabEnterTransition
                        val tabFadeOut = ChildTabExitTransition
                        NavHost(
                            navController = childNavController,
                            startDestination = ChildMainRoute
                        ) {
                            composable<ChildMainRoute>(
                                enterTransition = tabFadeIn,
                                exitTransition = tabFadeOut,
                                popEnterTransition = tabFadeIn,
                                popExitTransition = tabFadeOut
                            ) {
                                MainChildScreen(
                                    onNavigateToTasks = { navigateToTab(ChildTasksRoute) },
                                    onOpenTask = { key ->
                                        pendingTaskKey = key
                                        navigateToTab(ChildTasksRoute)
                                    },
                                    onNavigateToAchievements = { navigateToTab(ChildAchievementsRoute) },
                                    onOpenStyleShop = { tab ->
                                        styleSheetTab = tab
                                        showThemeSheet = true
                                    },
                                    viewModel = viewModel
                                )
                            }
                            composable<ChildTasksRoute>(
                                enterTransition = tabFadeIn,
                                exitTransition = tabFadeOut,
                                popEnterTransition = tabFadeIn,
                                popExitTransition = tabFadeOut
                            ) {
                                TasksScreen(
                                    viewModel = viewModel,
                                    pendingTaskKey = pendingTaskKey,
                                    onPendingTaskHandled = { pendingTaskKey = null }
                                )
                            }
                            composable<ChildAchievementsRoute>(
                                enterTransition = tabFadeIn,
                                exitTransition = tabFadeOut,
                                popEnterTransition = tabFadeIn,
                                popExitTransition = tabFadeOut
                            ) { AchievementsScreen(viewModel = viewModel) }
                            composable<ChildHistoryRoute>(
                                enterTransition = tabFadeIn,
                                exitTransition = tabFadeOut,
                                popEnterTransition = tabFadeIn,
                                popExitTransition = tabFadeOut
                            ) { HistoryScreen(viewModel = viewModel) }
                        }
                    }
                }

                ChildSectionSheets(
                    child = child,
                    showThemeSheet = showThemeSheet,
                    styleSheetTab = styleSheetTab,
                    showSettingsSheet = showSettingsSheet,
                    showInfoSheet = showInfoSheet,
                    showLogoutDialog = showLogoutDialog,
                    soundEnabled = soundEnabled,
                    vibrationEnabled = vibrationEnabled,
                    onThemePreview = { ThemePreviewState.previewThemeId = it },
                    onThemeSelected = { viewModel.updateTheme(child.id, it) },
                    onThemePurchased = { viewModel.purchaseTheme(child.id, it) },
                    onAvatarSelected = {
                        FeedbackManager.playLaser(context, haptic)
                        viewModel.updateAvatar(child.id, it)
                    },
                    onAvatarPurchased = { viewModel.purchaseAvatar(child.id, it) },
                    onFramePreview = { FramePreviewState.previewFrameId = it },
                    onFrameSelected = { viewModel.selectFrame(child.id, it) },
                    onFramePurchased = { viewModel.purchaseFrame(child.id, it) },
                    onSoundToggle = { enabled ->
                        soundEnabled = enabled
                        appPrefs.edit { putBoolean("sound_enabled", enabled) }
                        if (enabled) FeedbackManager.playCoin(context, haptic)
                    },
                    onVibrationToggle = { enabled ->
                        vibrationEnabled = enabled
                        appPrefs.edit { putBoolean("vibration_enabled", enabled) }
                        if (enabled) FeedbackManager.playClick(context, haptic)
                    },
                    onLanguageSelect = { tag -> AppLocaleState.set(context, tag) },
                    onOpenLogout = { showLogoutDialog = true },
                    onDismissTheme = { showThemeSheet = false },
                    onDismissSettings = { showSettingsSheet = false },
                    onDismissInfo = { showInfoSheet = false },
                    onDismissLogout = { showLogoutDialog = false },
                    onLogout = onLogout
                )
            }
        }
    }
}
