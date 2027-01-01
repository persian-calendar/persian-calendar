package com.byagowi.persiancalendar.tv

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

internal fun hasCompass(context: Context) = context.sensors(level = false).isNotEmpty()

internal fun hasLevel(context: Context) = context.sensors(level = true).isNotEmpty()

private fun Context.sensors(level: Boolean): List<Sensor> {
    val manager = getSystemService(SensorManager::class.java) ?: return emptyList()
    return runCatching {
        sensorTypes(level) { manager.getDefaultSensor(it) != null }.map {
            manager.getDefaultSensor(it) ?: return emptyList()
        }
    }.getOrElse {
        Log.w("TV sensors", "Could not query sensors", it)
        emptyList()
    }
}

internal fun sensorTypes(level: Boolean, has: (Int) -> Boolean): List<Int> {
    val gravity = listOf(Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER).firstOrNull(has)
    if (level && gravity != null) return listOf(gravity)
    // Game rotation vectors have no magnetic reference and cannot provide a compass bearing.
    val rotation = listOf(Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR).firstOrNull(has)
    return when {
        rotation != null -> listOf(rotation)
        !level && gravity != null && has(Sensor.TYPE_MAGNETIC_FIELD) -> listOf(gravity, Sensor.TYPE_MAGNETIC_FIELD)
        else -> emptyList()
    }
}

internal data class SkyReading(val heading: Float? = null, val tilt: Offset? = null, val unavailable: Boolean = false)

@Composable
internal fun sensorReading(level: Boolean, paused: Boolean): SkyReading {
    val context = LocalContext.current
    val sensors = remember(context, level) { context.sensors(level) }
    val rotation = LocalView.current.display?.rotation ?: Surface.ROTATION_0
    var reading by remember(level, rotation) { mutableStateOf(SkyReading()) }
    LifecycleResumeEffect(sensors, paused, rotation, level) {
        val manager = context.getSystemService(SensorManager::class.java)
        val listener = SkyListener(level, rotation) { reading = it }

        fun unregister() {
            runCatching { manager?.unregisterListener(listener) }
                .onFailure { Log.w("TV sensors", "Could not unregister", it) }
        }
        if (!paused) {
            val registered =
                manager != null && sensors.isNotEmpty() &&
                    runCatching {
                        sensors.all { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
                    }.onFailure { Log.w("TV sensors", "Registration failed", it) }.getOrDefault(false)
            if (!registered) unregister()
            reading = SkyReading(unavailable = !registered)
        }
        onPauseOrDispose { unregister() }
    }
    return reading
}

private class SkyListener(
    private val level: Boolean,
    private val rotation: Int,
    private val update: (SkyReading) -> Unit,
) : SensorEventListener {
    private val gravity = FloatArray(3)
    private val magnetic = FloatArray(3)
    private val matrix = FloatArray(9)
    private val screen = FloatArray(9)
    private val axes =
        when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        val values = event.values
        if (values.size < 3 || values.any { !it.isFinite() }) return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(matrix, values)
            }
            else -> {
                if (level) {
                    update(SkyReading(tilt = screenTilt(values[0], values[1], values[2], rotation)))
                    return
                }
                values.copyInto(if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) magnetic else gravity, endIndex = 3)
                if (!SensorManager.getRotationMatrix(matrix, null, gravity, magnetic)) return
            }
        }
        if (level) {
            update(SkyReading(tilt = screenTilt(matrix[6], matrix[7], matrix[8], rotation)))
            return
        }
        if (!SensorManager.remapCoordinateSystem(matrix, axes.first, axes.second, screen)) return
        // At a nearly vertical screen the top edge has no useful horizontal projection.
        val azimuth = if (abs(screen[7]) > .8f) atan2(-screen[2], -screen[5]) else atan2(screen[1], screen[4])
        update(SkyReading(heading = Math.toDegrees(azimuth.toDouble()).toFloat().mod(360f)))
    }
}

internal fun screenTilt(x: Float, y: Float, z: Float, rotation: Int): Offset {
    val gravity =
        when (rotation) {
            Surface.ROTATION_90 -> Offset(y, -x)
            Surface.ROTATION_180 -> Offset(-x, -y)
            Surface.ROTATION_270 -> Offset(-y, x)
            else -> Offset(x, y)
        }

    fun degrees(a: Float, b: Float) = Math.toDegrees(atan2(a, b).toDouble()).toFloat()
    // A wall-mounted display measures its tilt against the nearest edge.
    return when {
        abs(gravity.y) > hypot(gravity.x, z) -> Offset(degrees(gravity.x, abs(gravity.y)), degrees(z, abs(gravity.y)))
        abs(gravity.x) > hypot(gravity.y, z) -> Offset(degrees(z, abs(gravity.x)), degrees(-gravity.y, abs(gravity.x)))
        else -> Offset(degrees(gravity.x, abs(z)), degrees(-gravity.y, abs(z)))
    }
}
