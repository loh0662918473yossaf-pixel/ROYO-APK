package com.example.ai

import android.util.Log
import com.example.controller.ChatMessage
import com.example.controller.NovaToolType
import com.example.controller.PermissionRequirement
import com.example.controller.RiskLevel
import com.example.controller.ToolCall
import com.example.controller.ToolExecutionPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseGeminiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Production Gemini AI repository powered by Firebase AI Logic (no API key required).
 * Primary: gemini-4-hydrogen (ThinkingLevel.LOW) — best free-tier efficiency model.
 * Fallback: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient timeouts/429/503.
 */
class FirebaseGeminiRepository : AiRepository {

    override val activeProvider: AiProviderDescriptor = AiProviderDescriptor(
        id = PROVIDER_ID,
        nameAr = "Gemini Hydrogen (مجاني عبر Firebase)",
        nameEn = "Gemini Hydrogen (Free via Firebase)",
        isAvailable = true,
        requiresFirebase = true,
        statusNoteAr = "متصل فعلياً بـ $PRIMARY_MODEL مع تبديل تلقائي سريع إلى $FALLBACK_MODEL عند الضغط — بدون مفتاح API.",
        statusNoteEn = "Connected to $PRIMARY_MODEL with automatic failover to $FALLBACK_MODEL — no API key required."
    )

    override val availableProviders: List<AiProviderDescriptor> = listOf(
        activeProvider,
        AiProviderDescriptor(
            id = "offline_planner",
            nameAr = "وكيل الأوامر المحلي (بدون إنترنت)",
            nameEn = "Offline Agent Planner (Local)",
            isAvailable = true,
            requiresFirebase = false,
            statusNoteAr = "بديل محلي للتحكم السريع بالأوامر الشائعة عند انقطاع الإنترنت.",
            statusNoteEn = "Local fallback planner for common device commands when offline."
        )
    )

    private val allowedTools = NovaToolType.entries.map { it.id }

    private val stepSchema: Schema = Schema.obj(
        properties = mapOf(
            "tool" to Schema.enumeration(
                values = allowedTools,
                description = "Exact tool ID to execute on the Android device."
            ),
            "titleAr" to Schema.string(description = "Short Arabic action title"),
            "titleEn" to Schema.string(description = "Short English action title"),
            "paramKey1" to Schema.string(description = "Optional first parameter key", nullable = true),
            "paramValue1" to Schema.string(description = "Optional first parameter value", nullable = true),
            "paramKey2" to Schema.string(description = "Optional second parameter key", nullable = true),
            "paramValue2" to Schema.string(description = "Optional second parameter value", nullable = true),
            "verifyScreenChange" to Schema.boolean(description = "True if the screen should change after this step"),
            "retryScrollIfMissing" to Schema.boolean(description = "True if NOVA should scroll and retry if target is missing")
        ),
        optionalProperties = listOf("paramKey1", "paramValue1", "paramKey2", "paramValue2", "verifyScreenChange", "retryScrollIfMissing")
    )

    private val planSchema: Schema = Schema.obj(
        properties = mapOf(
            "summaryAr" to Schema.string(description = "Friendly concise Arabic explanation or direct answer to the user."),
            "summaryEn" to Schema.string(description = "Friendly concise English explanation or direct answer to the user."),
            "steps" to Schema.array(
                items = stepSchema,
                description = "Ordered list of Android tool calls. Leave empty ONLY for pure questions/conversations that need no phone action."
            )
        )
    )

    private val plannerSystemInstruction = content {
        text(
            """
            You are NOVA AI, an intelligent Android phone controller agent.
            Given a user's Arabic or English request, the current foreground app package, and visible screen elements:
            - If the user wants to control the phone, open apps, search YouTube/web/Play Store, adjust settings (brightness, volume, Do Not Disturb), read/analyze screen, tap UI elements, scroll, type, copy/share text, save screen titles, or navigate (back, home, screenshot, notifications, quick_settings, recents), decompose the task into accurate sequential tool calls.
            - If the user is only asking a general question or chatting (no phone control requested), return an empty `steps` array and put your helpful natural answer in `summaryAr` and `summaryEn`.
            - Parameter keys per tool:
              * open_app: app=<app name or package>
              * search_youtube: query=<query>
              * search_web: query=<query>
              * search_play_store: query=<query>
              * open_settings: section=<general|display|wifi|bluetooth|sound|battery|apps|accessibility|location>
              * set_brightness: level=<5..100>
              * set_dnd: enabled=<true|false>
              * set_volume: stream=<media|ring|alarm|notification>, level=<0..100>
              * compose_message: recipient=<optional>, message=<body text or {{last_opened_title}}>
              * copy_text: text=<text or {{last_opened_title}}>
              * share_text: text=<text or {{last_opened_title}}>
              * open_url: url=<https://...>
              * click_text: target=<visible text label to tap>
              * type_text: text=<text to type>
              * scroll: direction=<down|up>
              * global_action: action=<back|home|screenshot|notifications|quick_settings|recents>
              * wait: ms=<milliseconds like 1200>
              * verify_screen: expect=<optional text>
              * open_first_result, save_screen_title, recall_memory, read_screen: no params needed.
            - For compound tasks like "open YouTube, search X, open first video, save title", include search_youtube, wait(1500), open_first_result(retryScrollIfMissing=true), wait(1100), save_screen_title.
            - Keep summaries concise, friendly, and directly useful for voice readout.
            """.trimIndent()
        )
    }

    private val chatSystemInstruction = content {
        text(
            """
            You are NOVA AI, a warm, sharp, bilingual (Arabic & English) voice assistant inside an Android phone controller app.
            Reply naturally in the user's language (Arabic if they speak Arabic, English if they speak English).
            Keep spoken replies clear, concise (2-5 short sentences unless the user asks for details), and avoid raw markdown symbols so Text-to-Speech sounds natural.
            If the user asks to perform a device action while in chat mode, briefly explain they can switch to Control Mode or let you know clearly what step you recommend.
            """.trimIndent()
        )
    }

    private fun plannerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = planSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = plannerConfig(ThinkingLevel.LOW),
            systemInstruction = plannerSystemInstruction
        )
    }

    private val fallbackPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = plannerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = plannerSystemInstruction
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = chatSystemInstruction
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = chatSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun planCommand(
        userCommand: String,
        currentForegroundPackage: String,
        visibleScreenText: String,
        languageCode: String
    ): ToolExecutionPlan {
        val promptText = buildString {
            appendLine("Preferred language: ${if (languageCode == "en") "English" else "Arabic"}")
            if (currentForegroundPackage.isNotBlank()) {
                appendLine("Foreground app: $currentForegroundPackage")
            }
            if (visibleScreenText.isNotBlank()) {
                appendLine("Visible screen snippet:")
                appendLine(visibleScreenText.take(1500))
            }
            appendLine("User command: $userCommand")
        }

        val jsonText = runWithFallback(primaryPlannerModel, fallbackPlannerModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty plan response.")
        }

        return parsePlanJson(
            rawCommand = userCommand,
            jsonText = jsonText,
            providerLabel = activeProvider.nameAr
        )
    }

    override suspend fun chatStream(
        history: List<ChatMessage>,
        userMessage: String,
        currentForegroundPackage: String,
        visibleScreenText: String,
        languageCode: String,
        onDelta: (accumulatedText: String) -> Unit
    ): String {
        val chatHistory: List<Content> = history
            .filter { it.text.isNotBlank() && !it.isError }
            .takeLast(16)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val enrichedPrompt = buildString {
            if (currentForegroundPackage.isNotBlank()) {
                append("[Current app: $currentForegroundPackage] ")
            }
            append(userMessage)
            if (visibleScreenText.isNotBlank() &&
                (userMessage.contains("شاشة") || userMessage.contains("screen", ignoreCase = true))
            ) {
                append("\nVisible screen:\n${visibleScreenText.take(1200)}")
            }
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun parsePlanJson(
        rawCommand: String,
        jsonText: String,
        providerLabel: String
    ): ToolExecutionPlan {
        val obj = JSONObject(jsonText)
        val summaryAr = obj.optString("summaryAr", "").trim()
        val summaryEn = obj.optString("summaryEn", "").trim()
        val arr = obj.optJSONArray("steps")
        val calls = mutableListOf<ToolCall>()

        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val toolId = item.optString("tool", "").trim()
                val toolType = NovaToolType.entries.firstOrNull { it.id == toolId } ?: continue

                val params = mutableMapOf<String, String>()
                val k1 = item.optString("paramKey1", "").trim()
                val v1 = item.optString("paramValue1", "").trim()
                val k2 = item.optString("paramKey2", "").trim()
                val v2 = item.optString("paramValue2", "").trim()
                if (k1.isNotEmpty() && v1.isNotEmpty()) params[k1] = v1
                if (k2.isNotEmpty() && v2.isNotEmpty()) params[k2] = v2

                val titleAr = item.optString("titleAr", toolType.labelAr).ifBlank { toolType.labelAr }
                val titleEn = item.optString("titleEn", toolType.labelEn).ifBlank { toolType.labelEn }
                val verify = item.optBoolean("verifyScreenChange", false)
                val retryScroll = item.optBoolean("retryScrollIfMissing", false)

                calls.add(
                    enforceSafetyPolicy(
                        ToolCall(
                            tool = toolType,
                            titleAr = titleAr,
                            titleEn = titleEn,
                            params = params,
                            requiredPermission = inferPermission(toolType),
                            maxRetries = if (toolType == NovaToolType.OPEN_FIRST_RESULT || toolType == NovaToolType.CLICK_TEXT) 2 else 0,
                            retryScrollIfMissing = retryScroll || toolType == NovaToolType.OPEN_FIRST_RESULT,
                            verifyScreenChange = verify
                        )
                    )
                )
            }
        }

        return ToolExecutionPlan(
            originalCommand = rawCommand,
            summaryAr = summaryAr.ifBlank { if (calls.isEmpty()) "تمت معالجة الطلب." else "أعددت خطة من ${calls.size} خطوة باستخدام Gemini." },
            summaryEn = summaryEn.ifBlank { if (calls.isEmpty()) "Done." else "Planned ${calls.size} steps with Gemini." },
            steps = calls,
            providerName = providerLabel,
            isPlaceholderAi = false
        )
    }

    private fun inferPermission(tool: NovaToolType): PermissionRequirement = when (tool) {
        NovaToolType.SET_BRIGHTNESS -> PermissionRequirement.WRITE_SETTINGS
        NovaToolType.SET_DND -> PermissionRequirement.NOTIFICATION_POLICY
        NovaToolType.READ_SCREEN,
        NovaToolType.CLICK_TEXT,
        NovaToolType.OPEN_FIRST_RESULT,
        NovaToolType.VERIFY_SCREEN,
        NovaToolType.TYPE_TEXT,
        NovaToolType.SCROLL,
        NovaToolType.GLOBAL_ACTION -> PermissionRequirement.ACCESSIBILITY
        else -> PermissionRequirement.NONE
    }

    /**
     * Local non-bypassable safety gate: sensitive or irreversible actions ALWAYS
     * require user confirmation even when generated by Gemini.
     */
    private fun enforceSafetyPolicy(call: ToolCall): ToolCall {
        val sensitiveWords = listOf("حذف", "مسح", "إرسال", "ارسال", "شراء", "دفع", "إلغاء تثبيت", "delete", "send", "buy", "pay", "uninstall", "reset")
        return when (call.tool) {
            NovaToolType.SET_DND -> call.copy(
                riskLevel = RiskLevel.SENSITIVE,
                confirmationPromptAr = "هل توافق على تغيير وضع عدم الإزعاج؟",
                confirmationPromptEn = "Do you approve changing Do Not Disturb?"
            )
            NovaToolType.COMPOSE_MESSAGE -> call.copy(
                riskLevel = RiskLevel.SENSITIVE,
                confirmationPromptAr = "هل توافق على تجهيز هذه الرسالة للمراجعة؟\n\"${call.params["message"].orEmpty()}\"",
                confirmationPromptEn = "Approve drafting this message for review?\n\"${call.params["message"].orEmpty()}\""
            )
            NovaToolType.SHARE_TEXT -> call.copy(
                riskLevel = RiskLevel.SENSITIVE,
                confirmationPromptAr = "هل توافق على فتح قائمة المشاركة بهذا النص؟\n\"${call.params["text"].orEmpty()}\"",
                confirmationPromptEn = "Approve opening Share sheet with this text?\n\"${call.params["text"].orEmpty()}\""
            )
            NovaToolType.CLICK_TEXT -> {
                val target = call.params["target"].orEmpty().lowercase()
                if (sensitiveWords.any { it in target }) {
                    call.copy(
                        riskLevel = RiskLevel.IRREVERSIBLE,
                        confirmationPromptAr = "تحذير: النقر على \"${call.params["target"]}\" قد ينفذ عملية حساسة. متابعة؟",
                        confirmationPromptEn = "Warning: tapping \"${call.params["target"]}\" may trigger a sensitive action. Continue?"
                    )
                } else call
            }
            else -> call
        }
    }

    companion object {
        const val PROVIDER_ID = "firebase_gemini"
    }
}
