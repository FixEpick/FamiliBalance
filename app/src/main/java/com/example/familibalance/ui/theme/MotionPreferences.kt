package com.example.familibalance.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * Системная настройка «Убрать анимации» (Developer options / Accessibility).
 *
 * В Android она реализована множителем длительности аниматора: при
 * выключенных анимациях он равен 0. Compose-анимации этот флаг не читают,
 * поэтому приложение обязано проверять его само — иначе «уменьшение
 * движения» не работает.
 *
 * Правило: любая новая декоративная анимация проверяет [rememberReducedMotion]
 * и при true показывает сразу конечное состояние.
 */

/** Чистое правило: множитель 0 → движение отключено. Вынесено для тестов. */
fun isReducedMotion(animatorScale: Float): Boolean = animatorScale <= 0.01f

/** Длительность анимации с учётом настройки «Убрать анимации». */
fun motionMillis(baseMillis: Int, reducedMotion: Boolean): Int =
    if (reducedMotion) 0 else baseMillis

/** Амплитуда смещения/наклона с учётом настройки «Убрать анимации». */
fun motionAmplitude(value: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else value

private fun readAnimatorScale(context: Context): Float = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
}.getOrDefault(1f)

/**
 * true — пользователь просил уменьшить движение. Значение живое:
 * наблюдатель за настройкой обновляет его без перезапуска экрана.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    // В превью и на устройствах без доступа к настройкам движение оставляем.
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    var reduced by remember { mutableStateOf(isReducedMotion(readAnimatorScale(context))) }

    DisposableEffect(context) {
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = isReducedMotion(readAnimatorScale(context))
            }
        }
        val resolver = context.contentResolver
        runCatching { resolver.registerContentObserver(uri, false, observer) }
        onDispose { runCatching { resolver.unregisterContentObserver(observer) } }
    }

    return reduced
}
