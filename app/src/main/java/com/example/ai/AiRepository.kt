package com.example.ai

import com.example.controller.ChatMessage
import com.example.controller.ToolExecutionPlan

data class AiProviderDescriptor(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val isAvailable: Boolean,
    val requiresFirebase: Boolean,
    val statusNoteAr: String,
    val statusNoteEn: String
)

/**
 * Switchable AI contract supporting both phone-control planning and
 * streaming multi-turn voice/text chat via Firebase AI Logic (Gemini).
 */
interface AiRepository {
    val activeProvider: AiProviderDescriptor
    val availableProviders: List<AiProviderDescriptor>

    suspend fun planCommand(
        userCommand: String,
        currentForegroundPackage: String,
        visibleScreenText: String,
        languageCode: String
    ): ToolExecutionPlan

    suspend fun chatStream(
        history: List<ChatMessage>,
        userMessage: String,
        currentForegroundPackage: String,
        visibleScreenText: String,
        languageCode: String,
        onDelta: (accumulatedText: String) -> Unit
    ): String {
        throw UnsupportedOperationException("Voice/Text AI chat requires Gemini via Firebase AI Logic.")
    }
}
