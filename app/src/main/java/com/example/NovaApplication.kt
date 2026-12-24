package com.example

import android.app.Application
import android.content.Context
import com.example.ai.AiRepository
import com.example.ai.FirebaseGeminiRepository
import com.example.ai.OfflineCommandPlannerRepository
import com.example.controller.SystemControlTools
import com.example.controller.ToolExecutor
import com.example.data.HistoryRepository
import com.example.data.MemoryRepository
import com.example.data.NovaDatabase
import com.example.data.NovaPreferencesRepository
import com.example.permissions.PermissionStatusManager
import com.example.voice.VoiceInputManager
import com.example.voice.VoiceReplyManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = NovaDatabase.getInstance(appContext)

    val historyRepository = HistoryRepository(database.commandHistoryDao())
    val memoryRepository = MemoryRepository(database.savedMemoryDao())
    val preferencesRepository = NovaPreferencesRepository(appContext)
    val permissionManager = PermissionStatusManager(appContext)
    val systemTools = SystemControlTools(appContext)
    val toolExecutor = ToolExecutor(systemTools, historyRepository, memoryRepository)
    val voiceManager = VoiceInputManager(appContext)
    val voiceReplyManager = VoiceReplyManager(appContext)

    // Primary AI: Gemini Hydrogen (gemini-4-hydrogen, LOW) with automatic gemini-3.5-flash-lite failover.
    val geminiRepository: AiRepository = FirebaseGeminiRepository()
    // User-selectable offline fallback planner for common device commands without internet.
    val offlineRepository: AiRepository = OfflineCommandPlannerRepository()

    fun repositoryFor(providerId: String): AiRepository = when (providerId) {
        "offline_planner" -> offlineRepository
        else -> geminiRepository
    }
}

class NovaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
