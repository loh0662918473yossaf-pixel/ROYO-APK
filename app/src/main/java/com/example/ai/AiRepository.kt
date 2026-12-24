package com.example.ai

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
 * Switchable AI planning contract.
 * Every AI call in NOVA AI is routed through this single interface so
 * Gemini (via Firebase AI Logic) can be connected later without changing UI or tools.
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
}
