package com.example.familibalance

import com.example.familibalance.data.model.*
import com.example.familibalance.data.storage.*
import com.example.familibalance.util.*

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.example.familibalance.data.SecurePrefs
import java.util.Locale

/** Поддерживаемые языки интерфейса (BCP-47 теги). */
val SUPPORTED_LOCALE_TAGS = listOf("ru", "en")

/** Язык по умолчанию, если в хранилище пусто или мусор. */
const val DEFAULT_LOCALE_TAG = "ru"

/**
 * Приводит тег к поддерживаемому виду: "EN-us" → "en", пустое/чужое
 * значение → язык по умолчанию. Чистая функция — покрывается JVM-тестом.
 */
fun normalizeLocaleTag(raw: String?): String {
    val base = raw?.trim()?.lowercase()?.substringBefore('-')?.substringBefore('_') ?: ""
    return if (base in SUPPORTED_LOCALE_TAGS) base else DEFAULT_LOCALE_TAG
}

/**
 * Глобальное состояние языка интерфейса.
 * Хранится в SharedPreferences ("app_prefs" / "app_locale"),
 * tag — BCP-47 тег ("ru", "en").
 *
 * Единственный источник правды: и экраны, и шторка выбора языка
 * читают [tag], поэтому галочка в списке всегда совпадает с тем,
 * на каком языке реально отрисован интерфейс.
 */
object AppLocaleState {
    private const val PREFS = "app_prefs"
    private const val KEY_LOCALE = "app_locale"

    var tag: String by mutableStateOf(DEFAULT_LOCALE_TAG)
        private set

    fun init(context: Context) {
        val stored = SecurePrefs.get(context.applicationContext, PREFS)
            .getString(KEY_LOCALE, DEFAULT_LOCALE_TAG)
        tag = normalizeLocaleTag(stored)
    }

    fun set(context: Context, newTag: String) {
        val normalized = normalizeLocaleTag(newTag)
        tag = normalized
        // Пишем всегда, даже если значение совпало: раньше ранний return
        // оставлял в хранилище старое/битое значение, и после перезапуска
        // язык откатывался.
        SecurePrefs.get(context.applicationContext, PREFS)
            .edit { putString(KEY_LOCALE, normalized) }
    }
}

/**
 * Оборачивает контент в Configuration с локалью [AppLocaleState.tag],
 * чтобы stringResource() возвращал строки выбранного языка без AppCompat.
 */
@Composable
fun LocalizedAppContent(content: @Composable () -> Unit) {
    val localeTag = AppLocaleState.tag
    val baseConfig = LocalConfiguration.current
    val context = LocalContext.current
    val localizedContext = remember(localeTag, baseConfig) {
        val config = Configuration(baseConfig).apply {
            setLocale(Locale.forLanguageTag(localeTag))
        }
        context.createConfigurationContext(config)
    }
    // LocalContext подменяется на configuration-context (не Activity) —
    // rememberLauncherForActivityResult внутри NavHost-экранов терял
    // ActivityResultRegistryOwner и падал с IllegalStateException.
    // Пробрасываем owner явно, чтобы launchers камеры/галереи работали.
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    // LocalActivity вычисляется из LocalContext (findOwner разворачивает
    // ContextWrapper.baseContext вниз). localizedContext построен поверх
    // ContextImpl — Activity выше по цепочке и недостижима, поэтому
    // LocalActivity.current внутри контента стал null (activity?.finishApp()
    // молча не срабатывал). Захватываем Activity до подмены LocalContext
    // и пробрасываем явно.
    val activity = LocalActivity.current
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalAppLocalizedContext provides localizedContext,
        LocalActivity provides activity,
        content = {
            if (activityResultRegistryOwner != null) {
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides activityResultRegistryOwner,
                    content = content
                )
            } else {
                content()
            }
        }
    )
}

/**
 * Локализованный контекст приложения. Окна Dialog/ModalBottomSheet
 * переопределяют LocalContext контекстом своего окна (системная локаль),
 * поэтому stringResource() внутри шторок резолвится через этот локал.
 */
val LocalAppLocalizedContext = staticCompositionLocalOf<Context> {
    error("LocalAppLocalizedContext is not provided")
}

/**
 * Оборачивает контент шторки/диалога, чтобы stringResource() внутри него
 * использовал локаль приложения, а не системную локаль устройства.
 * Применять ВНУТРИ content-лямбды ModalBottomSheet/Dialog/AlertDialog.
 */
@Composable
fun AppLocaleContent(content: @Composable () -> Unit) {
    val localizedContext = LocalAppLocalizedContext.current
    CompositionLocalProvider(LocalContext provides localizedContext, content = content)
}
