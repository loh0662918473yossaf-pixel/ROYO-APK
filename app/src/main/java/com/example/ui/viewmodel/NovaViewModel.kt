package com.example.ui.viewmodel

import android.app.Application
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NovaApplication
import com.example.ai.AiProviderDescriptor
import com.example.controller.AgentTaskContext
import com.example.controller.ChatMessage
import com.example.controller.ExecutionSessionState
import com.example.controller.InstalledAppInfo
import com.example.controller.NovaAccessibilityService
import com.example.controller.NovaToolType
import com.example.controller.PermissionRequirement
import com.example.controller.RiskLevel
import com.example.controller.ScreenNodeInfo
import com.example.controller.SessionStatus
import com.example.controller.ToolCall
import com.example.controller.ToolExecutionPlan
import com.example.data.CommandHistoryEntity
import com.example.data.NovaSettings
import com.example.data.SavedMemoryEntity
import com.example.overlay.NovaFloatingBubbleService
import com.example.permissions.NovaPermissionsSnapshot
import com.example.voice.VoiceUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuickDeviceTelemetry(
    val brightnessPercent: Int = 50,
    val mediaVolumePercent: Int = 50,
    val ringVolumePercent: Int = 50,
    val dndEnabled: Boolean = false
)

class NovaViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as NovaApplication).container

    val aiProvider: AiProviderDescriptor = container.aiRepository.activeProvider
    val allAiProviders: List<AiProviderDescriptor> = container.aiRepository.availableProviders

    val settings: StateFlow<NovaSettings> = container.preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NovaSettings())

    val history: StateFlow<List<CommandHistoryEntity>> = container.historyRepository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedMemories: StateFlow<List<SavedMemoryEntity>> = container.memoryRepository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val executionSession: StateFlow<ExecutionSessionState> = container.toolExecutor.session
    val taskContext: StateFlow<AgentTaskContext> = container.toolExecutor.taskContext
    val voiceState: StateFlow<VoiceUiState> = container.voiceManager.state
    val voiceRms: StateFlow<Float> = container.voiceManager.rmsLevel
    val accessibilityConnected: StateFlow<Boolean> = NovaAccessibilityService.isConnected
    val currentForegroundPackage: StateFlow<String> = NovaAccessibilityService.currentPackage
    val bubbleRunning: StateFlow<Boolean> = NovaFloatingBubbleService.isRunning

    private val _permissions = MutableStateFlow(container.permissionManager.snapshot())
    val permissions: StateFlow<NovaPermissionsSnapshot> = _permissions.asStateFlow()

    private val _telemetry = MutableStateFlow(QuickDeviceTelemetry())
    val telemetry: StateFlow<QuickDeviceTelemetry> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _screenNodes = MutableStateFlow<List<ScreenNodeInfo>>(emptyList())
    val screenNodes: StateFlow<List<ScreenNodeInfo>> = _screenNodes.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                isUser = false,
                text = "مرحباً، أنا NOVA AI. يمكنني الآن تنفيذ مهام متعددة الخطوات بحلقة (ملاحظة ← تحليل ← تنفيذ ← تحقق)، وقراءة الشاشة وفتح أول نتيجة وحفظ الأسماء في ذاكرتي.\nملاحظة: يعمل حالياً وكيل الأوامر المحلي (تجريبي) لأن إعداد Firebase غير مفعل، بينما أوامر التحكم بالهاتف تعمل فعلياً.",
                statusLabel = "Offline Agent",
                isPlaceholderNotice = true
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    init {
        refreshSystemState()
    }

    fun refreshSystemState() {
        _permissions.value = container.permissionManager.snapshot()
        _telemetry.value = QuickDeviceTelemetry(
            brightnessPercent = container.systemTools.getCurrentBrightnessPercent(),
            mediaVolumePercent = container.systemTools.getVolumePercent(AudioManager.STREAM_MUSIC),
            ringVolumePercent = container.systemTools.getVolumePercent(AudioManager.STREAM_RING),
            dndEnabled = container.systemTools.isDoNotDisturbActive()
        )
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                container.systemTools.listLaunchableApps()
            }
            _installedApps.value = apps
        }
    }

    fun submitCommand(rawCommand: String) {
        val text = rawCommand.trim()
        if (text.isEmpty()) return

        _messages.value = _messages.value + ChatMessage(isUser = true, text = text)
        val lang = settings.value.languageCode
        val isAr = lang != "en"

        viewModelScope.launch {
            val service = NovaAccessibilityService.instance.value
            val screenText = service?.summarizeScreen(maxItems = 12).orEmpty()
            val plan = container.aiRepository.planCommand(
                userCommand = text,
                currentForegroundPackage = currentForegroundPackage.value,
                visibleScreenText = screenText,
                languageCode = lang
            )

            container.toolExecutor.startPlan(
                plan = plan,
                languageIsArabic = isAr,
                confirmSensitiveActions = settings.value.confirmSensitiveActions,
                onFinished = { finalSession ->
                    refreshSystemState()
                    val summaryLine = when (finalSession.status) {
                        SessionStatus.COMPLETED -> {
                            val savedNote = finalSession.steps
                                .lastOrNull { it.outputMessage.contains("تم حفظ") }
                                ?.outputMessage
                            savedNote ?: finalSession.summary
                        }
                        SessionStatus.CANCELLED -> if (isAr) "تم إيقاف تنفيذ الأمر." else "Command stopped."
                        SessionStatus.FAILED -> {
                            finalSession.steps.firstOrNull { it.outputMessage.isNotBlank() && it.status.name == "FAILED" }?.outputMessage
                                ?: if (isAr) "تعذر إكمال بعض الخطوات." else "Some steps failed."
                        }
                        else -> finalSession.summary
                    }
                    _messages.value = _messages.value + ChatMessage(
                        isUser = false,
                        text = summaryLine,
                        statusLabel = finalSession.providerName,
                        isPlaceholderNotice = finalSession.isPlaceholderAi,
                        planSteps = finalSession.steps,
                        isError = finalSession.status == SessionStatus.FAILED
                    )
                }
            )
        }
    }

    fun runDirectTool(call: ToolCall) {
        val isAr = settings.value.languageCode != "en"
        val plan = ToolExecutionPlan(
            originalCommand = if (isAr) call.titleAr else call.titleEn,
            summaryAr = call.titleAr,
            summaryEn = call.titleEn,
            steps = listOf(call),
            providerName = "أداة نظام مباشرة",
            isPlaceholderAi = false
        )
        container.toolExecutor.startPlan(
            plan = plan,
            languageIsArabic = isAr,
            confirmSensitiveActions = settings.value.confirmSensitiveActions,
            onFinished = { refreshSystemState() }
        )
    }

    fun confirmPendingAction(approved: Boolean) {
        container.toolExecutor.respondToConfirmation(approved)
    }

    fun stopImmediately() {
        container.voiceManager.stopListening()
        container.toolExecutor.stopImmediately()
    }

    fun clearTaskContext() {
        container.toolExecutor.clearContext()
    }

    fun startVoiceRecognition() {
        val lang = settings.value.languageCode
        container.voiceManager.startListening(lang) { recognized ->
            if (settings.value.voiceAutoExecute) {
                submitCommand(recognized)
            } else {
                _messages.value = _messages.value + ChatMessage(isUser = true, text = recognized)
            }
        }
    }

    fun stopVoiceRecognition() {
        container.voiceManager.stopListening()
    }

    fun clearVoiceError() {
        container.voiceManager.clearError()
    }

    fun inspectCurrentScreen() {
        val service = NovaAccessibilityService.instance.value
        _screenNodes.value = service?.readScreenNodes(60).orEmpty()
    }

    fun setBrightnessQuick(percent: Int) {
        runDirectTool(
            ToolCall(
                tool = NovaToolType.SET_BRIGHTNESS,
                titleAr = "ضبط سطوع الشاشة إلى $percent%",
                titleEn = "Set brightness to $percent%",
                params = mapOf("level" to percent.toString()),
                requiredPermission = PermissionRequirement.WRITE_SETTINGS
            )
        )
    }

    fun setVolumeQuick(stream: String, percent: Int) {
        runDirectTool(
            ToolCall(
                tool = NovaToolType.SET_VOLUME,
                titleAr = "ضبط الصوت ($stream) إلى $percent%",
                titleEn = "Set $stream volume to $percent%",
                params = mapOf("stream" to stream, "level" to percent.toString())
            )
        )
    }

    fun toggleDndQuick(enable: Boolean) {
        runDirectTool(
            ToolCall(
                tool = NovaToolType.SET_DND,
                titleAr = if (enable) "تفعيل وضع عدم الإزعاج" else "إيقاف وضع عدم الإزعاج",
                titleEn = if (enable) "Enable Do Not Disturb" else "Disable Do Not Disturb",
                params = mapOf("enabled" to enable.toString()),
                requiredPermission = PermissionRequirement.NOTIFICATION_POLICY,
                riskLevel = RiskLevel.SENSITIVE,
                confirmationPromptAr = if (enable) "تفعيل وضع عدم الإزعاج الآن؟" else "إيقاف وضع عدم الإزعاج الآن؟"
            )
        )
    }

    fun openSettingsSection(section: String, labelAr: String) {
        runDirectTool(
            ToolCall(
                tool = NovaToolType.OPEN_SETTINGS,
                titleAr = "فتح $labelAr",
                titleEn = "Open $section settings",
                params = mapOf("section" to section),
                verifyScreenChange = true
            )
        )
    }

    fun launchApp(app: InstalledAppInfo) {
        runDirectTool(
            ToolCall(
                tool = NovaToolType.OPEN_APP,
                titleAr = "فتح تطبيق ${app.label}",
                titleEn = "Open ${app.label}",
                params = mapOf("app" to app.packageName),
                verifyScreenChange = true
            )
        )
    }

    fun openPermissionSettings(req: PermissionRequirement) {
        when (req) {
            PermissionRequirement.ACCESSIBILITY -> container.permissionManager.openAccessibilitySettings()
            PermissionRequirement.OVERLAY -> container.permissionManager.openOverlaySettings()
            PermissionRequirement.WRITE_SETTINGS -> container.permissionManager.openWriteSettings()
            PermissionRequirement.NOTIFICATION_POLICY -> container.permissionManager.openDndPolicySettings()
            PermissionRequirement.MICROPHONE -> container.permissionManager.openAppDetailsSettings()
            PermissionRequirement.NONE -> Unit
        }
    }

    fun toggleFloatingBubble(enable: Boolean) {
        val ctx = getApplication<Application>()
        if (enable) {
            if (_permissions.value.overlayGranted) {
                NovaFloatingBubbleService.start(ctx)
            } else {
                container.permissionManager.openOverlaySettings()
            }
        } else {
            NovaFloatingBubbleService.stop(ctx)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { container.historyRepository.deleteById(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { container.historyRepository.clearAll() }
    }

    fun deleteMemoryItem(id: Long) {
        viewModelScope.launch { container.memoryRepository.deleteById(id) }
    }

    fun clearAllMemories() {
        viewModelScope.launch { container.memoryRepository.clearAll() }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { container.preferencesRepository.setLanguage(code) }
    }

    fun setConfirmSensitive(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setConfirmSensitiveActions(enabled) }
    }

    fun setVoiceAutoExecute(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setVoiceAutoExecute(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setHapticFeedback(enabled) }
    }

    override fun onCleared() {
        container.voiceManager.stopListening()
        super.onCleared()
    }
}
