package com.example.tudastar.ui.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.example.tudastar.R

/**
 * Hangeffektek a játékokhoz és a kvízekhez. A hangok szintetizált, lágy, harangszerű effektek
 * (tools/build_sounds.py, res/raw/sfx_*.wav), SoundPoollal késleltetés nélkül szólnak, 100% offline.
 * A Profilban kikapcsolhatók (ReadingSettings.soundEnabled).
 */
object SoundManager {

    var isMuted = false
    private var pool: SoundPool? = null
    private val ids = mutableMapOf<Int, Int>()

    fun init(context: Context) {
        if (pool != null) return
        try {
            val p = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
            for (res in listOf(R.raw.sfx_click, R.raw.sfx_success, R.raw.sfx_error, R.raw.sfx_fanfare)) {
                ids[res] = p.load(context, res, 1)
            }
            pool = p
        } catch (e: Exception) {
            Log.w("SoundManager", "A hangeffektek betöltése nem sikerült", e)
        }
    }

    private fun play(res: Int, volume: Float = 1f) {
        if (isMuted || !ReadingSettings.soundEnabled) return
        val id = ids[res] ?: return
        pool?.play(id, volume, volume, 1, 0, 1f)
    }

    fun playSuccess() = play(R.raw.sfx_success, 0.8f)

    fun playError() = play(R.raw.sfx_error, 0.7f)

    fun playFanfare() = play(R.raw.sfx_fanfare, 0.85f)

    fun playClick() = play(R.raw.sfx_click, 0.6f)
}
