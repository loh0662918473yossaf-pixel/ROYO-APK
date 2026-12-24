package com.example

import android.app.Application
import android.content.Context
import com.example.ai.AiRepository
import com.example.ai.OfflineCommandPlannerRepository
import com.example.controller.SystemControlTools
import com.example.controller.ToolExecutor
import com.example.data.HistoryRepository
import com.example.data.MemoryRepository
import com.example.data.NovaDatabase
import com.example.data.NovaPreferencesRepository
import com.example.permissions.PermissionStatusManager
import com.example.voice.VoiceInputManager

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

    // Switchable AI repository — backed by clearly labeled offline placeholder agent planner
    // because Firebase setup was declined by the user.
    val aiRepository: AiRepository = OfflineCommandPlannerRepository()
}

class NovaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
