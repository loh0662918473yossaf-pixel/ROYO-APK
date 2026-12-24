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
    val aiProviderId: String = "offline_planner",
    val hapticFeedback: Boolean = true,
    val voiceAutoExecute: Boolean = true,
    val bubbleSizeDp: Int = 58,
    val bubbleOpacity: Float = 0.96f
)

class NovaPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val CONFIRM_SENSITIVE = booleanPreferencesKey("confirm_sensitive_actions")
        val AI_PROVIDER = stringPreferencesKey("ai_provider_id")
        val HAPTIC = booleanPreferencesKey("haptic_feedback")
        val VOICE_AUTO_EXECUTE = booleanPreferencesKey("voice_auto_execute")
        val BUBBLE_SIZE_DP = intPreferencesKey("bubble_size_dp")
        val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
    }

    val settingsFlow: Flow<NovaSettings> = context.novaDataStore.data.map { prefs ->
        NovaSettings(
            languageCode = prefs[Keys.LANGUAGE] ?: "ar",
            confirmSensitiveActions = prefs[Keys.CONFIRM_SENSITIVE] ?: true,
            aiProviderId = prefs[Keys.AI_PROVIDER] ?: "offline_planner",
            hapticFeedback = prefs[Keys.HAPTIC] ?: true,
            voiceAutoExecute = prefs[Keys.VOICE_AUTO_EXECUTE] ?: true,
            bubbleSizeDp = (prefs[Keys.BUBBLE_SIZE_DP] ?: 58).coerceIn(48, 74),
            bubbleOpacity = (prefs[Keys.BUBBLE_OPACITY] ?: 0.96f).coerceIn(0.45f, 1.0f)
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

    suspend fun setBubbleSizeDp(sizeDp: Int) {
        context.novaDataStore.edit { it[Keys.BUBBLE_SIZE_DP] = sizeDp.coerceIn(48, 74) }
    }

    suspend fun setBubbleOpacity(opacity: Float) {
        context.novaDataStore.edit { it[Keys.BUBBLE_OPACITY] = opacity.coerceIn(0.45f, 1.0f) }
    }
}
