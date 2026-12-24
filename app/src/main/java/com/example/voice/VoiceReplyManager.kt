package com.example.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Official on-device Android TextToSpeech wrapper so NOVA AI can speak replies
 * aloud during voice conversations and phone-control feedback.
 */
class VoiceReplyManager(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingCallback: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            val cb = pendingCallback
                            pendingCallback = null
                            if (cb != null) mainHandler.post(cb)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            pendingCallback = null
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            pendingCallback = null
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        }.onFailure {
            Log.e(TAG, "Unable to initialize TextToSpeech", it)
        }
    }

    fun speak(
        text: String,
        languageCode: String,
        speechRate: Float = 1.0f,
        onComplete: (() -> Unit)? = null
    ) {
        val clean = sanitizeForSpeech(text)
        if (clean.isBlank() || !isInitialized) {
            onComplete?.invoke()
            return
        }
        val engine = tts ?: run {
            onComplete?.invoke()
            return
        }

        val locale = if (languageCode == "en") Locale.US else Locale.forLanguageTag("ar-SA")
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(if (languageCode == "en") Locale.ENGLISH else Locale.forLanguageTag("ar"))
        }
        engine.setSpeechRate(speechRate.coerceIn(0.75f, 1.5f))
        pendingCallback = onComplete
        _isSpeaking.value = true
        val id = UUID.randomUUID().toString()
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun stop() {
        pendingCallback = null
        _isSpeaking.value = false
        tts?.runCatching { stop() }
    }

    fun shutdown() {
        stop()
        tts?.runCatching { shutdown() }
        tts = null
        isInitialized = false
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("[*_#`~]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(700)
    }

    companion object {
        private const val TAG = "VoiceReplyManager"
    }
}
