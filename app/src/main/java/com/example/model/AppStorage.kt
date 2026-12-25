package com.example.model

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class AppStorage(context: Context) {
    private val prefs = context.getSharedPreferences("fitbreath_prefs", Context.MODE_PRIVATE)

    var totalBreathSeconds: Int
        get() = prefs.getInt("total_breath_seconds", 0)
        set(value) = prefs.edit().putInt("total_breath_seconds", value).apply()

    var totalGymSetsDone: Int
        get() = prefs.getInt("total_gym_sets", 0)
        set(value) = prefs.edit().putInt("total_gym_sets", value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()

    var vibrationEnabled: Boolean
        get() = prefs.getBoolean("vibration_enabled", true)
        set(value) = prefs.edit().putBoolean("vibration_enabled", value).apply()

    fun resetAll() {
        prefs.edit().clear().apply()
    }
}

fun playBeep(enabled: Boolean, toneType: Int = ToneGenerator.TONE_PROP_BEEP) {
    if (!enabled) return
    try {
        val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        toneGen.startTone(toneType, 150)
    } catch (_: Exception) {}
}

fun triggerVibrate(context: Context, enabled: Boolean, durationMs: Long = 120L) {
    if (!enabled) return
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    } catch (_: Exception) {}
}
