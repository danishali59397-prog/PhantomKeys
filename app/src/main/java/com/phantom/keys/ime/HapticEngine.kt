package com.phantom.keys.ime

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticKind {
    ALPHA,
    MODIFIER,
    TRACKPAD_TICK,
    UNLOCK,
    PANIC_NUKE,
    ERROR
}

class HapticEngine(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun trigger(kind: HapticKind, enabled: Boolean, strength: Float) {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
        val ampScale = strength.coerceIn(0.2f, 1.0f)

        try {
            val effect = when (kind) {
                HapticKind.ALPHA -> VibrationEffect.createOneShot(
                    12L,
                    (110 * ampScale).toInt().coerceIn(20, 255)
                )
                HapticKind.MODIFIER -> VibrationEffect.createOneShot(
                    20L,
                    (175 * ampScale).toInt().coerceIn(30, 255)
                )
                HapticKind.TRACKPAD_TICK -> VibrationEffect.createOneShot(
                    7L,
                    (70 * ampScale).toInt().coerceIn(15, 255)
                )
                HapticKind.UNLOCK -> VibrationEffect.createWaveform(
                    longArrayOf(0, 14, 38, 22),
                    intArrayOf(0, (130 * ampScale).toInt(), 0, (210 * ampScale).toInt()),
                    -1
                )
                HapticKind.PANIC_NUKE -> VibrationEffect.createWaveform(
                    longArrayOf(0, 35, 45, 55),
                    intArrayOf(0, 230, 0, 255),
                    -1
                )
                HapticKind.ERROR -> VibrationEffect.createWaveform(
                    longArrayOf(0, 22, 35, 22),
                    intArrayOf(0, 190, 0, 190),
                    -1
                )
            }
            vibrator.vibrate(effect)
        } catch (_: Exception) {
            // Silently ignore if device rejects vibration effect
        }
    }
}
