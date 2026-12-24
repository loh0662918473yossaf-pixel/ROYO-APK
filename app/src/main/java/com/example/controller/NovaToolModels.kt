package com.example.controller

import java.util.UUID

enum class NovaToolType(val id: String, val labelAr: String, val labelEn: String) {
    OPEN_APP("open_app", "فتح تطبيق", "Open App"),
    SEARCH_YOUTUBE("search_youtube", "بحث في YouTube", "Search YouTube"),
    SEARCH_WEB("search_web", "بحث في الويب", "Search Web"),
    SEARCH_PLAY_STORE("search_play_store", "بحث في المتجر", "Search Play Store"),
    OPEN_SETTINGS("open_settings", "فتح قسم الإعدادات", "Open Settings Section"),
    SET_BRIGHTNESS("set_brightness", "ضبط سطوع الشاشة", "Set Brightness"),
    SET_DND("set_dnd", "وضع عدم الإزعاج", "Do Not Disturb"),
    SET_VOLUME("set_volume", "ضبط مستوى الصوت", "Set Volume"),
    COMPOSE_MESSAGE("compose_message", "كتابة رسالة", "Compose Message"),
    COPY_TEXT("copy_text", "نسخ نص إلى الحافظة", "Copy to Clipboard"),
    SHARE_TEXT("share_text", "مشاركة نص أو عنوان", "Share Text"),
    OPEN_URL("open_url", "فتح رابط ويب", "Open Website"),
    READ_SCREEN("read_screen", "قراءة وتحليل الشاشة", "Read & Analyze Screen"),
    CLICK_TEXT("click_text", "النقر على عنصر", "Click Element"),
    OPEN_FIRST_RESULT("open_first_result", "فتح أول نتيجة أو فيديو", "Open First Result"),
    SAVE_SCREEN_TITLE("save_screen_title", "حفظ اسم العنصر في الذاكرة", "Save Item Title to Memory"),
    RECALL_MEMORY("recall_memory", "استرجاع العناصر المحفوظة", "Recall Saved Memory"),
    VERIFY_SCREEN("verify_screen", "التحقق من حالة الشاشة", "Verify Screen State"),
    TYPE_TEXT("type_text", "كتابة نص في الحقل", "Type Text"),
    SCROLL("scroll", "تمرير الشاشة", "Scroll Screen"),
    GLOBAL_ACTION("global_action", "إجراء نظام عام", "System Global Action"),
    WAIT("wait", "انتظار قصير", "Wait")
}

enum class AgentPhase(val labelAr: String, val labelEn: String) {
    IDLE("جاهز", "Idle"),
    OBSERVE("ملاحظة", "Observe"),
    THINK("تحليل", "Think"),
    ACT("تنفيذ", "Act"),
    VERIFY("تحقق", "Verify"),
    RETRYING("إعادة محاولة", "Retrying"),
    AWAITING_CONFIRMATION("بانتظار التأكيد", "Confirming"),
    COMPLETED("مكتمل", "Completed"),
    FAILED("فشل", "Failed"),
    CANCELLED("متوقف", "Stopped")
}

enum class PermissionRequirement {
    NONE,
    ACCESSIBILITY,
    WRITE_SETTINGS,
    NOTIFICATION_POLICY,
    OVERLAY,
    MICROPHONE
}

enum class RiskLevel {
    SAFE,
    SENSITIVE,
    IRREVERSIBLE
}

enum class StepStatus {
    PENDING,
    AWAITING_CONFIRMATION,
    RUNNING,
    RETRYING,
    SUCCESS,
    FAILED,
    SKIPPED,
    CANCELLED
}

enum class SessionStatus {
    IDLE,
    PLANNING,
    RUNNING,
    AWAITING_CONFIRMATION,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class ToolCall(
    val id: String = UUID.randomUUID().toString(),
    val tool: NovaToolType,
    val titleAr: String,
    val titleEn: String,
    val params: Map<String, String> = emptyMap(),
    val requiredPermission: PermissionRequirement = PermissionRequirement.NONE,
    val riskLevel: RiskLevel = RiskLevel.SAFE,
    val confirmationPromptAr: String? = null,
    val confirmationPromptEn: String? = null,
    val maxRetries: Int = 0,
    val retryScrollIfMissing: Boolean = false,
    val verifyScreenChange: Boolean = false
)

data class ToolExecutionPlan(
    val originalCommand: String,
    val summaryAr: String,
    val summaryEn: String,
    val steps: List<ToolCall>,
    val providerName: String,
    val isPlaceholderAi: Boolean = false,
    val noticeAr: String? = null,
    val noticeEn: String? = null
)

data class ExecutionStepState(
    val toolCall: ToolCall,
    val status: StepStatus = StepStatus.PENDING,
    val phase: AgentPhase = AgentPhase.IDLE,
    val attempt: Int = 0,
    val outputMessage: String = "",
    val detail: String = "",
    val verificationNote: String = "",
    val observedNote: String = "",
    val missingPermission: PermissionRequirement? = null
)

data class AgentTaskContext(
    val lastCommand: String = "",
    val lastApp: String = "",
    val lastQuery: String = "",
    val lastOpenedTitle: String = "",
    val lastSavedItem: String = "",
    val lastForegroundPackage: String = "",
    val lastScreenSummary: String = "",
    val updatedAt: Long = 0L
) {
    val hasActiveContext: Boolean
        get() = lastApp.isNotBlank() || lastQuery.isNotBlank() ||
            lastOpenedTitle.isNotBlank() || lastSavedItem.isNotBlank()
}

data class ExecutionSessionState(
    val sessionId: String? = null,
    val command: String = "",
    val status: SessionStatus = SessionStatus.IDLE,
    val currentPhase: AgentPhase = AgentPhase.IDLE,
    val summary: String = "",
    val providerName: String = "",
    val isPlaceholderAi: Boolean = false,
    val notice: String? = null,
    val steps: List<ExecutionStepState> = emptyList(),
    val pendingConfirmationStep: ExecutionStepState? = null,
    val activeStepIndex: Int = -1
)

data class ToolResult(
    val success: Boolean,
    val messageAr: String,
    val messageEn: String,
    val detail: String = "",
    val missingPermission: PermissionRequirement? = null,
    val capturedTitle: String? = null,
    val capturedApp: String? = null,
    val capturedQuery: String? = null,
    val savedMemoryTitle: String? = null,
    val retryable: Boolean = false
)

data class ScreenObservation(
    val accessibilityAvailable: Boolean,
    val foregroundPackage: String,
    val nodeCount: Int,
    val signature: String,
    val summary: String
)

data class ScreenNodeInfo(
    val text: String,
    val contentDescription: String,
    val viewId: String,
    val className: String,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val isScrollable: Boolean,
    val centerX: Int,
    val centerY: Int
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val statusLabel: String? = null,
    val isPlaceholderNotice: Boolean = false,
    val planSteps: List<ExecutionStepState> = emptyList(),
    val isError: Boolean = false
)
