package com.wird.ibadah.system

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsHelper(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(VibratorManager::class.java)
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun vibrate(pattern: String, enabled: Boolean) {
        val vib = vibrator ?: return
        if (!enabled || !vib.hasVibrator()) return
        val timings: LongArray = when (pattern) {
            "count" -> longArrayOf(0, 14)
            "favorite" -> longArrayOf(0, 18, 45, 22)
            "success" -> longArrayOf(0, 20, 40, 28, 40, 35)
            else -> longArrayOf(0, 10)
        }
        val amplitudes = when (pattern) {
            "count" -> intArrayOf(0, 140)
            "favorite" -> intArrayOf(0, 160, 0, 200)
            "success" -> intArrayOf(0, 150, 0, 190, 0, 220)
            else -> intArrayOf(0, 90)
        }
        runCatching {
            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }
}
