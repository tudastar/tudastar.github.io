package com.example.tudastar.ui.util

import kotlinx.coroutines.flow.StateFlow

/**
 * Didaktikai célú szövegfelolvasó (TTS) valós idejű "Karaoke" mondatkövetéssel: a kisiskolások látják,
 * hogy a felolvasó hang éppen melyik mondatot olvassa. Androidon TextToSpeech, böngészőben Web Speech API.
 */
interface KaraokeTtsManager {
    val isPlaying: StateFlow<Boolean>
    val currentSentenceIndex: StateFlow<Int>
    val speechRate: StateFlow<Float>

    fun readCardSentences(textList: List<String>)
    fun stop()
    fun setSpeed(speed: Float)
    fun shutdown()
}
