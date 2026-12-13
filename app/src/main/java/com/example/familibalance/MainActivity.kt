package com.example.familibalance

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familibalance.ui.AppRootContent
import com.example.familibalance.ui.components.AppSplashScreen
import com.example.familibalance.ui.components.StatusBarColor
import com.example.familibalance.ui.components.ThemeChangeWave
import com.example.familibalance.ui.components.SystemStatusBarScrim
import com.example.familibalance.ui.components.hideKeyboardOnTap
import com.example.familibalance.ui.theme.FamiliBalanceTheme
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.SpaceBgStart
import com.example.familibalance.ui.theme.ThemePreviewState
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

/** Время показа заставки: хватает, чтобы экран входа не мигал на тёплом старте. */
private const val SPLASH_MIN_MS = 900L

/** Кроссфейд заставка → контент: убирает резкую смену прямоугольного блока. */
private const val SPLASH_FADE_MS = 280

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
        // Тема приложения подложки тёмная, но система по умолчанию рисует
        // в статус-баре чёрные цифры и иконки — на тёмном фоне их не видно.
        // Принудительно включаем светлые (белые) значки.
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false
        setContent {
            // Цвет иконок статус-бара теперь ведёт FamiliBalanceTheme
            // (ui/theme/Theme.kt): он зависит от темы (тёмная/светлая).
            // Дублировать флаг здесь нельзя — эффект перетирал значение
            // из темы и в светлых темах давал белые иконки на светлом баре.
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
            // Корневой Box: непрозрачный тёмный фон рисуем сразу, ещё до того,
            // как тема и контент посчитают свои цвета. Раньше первый кадр мог
            // быть прозрачным и на холодном старте мелькал светлый фон окна.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceBgStart)
                    .hideKeyboardOnTap()
            ) {
            FamiliBalanceTheme(themeId = currentThemeId) {
                // Минимальное время показа заставки. Было 2400 мс — на
                // тёплом старте приложение уже готово, а пользователь ждал
                // «логотип». 900 мс хватает, чтобы не было мигания.
                var splashMinTimeElapsed by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(SPLASH_MIN_MS)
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
                val showSplash = !splashMinTimeElapsed || splashBlocked

                // Заставка и основной контент — две ветки одного кроссфейда:
                // переход становится плавным растворением, а не резкой сменой
                // прямоугольного блока с иконкой на тёмном фоне.
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = SPLASH_FADE_MS),
                    label = "splashCrossfade"
                ) { splashVisible ->
                    if (splashVisible) {
                        AppSplashScreen()
                    } else {
                        AppRootContent(
                            viewModel = viewModel,
                            authViewModel = authViewModel,
                            updateViewModel = updateViewModel,
                            sessionStatus = sessionStatus,
                            autoLoginChildId = autoLoginChildId,
                            passwordResetPending = passwordResetPending.value,
                            onPasswordResetFinished = { passwordResetPending.value = false }
                        )
                    }
                }

                // Волна в цвете нового акцента при смене темы: палитра
                // и так перетекает, но событие «тема применилась» теперь видно.
                ThemeChangeWave(
                    themeId = currentThemeId,
                    accent = LocalAppTheme.current.accent
                )

                // Полоса статус-бара — ВНУТРИ темы: иначе она берёт
                // COSMIC-палитру по умолчанию и на светлой теме остаётся
                // тёмной — чёрные часы и сеть на тёмном фоне не видны.
                SystemStatusBarScrim()
            }
            }
            }
        }
    }
}
