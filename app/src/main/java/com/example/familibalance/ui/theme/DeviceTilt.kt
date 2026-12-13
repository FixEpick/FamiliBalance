package com.example.familibalance.ui.theme

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import kotlin.math.abs

/**
 * Наклон устройства в градусах — источник «живого» параллакса.
 *
 * Значения читаются внутри `graphicsLayer`, поэтому датчик не вызывает
 * рекомпозицию: обновляется только слой, у которого изменился наклон.
 */
class DeviceTilt(
    /** Наклон «от себя / к себе» (вращение вокруг оси X). */
    val pitch: State<Float>,
    /** Наклон «влево / вправо» (вращение вокруг оси Y). */
    val roll: State<Float>
)

/** Порог, ниже которого новые показания датчика игнорируются (градусы). */
private const val TILT_EPSILON = 0.05f

/** Коэффициент низкочастотного фильтра: сглаживает дрожание руки. */
private const val TILT_SMOOTHING = 0.12f

/**
 * Параллакс по акселерометру.
 *
 * Используется [Sensor.TYPE_ACCELEROMETER], а не rotation vector: он есть
 * на любом устройстве, не требует калибровки гироскопа и не «уплывает»
 * при повороте экрана. Частота [SensorManager.SENSOR_DELAY_UI] (~15 Гц) —
 * достаточно для плавного наклона и почти не влияет на батарею.
 *
 * Датчик включается только пока Composable в композиции. При включённой
 * настройке «Убрать анимации» и в превью наклон отключён.
 */
@Composable
fun rememberDeviceTilt(
    enabled: Boolean = true,
    maxPitchDegrees: Float = 6f,
    maxRollDegrees: Float = 9f
): DeviceTilt {
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current
    val reduced = rememberReducedMotion()

    val pitch = remember { mutableStateOf(0f) }
    val roll = remember { mutableStateOf(0f) }

    val active = enabled && !inPreview && !reduced

    DisposableEffect(active, maxPitchDegrees, maxRollDegrees) {
        if (!active) {
            pitch.value = 0f
            roll.value = 0f
            return@DisposableEffect onDispose {}
        }
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || sensor == null) return@DisposableEffect onDispose {}

        val listener = object : SensorEventListener {
            private var smoothX = 0f
            private var smoothY = 0f

            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.size < 2) return
                smoothX += (event.values[0] - smoothX) * TILT_SMOOTHING
                smoothY += (event.values[1] - smoothY) * TILT_SMOOTHING

                val g = SensorManager.GRAVITY_EARTH
                val nextRoll = (-smoothX / g).coerceIn(-1f, 1f) * maxRollDegrees
                val nextPitch = (smoothY / g).coerceIn(-1f, 1f) * maxPitchDegrees

                if (abs(nextRoll - roll.value) > TILT_EPSILON) roll.value = nextRoll
                if (abs(nextPitch - pitch.value) > TILT_EPSILON) pitch.value = nextPitch
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }

    return DeviceTilt(pitch = pitch, roll = roll)
}
