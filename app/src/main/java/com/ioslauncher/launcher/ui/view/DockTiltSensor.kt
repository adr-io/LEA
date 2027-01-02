package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import android.os.SystemClock
import kotlin.math.abs

/**
 * Low-rate tilt source for the dock specular highlight. Updates are smoothed
 * and ignored unless the light direction moves enough to matter, and the
 * listener stays off while the screen is idle, battery saver is on, or
 * reduced motion is requested.
 */
class DockTiltSensor(
    context: Context,
    private val onTilt: (x: Float, y: Float) -> Unit
) : SensorEventListener {

    private val app = context.applicationContext
    private val sensors = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val power = app.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val sensor = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: sensors.getDefaultSensor(Sensor.TYPE_GRAVITY)

    private var running = false
    private var smoothX = 0f
    private var smoothY = -0.35f
    private var lastEmit = 0L

    fun start(reducedMotion: Boolean) {
        if (running || reducedMotion || sensor == null) return
        if (power.isPowerSaveMode || !power.isInteractive) return
        sensors.registerListener(this, sensor, SAMPLE_US)
        running = true
    }

    private fun shouldPause(): Boolean =
        power.isPowerSaveMode || !power.isInteractive

    fun stop() {
        if (!running) return
        sensors.unregisterListener(this)
        running = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (shouldPause()) {
            stop()
            return
        }
        val rawX: Float
        val rawY: Float
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val rotation = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(rotation, event.values)
            rawX = rotation[6].coerceIn(-1f, 1f)
            rawY = (-rotation[7]).coerceIn(-1f, 1f)
        } else {
            rawX = (event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
            rawY = (-event.values[1] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
        }
        smoothX += (rawX - smoothX) * 0.18f
        smoothY += (rawY - smoothY) * 0.18f
        val now = SystemClock.uptimeMillis()
        if (now - lastEmit < MIN_FRAME_MS) return
        if (abs(smoothX - lastX) < 0.025f && abs(smoothY - lastY) < 0.025f) return
        lastX = smoothX
        lastY = smoothY
        lastEmit = now
        onTilt(smoothX, smoothY)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val SAMPLE_US = 66_000
        private const val MIN_FRAME_MS = 33L
        private var lastX = 0f
        private var lastY = -0.35f
    }
}
