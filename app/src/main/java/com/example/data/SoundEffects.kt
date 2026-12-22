package com.example.data

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundEffects(context: Context) {
    private val appContext = context.applicationContext
    @Volatile
    var enabled: Boolean = true

    private fun playTone(tone: Int, durationMs: Int, volume: Int = 55) {
        if (!enabled) return
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, volume)
            tg.startTone(tone, durationMs)
            // Release after tone completes off the main thread
            Thread {
                try {
                    Thread.sleep((durationMs + 40).toLong())
                } catch (_: InterruptedException) {
                } finally {
                    try {
                        tg.release()
                    } catch (_: Exception) {
                    }
                }
            }.start()
        } catch (_: Exception) {
        }
    }

    private fun vibrate(ms: Long) {
        if (!enabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = appContext.getSystemService(VibratorManager::class.java)
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(ms)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun tap() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 35, 30)
    }

    fun correct() {
        playTone(ToneGenerator.TONE_PROP_ACK, 120, 60)
        vibrate(25L)
    }

    fun wrong() {
        playTone(ToneGenerator.TONE_PROP_NACK, 160, 55)
        vibrate(55L)
    }

    fun flip() {
        playTone(ToneGenerator.TONE_SUP_PIP, 45, 35)
    }

    fun victory() {
        playTone(ToneGenerator.TONE_CDMA_CONFIRM, 240, 70)
        vibrate(70L)
    }

    fun alert() {
        playTone(ToneGenerator.TONE_PROP_BEEP2, 100, 50)
    }
}
