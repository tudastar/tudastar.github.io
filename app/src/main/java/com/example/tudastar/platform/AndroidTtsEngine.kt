package com.example.tudastar.platform

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.tudastar.ui.util.KaraokeTtsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Android TextToSpeech alapú, didaktikai célú szövegfelolvasó (TTS) motor valós idejű "Karaoke" mondatkövetéssel.
 * A kisiskolások látják, hogy a felolvasó hang éppen melyik mondatot olvassa a képernyőn.
 */
class AndroidTtsEngine(context: Context) : KaraokeTtsManager, TextToSpeech.OnInitListener {

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentSentenceIndex = MutableStateFlow(-1)
    override val currentSentenceIndex: StateFlow<Int> = _currentSentenceIndex.asStateFlow()

    private val _speechRate = MutableStateFlow(0.9f) // Kicsit lassabb, érthetőbb beszéd gyerekeknek
    override val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private var sentences: List<String> = emptyList()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val huLocale = Locale("hu", "HU")
            val result = tts.setLanguage(huLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w("KaraokeTts", "A magyar nyelvű TTS nincs letöltve a készülékre, alapértelmezett nyelv használata.")
                tts.language = Locale.getDefault()
            }
            tts.setSpeechRate(_speechRate.value)
            setupProgressListener()
            isInitialized = true
        } else {
            Log.e("KaraokeTts", "TTS inicializálás sikertelen: $status")
        }
    }

    private fun setupProgressListener() {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val index = utteranceId?.toIntOrNull() ?: -1
                _currentSentenceIndex.value = index
                _isPlaying.value = true
            }

            override fun onDone(utteranceId: String?) {
                val index = utteranceId?.toIntOrNull() ?: -1
                if (index >= sentences.size - 1) {
                    _isPlaying.value = false
                    _currentSentenceIndex.value = -1
                }
            }

            override fun onError(utteranceId: String?) {
                _isPlaying.value = false
                _currentSentenceIndex.value = -1
            }
        })
    }

    override fun readCardSentences(textList: List<String>) {
        if (!isInitialized) return
        stop()

        sentences = textList.filter { it.isNotBlank() }
        if (sentences.isEmpty()) return

        _isPlaying.value = true
        for (i in sentences.indices) {
            val queueMode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(sentences[i], queueMode, null, i.toString())
        }
    }

    override fun stop() {
        if (isInitialized) {
            tts.stop()
        }
        _isPlaying.value = false
        _currentSentenceIndex.value = -1
    }

    override fun setSpeed(speed: Float) {
        _speechRate.value = speed
        if (isInitialized) {
            tts.setSpeechRate(speed)
        }
    }

    override fun shutdown() {
        stop()
        tts.shutdown()
    }
}
