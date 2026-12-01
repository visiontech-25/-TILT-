package com.example.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsManager(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastWallTapMs = 0L

    fun tapWall(enabled: Boolean) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastWallTapMs < 75L) return
        lastWallTapMs = now
        vibrateOneShot(durationMs = 14L, amplitude = 75)
    }

    fun gatePass(enabled: Boolean) {
        if (!enabled) return
        vibrateOneShot(durationMs = 18L, amplitude = 100)
    }

    fun holeFall(enabled: Boolean) {
        if (!enabled) return
        vibratePattern(longArrayOf(0L, 45L, 35L, 70L), intArrayOf(0, 180, 0, 220))
    }

    fun levelComplete(enabled: Boolean) {
        if (!enabled) return
        vibratePattern(longArrayOf(0L, 35L, 40L, 65L), intArrayOf(0, 150, 0, 230))
    }

    fun gameOver(enabled: Boolean) {
        if (!enabled) return
        vibrateOneShot(durationMs = 140L, amplitude = 210)
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: SecurityException) {
        }
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        } catch (_: SecurityException) {
        }
    }
}
