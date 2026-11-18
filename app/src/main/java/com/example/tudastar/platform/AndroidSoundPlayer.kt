package com.example.tudastar.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.example.tudastar.R

/**
 * Hangeffektek SoundPoollal: késleltetés nélkül szólnak, 100% offline.
 * A hangok szintetizált, lágy, harangszerű effektek (tools/build_sounds.py, res/raw/sfx_*.wav).
 */
class AndroidSoundPlayer(context: Context) : SoundPlayer {

    private var pool: SoundPool? = null
    private val ids = mutableMapOf<Sound, Int>()

    init {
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
            val resources = mapOf(
                Sound.CLICK to R.raw.sfx_click,
                Sound.SUCCESS to R.raw.sfx_success,
                Sound.ERROR to R.raw.sfx_error,
                Sound.FANFARE to R.raw.sfx_fanfare
            )
            for ((sound, res) in resources) ids[sound] = p.load(context, res, 1)
            pool = p
        } catch (e: Exception) {
            Log.w("SoundManager", "A hangeffektek betöltése nem sikerült", e)
        }
    }

    override fun play(sound: Sound, volume: Float) {
        val id = ids[sound] ?: return
        pool?.play(id, volume, volume, 1, 0, 1f)
    }
}
