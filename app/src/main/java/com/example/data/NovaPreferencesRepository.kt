package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.novaDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_settings")

data class NovaSettings(
    val languageCode: String = "ar",
    val confirmSensitiveActions: Boolean = true,
    val aiProviderId: String = "firebase_gemini",
    val hapticFeedback: Boolean = true,
    val voiceAutoExecute: Boolean = true,
    val ttsEnabled: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val continuousVoiceChat: Boolean = false,
    val bubbleSizeDp: Int = 58,
    val bubbleOpacity: Float = 0.96f,
    val bubbleThemeColor: String = "CYAN",
    val bubbleShape: String = "CIRCLE",
    val bubbleEdgeSnap: Boolean = true,
    val bubbleIdleDim: Boolean = true,
    val bubbleActionVoice: Boolean = true,
    val bubbleActionChat: Boolean = true,
    val bubbleActionRead: Boolean = true,
    val bubbleActionBack: Boolean = true,
    val bubbleActionHome: Boolean = false
)

class NovaPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val CONFIRM_SENSITIVE = booleanPreferencesKey("confirm_sensitive_actions")
        val AI_PROVIDER = stringPreferencesKey("ai_provider_id")
        val HAPTIC = booleanPreferencesKey("haptic_feedback")
        val VOICE_AUTO_EXECUTE = booleanPreferencesKey("voice_auto_execute")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val TTS_RATE = floatPreferencesKey("tts_speech_rate")
        val CONTINUOUS_VOICE_CHAT = booleanPreferencesKey("continuous_voice_chat")
        val BUBBLE_SIZE_DP = intPreferencesKey("bubble_size_dp")
        val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
        val BUBBLE_THEME = stringPreferencesKey("bubble_theme_color")
        val BUBBLE_SHAPE = stringPreferencesKey("bubble_shape")
        val BUBBLE_EDGE_SNAP = booleanPreferencesKey("bubble_edge_snap")
        val BUBBLE_IDLE_DIM = booleanPreferencesKey("bubble_idle_dim")
        val BUBBLE_ACTION_VOICE = booleanPreferencesKey("bubble_action_voice")
        val BUBBLE_ACTION_CHAT = booleanPreferencesKey("bubble_action_chat")
        val BUBBLE_ACTION_READ = booleanPreferencesKey("bubble_action_read")
        val BUBBLE_ACTION_BACK = booleanPreferencesKey("bubble_action_back")
        val BUBBLE_ACTION_HOME = booleanPreferencesKey("bubble_action_home")
    }

    val settingsFlow: Flow<NovaSettings> = context.novaDataStore.data.map { prefs ->
        NovaSettings(
            languageCode = prefs[Keys.LANGUAGE] ?: "ar",
            confirmSensitiveActions = prefs[Keys.CONFIRM_SENSITIVE] ?: true,
            aiProviderId = prefs[Keys.AI_PROVIDER] ?: "firebase_gemini",
            hapticFeedback = prefs[Keys.HAPTIC] ?: true,
            voiceAutoExecute = prefs[Keys.VOICE_AUTO_EXECUTE] ?: true,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            ttsSpeechRate = (prefs[Keys.TTS_RATE] ?: 1.0f).coerceIn(0.75f, 1.5f),
            continuousVoiceChat = prefs[Keys.CONTINUOUS_VOICE_CHAT] ?: false,
            bubbleSizeDp = (prefs[Keys.BUBBLE_SIZE_DP] ?: 58).coerceIn(48, 76),
            bubbleOpacity = (prefs[Keys.BUBBLE_OPACITY] ?: 0.96f).coerceIn(0.40f, 1.0f),
            bubbleThemeColor = prefs[Keys.BUBBLE_THEME] ?: "CYAN",
            bubbleShape = prefs[Keys.BUBBLE_SHAPE] ?: "CIRCLE",
            bubbleEdgeSnap = prefs[Keys.BUBBLE_EDGE_SNAP] ?: true,
            bubbleIdleDim = prefs[Keys.BUBBLE_IDLE_DIM] ?: true,
            bubbleActionVoice = prefs[Keys.BUBBLE_ACTION_VOICE] ?: true,
            bubbleActionChat = prefs[Keys.BUBBLE_ACTION_CHAT] ?: true,
            bubbleActionRead = prefs[Keys.BUBBLE_ACTION_READ] ?: true,
            bubbleActionBack = prefs[Keys.BUBBLE_ACTION_BACK] ?: true,
            bubbleActionHome = prefs[Keys.BUBBLE_ACTION_HOME] ?: false
        )
    }

    suspend fun setLanguage(code: String) {
        context.novaDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setConfirmSensitiveActions(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.CONFIRM_SENSITIVE] = enabled }
    }

    suspend fun setAiProvider(providerId: String) {
        context.novaDataStore.edit { it[Keys.AI_PROVIDER] = providerId }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.HAPTIC] = enabled }
    }

    suspend fun setVoiceAutoExecute(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.VOICE_AUTO_EXECUTE] = enabled }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.novaDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.75f, 1.5f) }
    }

    suspend fun setContinuousVoiceChat(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.CONTINUOUS_VOICE_CHAT] = enabled }
    }

    suspend fun setBubbleSizeDp(sizeDp: Int) {
        context.novaDataStore.edit { it[Keys.BUBBLE_SIZE_DP] = sizeDp.coerceIn(48, 76) }
    }

    suspend fun setBubbleOpacity(opacity: Float) {
        context.novaDataStore.edit { it[Keys.BUBBLE_OPACITY] = opacity.coerceIn(0.40f, 1.0f) }
    }

    suspend fun setBubbleThemeColor(theme: String) {
        context.novaDataStore.edit { it[Keys.BUBBLE_THEME] = theme }
    }

    suspend fun setBubbleShape(shape: String) {
        context.novaDataStore.edit { it[Keys.BUBBLE_SHAPE] = shape }
    }

    suspend fun setBubbleEdgeSnap(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.BUBBLE_EDGE_SNAP] = enabled }
    }

    suspend fun setBubbleIdleDim(enabled: Boolean) {
        context.novaDataStore.edit { it[Keys.BUBBLE_IDLE_DIM] = enabled }
    }

    suspend fun setBubbleActionVisibility(action: String, visible: Boolean) {
        context.novaDataStore.edit {
            when (action) {
                "voice" -> it[Keys.BUBBLE_ACTION_VOICE] = visible
                "chat" -> it[Keys.BUBBLE_ACTION_CHAT] = visible
                "read" -> it[Keys.BUBBLE_ACTION_READ] = visible
                "back" -> it[Keys.BUBBLE_ACTION_BACK] = visible
                "home" -> it[Keys.BUBBLE_ACTION_HOME] = visible
            }
        }
    }
}
