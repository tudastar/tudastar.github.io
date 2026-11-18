package com.example.tudastar.ui.util

import com.example.tudastar.platform.Sound
import com.example.tudastar.platform.SoundPlayer

/**
 * Hangeffektek a játékokhoz és a kvízekhez. A hangok szintetizált, lágy, harangszerű effektek
 * (tools/build_sounds.py, app/src/main/res/raw/sfx_*.wav); Androidon SoundPool, böngészőben Web Audio szólaltatja meg.
 * A Profilban kikapcsolhatók (ReadingSettings.soundEnabled).
 */
object SoundManager {

    var isMuted = false
    private var player: SoundPlayer? = null

    fun init(player: SoundPlayer) {
        this.player = player
    }

    private fun play(sound: Sound, volume: Float = 1f) {
        if (isMuted || !ReadingSettings.soundEnabled) return
        player?.play(sound, volume)
    }

    fun playSuccess() = play(Sound.SUCCESS, 0.8f)

    fun playError() = play(Sound.ERROR, 0.7f)

    fun playFanfare() = play(Sound.FANFARE, 0.85f)

    fun playClick() = play(Sound.CLICK, 0.6f)
}
