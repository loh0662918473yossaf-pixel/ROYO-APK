package com.example.ui.viewmodel

import android.app.Application
import android.media.AudioManager
import android.util.Log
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "NovaViewModel"

enum class NovaInteractionMode {
    CONTROL,
    VOICE_CHAT
}

data class QuickDeviceTelemetry(
    val brightnessPercent: Int = 50,
    val mediaVolumePercent: Int = 50,
    val ringVolumePercent: Int = 50,
    val dndEnabled: Boolean = false
)

data class HistoryInsights(
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val failedTasks: Int = 0,
    val successRatePercent: Int = 0,
    val avgDurationMs: Long = 0L,
    val frequentCommands: List<String> = emptyList()
)

fun computeHistoryInsights(items: List<CommandHistoryEntity>): HistoryInsights {
    if (items.isEmpty()) return HistoryInsights()
    val completed = items.count { it.status == "COMPLETED" }
    val failed = items.count { it.status == "FAILED" }
    val rate = ((completed * 100f) / items.size).toInt().coerceIn(0, 100)
    val avgDuration = items.map { it.durationMs }.average().toLong()
    val frequent = items
        .filter { it.status == "COMPLETED" && it.command.isNotBlank() }
        .groupingBy { it.command.trim() }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key }
        .take(5)
    return HistoryInsights(
        totalTasks = items.size,
        completedTasks = completed,
        failedTasks = failed,
        successRatePercent = rate,
        avgDurationMs = avgDuration,
        frequentCommands = frequent
    )
}

class NovaViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as NovaApplication).container

    val allAiProviders: List<AiProviderDescriptor> = container.geminiRepository.availableProviders

    val settings: StateFlow<NovaSettings> = container.preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NovaSettings())

    val history: StateFlow<List<CommandHistoryEntity>> = container.historyRepository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyInsights: StateFlow<HistoryInsights> = history
        .map { computeHistoryInsights(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryInsights())

    val totalToolsCount: Int = NovaToolType.entries.size

    val savedMemories: StateFlow<List<SavedMemoryEntity>> = container.memoryRepository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val executionSession: StateFlow<ExecutionSessionState> = container.toolExecutor.session
    val taskContext: StateFlow<AgentTaskContext> = container.toolExecutor.taskContext
    val voiceState: StateFlow<VoiceUiState> = container.voiceManager.state
    val voiceRms: StateFlow<Float> = container.voiceManager.rmsLevel
    val isSpeaking: StateFlow<Boolean> = container.voiceReplyManager.isSpeaking
    val accessibilityConnected: StateFlow<Boolean> = NovaAccessibilityService.isConnected
    val currentForegroundPackage: StateFlow<String> = NovaAccessibilityService.currentPackage
    val bubbleRunning: StateFlow<Boolean> = NovaFloatingBubbleService.isRunning

    private val _interactionMode = MutableStateFlow(NovaInteractionMode.CONTROL)
    val interactionMode: StateFlow<NovaInteractionMode> = _interactionMode.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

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
                text = "مرحباً! أنا NOVA AI، متصل الآن بنموذج Gemini Hydrogen المجاني (مع بديل تلقائي Gemini Flash-Lite).\nيمكنك اختيار «التحكم الذكي» لتنفيذ أوامر الهاتف، أو «محادثة صوتية مع AI» للتحدث مباشرة وسماع الرد بالصوت.",
                statusLabel = "Gemini Hydrogen",
                isPlaceholderNotice = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    init {
        refreshSystemState()
    }

    fun setInteractionMode(mode: NovaInteractionMode) {
        _interactionMode.value = mode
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

    fun submitInput(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return
        when (_interactionMode.value) {
            NovaInteractionMode.VOICE_CHAT -> sendAiChat(text)
            NovaInteractionMode.CONTROL -> submitCommand(text)
        }
    }

    fun submitCommand(rawCommand: String) {
        val text = rawCommand.trim()
        if (text.isEmpty()) return

        container.voiceReplyManager.stop()
        _messages.value = _messages.value + ChatMessage(isUser = true, text = text)
        val currentSettings = settings.value
        val lang = currentSettings.languageCode
        val isAr = lang != "en"
        val repo = container.repositoryFor(currentSettings.aiProviderId)

        viewModelScope.launch {
            _isAiThinking.value = true
            val plan: ToolExecutionPlan = try {
                val service = NovaAccessibilityService.instance.value
                val screenText = service?.summarizeScreen(maxItems = 14).orEmpty()
                repo.planCommand(
                    userCommand = text,
                    currentForegroundPackage = currentForegroundPackage.value,
                    visibleScreenText = screenText,
                    languageCode = lang
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini planning timed out", e)
                _isAiThinking.value = false
                val msg = if (isAr) "انتهت مهلة الاتصال بـ Gemini. تحقق من الإنترنت وحاول مجدداً." else "Gemini timed out. Check connection and try again."
                _messages.value = _messages.value + ChatMessage(isUser = false, text = msg, statusLabel = "Timeout", isError = true)
                return@launch
            } catch (e: CancellationException) {
                _isAiThinking.value = false
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini planning failed", e)
                _isAiThinking.value = false
                val msg = if (isAr) {
                    "تعذر التواصل مع Gemini: ${e.localizedMessage ?: "خطأ غير معروف"}"
                } else {
                    "Gemini request failed: ${e.localizedMessage ?: "Unknown error"}"
                }
                _messages.value = _messages.value + ChatMessage(isUser = false, text = msg, statusLabel = "Gemini Error", isError = true)
                return@launch
            }
            _isAiThinking.value = false

            // Pure conversational answer (no device tool needed)
            if (plan.steps.isEmpty()) {
                val reply = if (isAr) plan.summaryAr else plan.summaryEn
                _messages.value = _messages.value + ChatMessage(
                    isUser = false,
                    text = reply,
                    statusLabel = plan.providerName,
                    isPlaceholderNotice = plan.isPlaceholderAi
                )
                if (currentSettings.ttsEnabled) {
                    container.voiceReplyManager.speak(reply, lang, currentSettings.ttsSpeechRate)
                }
                return@launch
            }

            container.toolExecutor.startPlan(
                plan = plan,
                languageIsArabic = isAr,
                confirmSensitiveActions = currentSettings.confirmSensitiveActions,
                onFinished = { finalSession ->
                    refreshSystemState()
                    val summaryLine = when (finalSession.status) {
                        SessionStatus.COMPLETED -> {
                            val richNote = finalSession.steps
                                .lastOrNull { step ->
                                    val msg = step.outputMessage
                                    msg.contains("تم حفظ") ||
                                        msg.contains("تم نسخ") ||
                                        msg.contains("تم فتح رابط") ||
                                        msg.contains("Copied", ignoreCase = true) ||
                                        msg.contains("Saved", ignoreCase = true)
                                }
                                ?.outputMessage
                            richNote ?: finalSession.summary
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
                    if (currentSettings.ttsEnabled) {
                        container.voiceReplyManager.speak(summaryLine, lang, currentSettings.ttsSpeechRate)
                    }
                }
            )
        }
    }

    fun sendAiChat(userText: String) {
        val text = userText.trim()
        if (text.isEmpty()) return

        container.voiceReplyManager.stop()
        val priorHistory = _messages.value
        val placeholderReply = ChatMessage(
            isUser = false,
            text = "",
            statusLabel = "Gemini Hydrogen"
        )
        _messages.value = priorHistory + ChatMessage(isUser = true, text = text) + placeholderReply

        val currentSettings = settings.value
        val lang = currentSettings.languageCode
        val isAr = lang != "en"

        viewModelScope.launch {
            _isAiThinking.value = true
            try {
                val service = NovaAccessibilityService.instance.value
                val screenText = service?.summarizeScreen(maxItems = 12).orEmpty()
                val fullReply = container.geminiRepository.chatStream(
                    history = priorHistory,
                    userMessage = text,
                    currentForegroundPackage = currentForegroundPackage.value,
                    visibleScreenText = screenText,
                    languageCode = lang,
                    onDelta = { partial ->
                        updateMessageText(placeholderReply.id, partial, isError = false)
                    }
                )
                if (fullReply.isBlank()) {
                    val emptyMsg = if (isAr) "عاد النموذج برد فارغ. حاول مرة أخرى." else "Model returned an empty response."
                    updateMessageText(placeholderReply.id, emptyMsg, isError = true)
                } else {
                    updateMessageText(placeholderReply.id, fullReply, isError = false)
                    if (currentSettings.ttsEnabled) {
                        container.voiceReplyManager.speak(
                            text = fullReply,
                            languageCode = lang,
                            speechRate = currentSettings.ttsSpeechRate,
                            onComplete = {
                                if (currentSettings.continuousVoiceChat &&
                                    _interactionMode.value == NovaInteractionMode.VOICE_CHAT
                                ) {
                                    startVoiceRecognition()
                                }
                            }
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice chat timed out", e)
                val msg = if (isAr) "انتهت مهلة الرد. حاول التحدث مجدداً." else "AI reply timed out. Please try again."
                updateMessageText(placeholderReply.id, msg, isError = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice chat failed", e)
                val msg = if (isAr) {
                    "تعذر الرد عبر Gemini: ${e.localizedMessage ?: "خطأ غير معروف"}"
                } else {
                    "Gemini chat error: ${e.localizedMessage ?: "Unknown error"}"
                }
                updateMessageText(placeholderReply.id, msg, isError = true)
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    private fun updateMessageText(id: String, newText: String, isError: Boolean) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == id) msg.copy(text = newText, isError = isError) else msg
        }
    }

    fun speakMessage(text: String) {
        val s = settings.value
        container.voiceReplyManager.speak(text, s.languageCode, s.ttsSpeechRate)
    }

    fun stopSpeaking() {
        container.voiceReplyManager.stop()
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
        container.voiceReplyManager.stop()
        container.toolExecutor.stopImmediately()
        _isAiThinking.value = false
    }

    fun clearTaskContext() {
        container.toolExecutor.clearContext()
    }

    fun startVoiceRecognition() {
        container.voiceReplyManager.stop()
        val lang = settings.value.languageCode
        container.voiceManager.startListening(lang) { recognized ->
            if (_interactionMode.value == NovaInteractionMode.VOICE_CHAT) {
                sendAiChat(recognized)
            } else if (settings.value.voiceAutoExecute) {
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

    fun setAiProvider(providerId: String) {
        viewModelScope.launch { container.preferencesRepository.setAiProvider(providerId) }
    }

    fun setConfirmSensitive(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setConfirmSensitiveActions(enabled) }
    }

    fun setVoiceAutoExecute(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setVoiceAutoExecute(enabled) }
    }

    fun setTtsEnabled(enabled: Boolean) {
        if (!enabled) container.voiceReplyManager.stop()
        viewModelScope.launch { container.preferencesRepository.setTtsEnabled(enabled) }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch { container.preferencesRepository.setTtsSpeechRate(rate) }
    }

    fun setContinuousVoiceChat(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setContinuousVoiceChat(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setHapticFeedback(enabled) }
    }

    fun setBubbleSizeDp(sizeDp: Int) {
        viewModelScope.launch { container.preferencesRepository.setBubbleSizeDp(sizeDp) }
    }

    fun setBubbleOpacity(opacity: Float) {
        viewModelScope.launch { container.preferencesRepository.setBubbleOpacity(opacity) }
    }

    fun setBubbleThemeColor(theme: String) {
        viewModelScope.launch { container.preferencesRepository.setBubbleThemeColor(theme) }
    }

    fun setBubbleShape(shape: String) {
        viewModelScope.launch { container.preferencesRepository.setBubbleShape(shape) }
    }

    fun setBubbleEdgeSnap(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setBubbleEdgeSnap(enabled) }
    }

    fun setBubbleIdleDim(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setBubbleIdleDim(enabled) }
    }

    fun setBubbleActionVisibility(action: String, visible: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setBubbleActionVisibility(action, visible) }
    }

    override fun onCleared() {
        container.voiceManager.stopListening()
        container.voiceReplyManager.shutdown()
        super.onCleared()
    }
}
