package com.example.familibalance

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.familibalance.navigation.AdminRoute
import com.example.familibalance.navigation.AppNavGraph
import com.example.familibalance.navigation.ChildRoute
import com.example.familibalance.ui.AppSessionEffects
import com.example.familibalance.ui.auth.ResetPasswordScreen
import com.example.familibalance.ui.components.AppSplashScreen
import com.example.familibalance.ui.components.ExitConfirmDialog
import com.example.familibalance.ui.components.StatusBarColor
import com.example.familibalance.ui.components.SystemStatusBarScrim
import com.example.familibalance.ui.components.hideKeyboardOnTap
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.update.UpdateDialog
import com.example.familibalance.util.finishApp
import com.example.familibalance.viewmodel.AuthViewModel
import com.example.familibalance.viewmodel.UpdateViewModel
import io.github.jan.supabase.auth.status.SessionStatus

/**
 * Максимальное время жизни сплэша.
 *
 * Страховка от «вечной» заставки: Supabase на холодном старте может остаться
 * в [SessionStatus.Initializing] (нет сети / медленный DNS), а локальная
 * инициализация — незавершиться на битом хранилище. Дольше этого времени
 * заставка не живёт — приложение всё равно открывает экран входа.
 */
private const val SPLASH_MAX_MS = 6_000L

// ComponentActivity, а не FragmentActivity: фрагменты в приложении не используются
// (FragmentActivity остался с тех времён, когда был нужен BiometricPrompt).
class MainActivity : ComponentActivity() {
    private lateinit var viewModel: MainViewModel
    private lateinit var updateViewModel: UpdateViewModel
    private lateinit var authViewModel: AuthViewModel
    /** true — открыт сценарий сброса пароля по deep link familibalance://auth. */
    private val passwordResetPending = mutableStateOf(false)
    private val intents by lazy {
        MainActivityIntents { passwordResetPending.value = true }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intents.handle(intent)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Защита від скриншотов и записи экрана (только в release-сборке)
        if (!BuildConfig.DEBUG) {
            window.setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        // Baseline Profile: генератор передаёт extra — пропускаем
        // онбординг/вход. Значение "admin" — кабинет родителя с тестовыми
        // детьми, "child" или boolean true — детский раздел.
        // Тест-хук Baseline Profile. В release extra игнорируется: сборка
        // "release" не должна открывать демо-режим по внешнему intent
        // (раньше любое приложение могло запустить его этим extra).
        // "benchmark"-вариант, которым генерируется Baseline Profile,
        // не является release — профиль генерируется как раньше.
        val testHooksEnabled = BuildConfig.BUILD_TYPE != "release"
        val benchMode = if (testHooksEnabled) {
            intent.getStringExtra(
                com.example.familibalance.util.BenchmarkSession.EXTRA_SKIP_ONBOARDING
            )
        } else null
        com.example.familibalance.util.BenchmarkSession.adminRequested =
            testHooksEnabled && benchMode == "admin"
        com.example.familibalance.util.BenchmarkSession.requested = testHooksEnabled && (
            benchMode == "child" ||
                (benchMode == null && intent.getBooleanExtra(
                    com.example.familibalance.util.BenchmarkSession.EXTRA_SKIP_ONBOARDING,
                    false
                ))
            )
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        updateViewModel = ViewModelProvider(this)[UpdateViewModel::class.java]
        authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]
        AppLocaleState.init(this)
        intents.handle(intent)

        // Debug-сборка: одноразовый Toast при каждом запуске,
        // чтобы сразу было видно, какая сборка установлена.
        if (BuildConfig.DEBUG) {
            android.widget.Toast.makeText(
                this,
                getString(R.string.debug_build_toast),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }

        // Тёмный UI → светлые иконки системных баров (иначе часы/батарея
        // сливаются с тёмным фоном статус-бара).
        enableEdgeToEdge(
            // Статус-бар — отдельная непрозрачная полоса в цвет верхних панелей.
            // На API < 35 работает этот цвет, на API 35+ системные бары
            // принудительно прозрачные — там полосу рисует SystemStatusBarScrim().
            statusBarStyle = SystemBarStyle.dark(StatusBarColor.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        // Тема приложения светлая (Material.Light), поэтому система рисует
        // в статус-баре чёрные цифры и иконки — на тёмном фоне их не видно.
        // Принудительно включаем светлые (белые) значки.
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false
        setContent {
            // Светлые иконки статус-бара нужны с первого кадра — до того, как
            // отрисуется тема. Дальше флаг держит FamiliBalanceTheme
            // (см. ui/theme/Theme.kt), поэтому SideEffect на КАЖДОМ кадре
            // здесь был лишним: он дёргал WindowInsetsController при любой
            // рекомпозиции без пользы.
            val insetsController = remember(window) {
                WindowCompat.getInsetsController(window, window.decorView)
            }
            LaunchedEffect(insetsController) {
                insetsController.isAppearanceLightStatusBars = false
            }
            val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { updateViewModel.checkOnLaunch() }

            val familyState by viewModel.familyState.collectAsStateWithLifecycle()
            val sessionStatus by authViewModel.sessionStatus.collectAsStateWithLifecycle()
            val autoLoginChildId by viewModel.autoLoginChildId.collectAsStateWithLifecycle()
            val isInitializing by viewModel.isInitializing.collectAsStateWithLifecycle()
            val themeChild = familyState.children[familyState.selectedChildId]
                ?: familyState.children.values.firstOrNull()
            // Live-preview закрытой темы из «Магазина тем» перекрывает
            // сохранённую тему ребёнка до покупки/сброса.
            val currentThemeId = ThemePreviewState.previewThemeId
                ?: themeChild?.selectedThemeId ?: "COSMIC_BLUE"
            LocalizedAppContent {
            // Корневой Box: под контентом рисуем непрозрачную полосу статус-бара
            // (Box — inline, поэтому return@FamiliBalanceTheme ниже продолжает работать).
            // Тап по пустому месту закрывает клавиатуру. Один модификатор на
            // всё приложение: раньше clearFocus() был только на части экранов,
            // и клавиатура «залипала» поверх контента.
            Box(modifier = Modifier.fillMaxSize().hideKeyboardOnTap()) {
            FamiliBalanceTheme(themeId = currentThemeId) {
                // Пока грузится локальный стейт и Supabase восстанавливает сессию —
                // показываем splash, чтобы не мигал экран входа перед админкой.
                // Минимальное время показа заставки. Было 2400 мс — на
                // тёплом старте приложение уже готово, а пользователь ждал
                // «логотип». 900 мс хватает, чтобы не было мигания.
                var splashMinTimeElapsed by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(900)
                    splashMinTimeElapsed = true
                }
                // supabase-kt на Android может кратковременно эмитить
                // NotAuthenticated/RefreshFailure во время восстановления
                // сессии (onStart/onStop lifecycle). Ждём стабилизации статуса,
                // иначе NavHost стартует с WelcomeRoute и кабинет «мигает».
                var sessionReady by remember { mutableStateOf(false) }
                LaunchedEffect(sessionStatus) {
                    if (sessionReady) return@LaunchedEffect
                    when (val status = sessionStatus) {
                        SessionStatus.Initializing -> Unit
                        // RefreshFailure — восстановить сессию не удалось
                        // (нет сети, истёк refresh-токен). Раньше этот статус
                        // игнорировался и сплэш висел вечно — пускаем на вход.
                        is SessionStatus.RefreshFailure -> sessionReady = true
                        is SessionStatus.Authenticated -> sessionReady = true
                        is SessionStatus.NotAuthenticated -> {
                            val settleMs = if (status.isSignOut) 300L else 1500L
                            kotlinx.coroutines.delay(settleMs)
                            sessionReady = true
                        }
                    }
                }
                // Предохранитель сплэша: Supabase может застрять в Initializing
                // (офлайн-старт, медленный DNS), а локальная инициализация —
                // на медленном диске. Дольше SPLASH_MAX_MS заставку не держим
                // ни при каких условиях.
                var splashWatchdogFired by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(SPLASH_MAX_MS)
                    splashWatchdogFired = true
                }
                val splashBlocked = (!sessionReady || isInitializing) && !splashWatchdogFired
                if (!splashMinTimeElapsed || splashBlocked) {
                    AppSplashScreen()
                    return@FamiliBalanceTheme
                }

                // Сценарий сброса пароля по deep link: recovery-сессия уже
                // импортирована, показываем экран нового пароля вместо NavHost.
                if (passwordResetPending.value) {
                    ResetPasswordScreen(
                        viewModel = authViewModel,
                        onDone = { passwordResetPending.value = false },
                        onCancel = { passwordResetPending.value = false }
                    )
                    return@FamiliBalanceTheme
                }

                val navController = rememberNavController()

                // «Назад» на главных разделах (ChildRoute / AdminRoute) —
                // диалог подтверждения выхода вместо двойного нажатия.
                // На экранах входа/регистрации и внутренних маршрутах
                // работает обычная навигация (popBackStack).
                val topBackStackEntry by navController.currentBackStackEntryAsState()
                val isMainSection = topBackStackEntry?.destination?.let {
                    it.hasRoute<ChildRoute>() || it.hasRoute<AdminRoute>()
                } == true
                // Родительский предпросмотр детского интерфейса: «Назад»
                // возвращает в админку, а не показывает диалог выхода.
                val isChildPreview = topBackStackEntry?.let { entry ->
                    entry.destination.hasRoute<ChildRoute>() &&
                        runCatching { entry.toRoute<ChildRoute>().asParent }.getOrDefault(false)
                } == true
                var showExitDialog by remember { mutableStateOf(false) }
                val activity = LocalActivity.current
                BackHandler(enabled = isMainSection) {
                    if (isChildPreview) {
                        while (navController.popBackStack()) {
                            // pop до пустого стека, затем чистый корень
                        }
                        navController.navigate(AdminRoute)
                    } else {
                        showExitDialog = true
                    }
                }

                // Жизненный цикл синхронизации (Realtime + forceSync +
                // проверка обновлений) — в AppSessionEffects.
                AppSessionEffects(
                    viewModel = viewModel,
                    updateViewModel = updateViewModel,
                    sessionStatus = sessionStatus
                )

                // Анонимная сессия (устройство ребёнка) не считается родительской:
                // в AdminRoute пускаем только пользователей с email.
                val isParentSession = (sessionStatus as? SessionStatus.Authenticated)
                    ?.session?.user?.email?.isNotBlank() == true

                AppNavGraph(
                    navController = navController,
                    viewModel = viewModel,
                    authViewModel = authViewModel,
                    isParentSession = isParentSession,
                    autoLoginChildId = autoLoginChildId,
                    sessionStatus = sessionStatus
                )

                // Строки диалога выхода вычисляем здесь, а не внутри AlertDialog:
                // Dialog создаёт отдельное окно и может потерять локализованный контекст.
                val exitDialogTitle = stringResource(R.string.exit_dialog_title)
                val exitDialogMessage = stringResource(R.string.exit_dialog_message)
                val exitDialogConfirm = stringResource(R.string.exit_dialog_confirm)
                val exitDialogCancel = stringResource(R.string.action_cancel)

                if (showExitDialog) {
                    ExitConfirmDialog(
                        title = exitDialogTitle,
                        message = exitDialogMessage,
                        confirmText = exitDialogConfirm,
                        cancelText = exitDialogCancel,
                        onConfirm = {
                            showExitDialog = false
                            activity?.finishApp()
                        },
                        onDismiss = { showExitDialog = false }
                    )
                }


                UpdateDialog(
                    state = updateState,
                    onUpdate = { updateViewModel.startDownload() },
                    onDismiss = { updateViewModel.dismiss() }
                )
            }

            SystemStatusBarScrim()
            }
            }
        }
    }
}
