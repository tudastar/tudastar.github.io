package com.example.tudastar.ui.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

/**
 * Offline hangeffekt-kezelő a játékokhoz és a kvízekhez.
 * Az Android beépített ToneGenerator motorját használja, így külső audio assetek nélkül,
 * azonnal és 100% offline működik minden készüléken.
 */
object SoundManager {

    var isMuted = false
    private var toneGen: ToneGenerator? = null

    init {
        try {
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
        } catch (e: Exception) {
            Log.w("SoundManager", "Nem sikerült a ToneGenerator inicializálása", e)
        }
    }

    fun playSuccess() {
        if (isMuted) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_PROMPT, 150)
        } catch (_: Exception) {}
    }

    fun playError() {
        if (isMuted) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_NACK, 200)
        } catch (_: Exception) {}
    }

    fun playFanfare() {
        if (isMuted) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_CDMA_ALERT_NETWORK_LITE, 400)
        } catch (_: Exception) {}
    }

    fun playClick() {
        if (isMuted) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 50)
        } catch (_: Exception) {}
    }
}
