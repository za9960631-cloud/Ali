package com.example.data.device

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class UrduSpeechManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false
    private var urduAvailable = false

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            val urduPk = Locale("ur", "PK")
            val result = tts?.setLanguage(urduPk)
            urduAvailable = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            tts?.setSpeechRate(0.95f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    _speakingMessageId.value = null
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _speakingMessageId.value = null
                }
            })
        }
    }

    /**
     * Returns true if playback started, false if TTS is unavailable.
     */
    fun speak(messageId: Long, text: String): Boolean {
        val engine = tts ?: return false
        if (!isInitialized) return false

        if (_speakingMessageId.value == messageId) {
            stop()
            return true
        }

        if (!urduAvailable) {
            val fallbackRes = engine.setLanguage(Locale("ur"))
            urduAvailable = fallbackRes != TextToSpeech.LANG_MISSING_DATA &&
                fallbackRes != TextToSpeech.LANG_NOT_SUPPORTED
        }
        if (!urduAvailable) {
            return false
        }

        _speakingMessageId.value = messageId
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "msg_$messageId")
        return true
    }

    fun stop() {
        tts?.stop()
        _speakingMessageId.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _speakingMessageId.value = null
    }
}
