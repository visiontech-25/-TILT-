package com.example.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.domain.model.ControlMode
import com.example.domain.model.GameSettings
import com.example.domain.model.Vec2
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

class SensorController(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val hasAccelerometer: Boolean = accelerometer != null

    private val _rawFilteredTilt = MutableStateFlow(Vec2(0f, 0f))
    val rawFilteredTilt: StateFlow<Vec2> = _rawFilteredTilt.asStateFlow()

    private val _joystickInput = MutableStateFlow(Vec2(0f, 0f))
    val joystickInput: StateFlow<Vec2> = _joystickInput.asStateFlow()

    private var filteredX = 0f
    private var filteredY = 0f
    private var hasInitialSample = false
    private var lastShakeTimestampMs = 0L
    private var isRegistered = false

    var onShakeDetected: (() -> Unit)? = null

    fun start() {
        if (isRegistered || accelerometer == null || sensorManager == null) return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        isRegistered = true
    }

    fun stop() {
        if (!isRegistered || sensorManager == null) return
        sensorManager.unregisterListener(this)
        isRegistered = false
    }

    fun setJoystickInput(vector: Vec2) {
        val mag = sqrt(vector.x * vector.x + vector.y * vector.y)
        _joystickInput.value = if (mag > 1f) {
            Vec2(vector.x / mag, vector.y / mag)
        } else {
            vector
        }
    }

    fun captureFlatCalibration(): Vec2 {
        return Vec2(
            x = filteredX.coerceIn(-6f, 6f),
            y = filteredY.coerceIn(-6f, 6f),
        )
    }

    fun computeControlVector(settings: GameSettings): Vec2 {
        val effectiveMode = if (settings.controlMode == ControlMode.TILT && !hasAccelerometer) {
            ControlMode.BUTTONS
        } else {
            settings.controlMode
        }

        return when (effectiveMode) {
            ControlMode.BUTTONS, ControlMode.JOYSTICK -> {
                val input = _joystickInput.value
                val sensScale = settings.sensitivity.coerceIn(0.5f, 2.5f)
                Vec2(
                    x = (input.x * 1.15f * sensScale).coerceIn(-1.6f, 1.6f),
                    y = (input.y * 1.15f * sensScale).coerceIn(-1.6f, 1.6f),
                )
            }
            ControlMode.TILT -> {
                val calX = if (settings.isCalibrated) settings.calibrationOffsetX else 0f
                val calY = if (settings.isCalibrated) settings.calibrationOffsetY else 0f
                val normX = ((filteredX - calX) / 4.2f).coerceIn(-1.4f, 1.4f)
                val normY = ((filteredY - calY) / 4.2f).coerceIn(-1.4f, 1.4f)
                val deadZone = 0.035f
                val dx = if (kotlin.math.abs(normX) < deadZone) 0f else normX
                val dy = if (kotlin.math.abs(normY) < deadZone) 0f else normY
                Vec2(
                    x = (dx * settings.sensitivity).coerceIn(-1.8f, 1.8f),
                    y = (dy * settings.sensitivity).coerceIn(-1.8f, 1.8f),
                )
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]

        // Map portrait device tilt to screen coordinates:
        // Tilting left edge down (+ax) rolls ball left (-X)
        // Tilting bottom edge down (+ay) rolls ball down (+Y)
        val rawX = -ax
        val rawY = ay

        if (!hasInitialSample) {
            filteredX = rawX
            filteredY = rawY
            hasInitialSample = true
        } else {
            val alpha = 0.24f
            filteredX += alpha * (rawX - filteredX)
            filteredY += alpha * (rawY - filteredY)
        }

        _rawFilteredTilt.value = Vec2(filteredX, filteredY)

        // Shake detection via G-force spike
        val gForce = sqrt(ax * ax + ay * ay + az * az) / SensorManager.GRAVITY_EARTH
        if (gForce > 2.45f) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTimestampMs > 1500L) {
                lastShakeTimestampMs = now
                onShakeDetected?.invoke()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No action required
    }
}
