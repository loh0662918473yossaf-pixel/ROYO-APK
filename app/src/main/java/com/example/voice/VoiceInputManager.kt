package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object Listening : VoiceUiState
    data class Partial(val text: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

/**
 * Official on-device Android SpeechRecognizer wrapper supporting Arabic & English.
 */
class VoiceInputManager(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(languageCode: String, onFinalResult: (String) -> Unit) {
        if (!isAvailable()) {
            _state.value = VoiceUiState.Error("خدمة التعرف على الصوت غير متاحة على هذا الجهاز.")
            return
        }
        stopListening()

        val localeTag = when (languageCode) {
            "en" -> "en-US"
            else -> "ar-SA"
        }

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = VoiceUiState.Listening
            }

            override fun onBeginningOfSpeech() {
                _state.value = VoiceUiState.Listening
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                _rmsLevel.value = 0f
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "تعذر تسجيل الصوت من الميكروفون."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يلزم منح صلاحية الميكروفون أولاً."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "يلزم اتصال بالإنترنت للتعرف الصوتي السريع."
                    SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم التقاط أمر واضح، حاول التحدث مجدداً."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهى وقت الاستماع دون صوت."
                    else -> "تعذر إتمام التعرف الصوتي (رمز $error)."
                }
                _state.value = VoiceUiState.Error(msg)
            }

            override fun onResults(results: Bundle?) {
                _rmsLevel.value = 0f
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                _state.value = VoiceUiState.Idle
                if (text.isNotEmpty()) {
                    onFinalResult(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    _state.value = VoiceUiState.Partial(text)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching {
            sr.startListening(intent)
            _state.value = VoiceUiState.Listening
        }.onFailure {
            _state.value = VoiceUiState.Error("تعذر تشغيل الميكروفون: ${it.localizedMessage}")
        }
    }

    fun stopListening() {
        _rmsLevel.value = 0f
        recognizer?.runCatching {
            stopListening()
            cancel()
            destroy()
        }
        recognizer = null
        if (_state.value !is VoiceUiState.Error) {
            _state.value = VoiceUiState.Idle
        }
    }

    fun clearError() {
        if (_state.value is VoiceUiState.Error) {
            _state.value = VoiceUiState.Idle
        }
    }
}
