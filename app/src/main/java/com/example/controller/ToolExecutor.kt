package com.example.controller

import com.example.data.CommandHistoryEntity
import com.example.data.HistoryRepository
import com.example.data.MemoryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Abstraction over live Android system & Accessibility controls so the
 * Observe -> Think -> Act -> Verify loop can run identically on device and in JVM tests.
 */
interface ToolEnvironment {
    fun observeScreen(): ScreenObservation
    suspend fun waitForScreenChange(previousSignature: String, timeoutMs: Long = 1600L): ScreenObservation
    suspend fun execute(call: ToolCall, context: AgentTaskContext): ToolResult
    suspend fun scrollDownForRecovery(): Boolean
    suspend fun persistHistory(entity: CommandHistoryEntity)
    suspend fun pause(ms: Long)
}

class AndroidToolEnvironment(
    private val systemTools: SystemControlTools,
    private val historyRepository: HistoryRepository,
    private val memoryRepository: MemoryRepository
) : ToolEnvironment {

    override fun observeScreen(): ScreenObservation {
        val service = NovaAccessibilityService.instance.value
        return service?.observeScreen()
            ?: ScreenObservation(
                accessibilityAvailable = false,
                foregroundPackage = NovaAccessibilityService.currentPackage.value,
                nodeCount = 0,
                signature = "no_accessibility",
                summary = "خدمة إمكانية الوصول غير مفعّلة حالياً"
            )
    }

    override suspend fun waitForScreenChange(
        previousSignature: String,
        timeoutMs: Long
    ): ScreenObservation {
        val service = NovaAccessibilityService.instance.value ?: return observeScreen()
        return service.waitForScreenChange(previousSignature, timeoutMs)
    }

    override suspend fun scrollDownForRecovery(): Boolean {
        val service = NovaAccessibilityService.instance.value ?: return false
        return service.scrollScreen("down")
    }

    override suspend fun persistHistory(entity: CommandHistoryEntity) {
        runCatching { historyRepository.insert(entity) }
    }

    override suspend fun pause(ms: Long) {
        delay(ms)
    }

    override suspend fun execute(call: ToolCall, context: AgentTaskContext): ToolResult {
        val service = NovaAccessibilityService.instance.value
        return when (call.tool) {
            NovaToolType.OPEN_APP -> {
                val name = call.params["app"].orEmpty()
                val res = systemTools.openApp(name)
                res.copy(capturedApp = if (res.success) name else null)
            }
            NovaToolType.SEARCH_YOUTUBE -> {
                val query = call.params["query"].orEmpty()
                val res = systemTools.searchYouTube(query)
                res.copy(
                    capturedApp = if (res.success) "YouTube" else null,
                    capturedQuery = if (res.success) query else null
                )
            }
            NovaToolType.SEARCH_WEB -> {
                val query = call.params["query"].orEmpty()
                val res = systemTools.searchWeb(query)
                res.copy(
                    capturedApp = if (res.success) "Browser" else null,
                    capturedQuery = if (res.success) query else null
                )
            }
            NovaToolType.SEARCH_PLAY_STORE -> {
                val query = call.params["query"].orEmpty()
                val res = systemTools.searchPlayStore(query)
                res.copy(
                    capturedApp = if (res.success) "Play Store" else null,
                    capturedQuery = if (res.success) query else null
                )
            }
            NovaToolType.OPEN_SETTINGS -> {
                val section = call.params["section"].orEmpty()
                systemTools.openSettingsSection(section).copy(capturedApp = "Settings ($section)")
            }
            NovaToolType.SET_BRIGHTNESS -> {
                val level = call.params["level"]?.toIntOrNull() ?: 70
                systemTools.setBrightness(level)
            }
            NovaToolType.SET_DND -> {
                val enable = call.params["enabled"]?.toBooleanStrictOrNull() ?: true
                systemTools.setDoNotDisturb(enable)
            }
            NovaToolType.SET_VOLUME -> {
                val stream = call.params["stream"] ?: "media"
                val level = call.params["level"]?.toIntOrNull() ?: 60
                systemTools.setVolume(stream, level)
            }
            NovaToolType.COMPOSE_MESSAGE -> {
                val recipient = call.params["recipient"].orEmpty()
                val rawMessage = call.params["message"].orEmpty()
                val resolvedMessage = rawMessage
                    .replace("{{last_opened_title}}", context.lastOpenedTitle.ifBlank { context.lastSavedItem })
                systemTools.composeMessage(recipient, resolvedMessage)
            }
            NovaToolType.COPY_TEXT -> {
                val raw = call.params["text"].orEmpty()
                val resolved = raw
                    .replace("{{last_opened_title}}", context.lastOpenedTitle.ifBlank { context.lastSavedItem })
                    .trim()
                systemTools.copyToClipboard(resolved)
            }
            NovaToolType.SHARE_TEXT -> {
                val raw = call.params["text"].orEmpty()
                val resolved = raw
                    .replace("{{last_opened_title}}", context.lastOpenedTitle.ifBlank { context.lastSavedItem })
                    .trim()
                systemTools.shareText(resolved)
            }
            NovaToolType.OPEN_URL -> {
                val url = call.params["url"].orEmpty()
                systemTools.openWebsite(url).copy(capturedApp = "Browser")
            }
            NovaToolType.READ_SCREEN -> {
                if (service == null) {
                    ToolResult(
                        success = false,
                        messageAr = "خدمة إمكانية الوصول غير مفعلة حالياً لقراءة الشاشة.",
                        messageEn = "Accessibility Service is not enabled to read the screen.",
                        missingPermission = PermissionRequirement.ACCESSIBILITY
                    )
                } else {
                    val analysis = service.analyzeScreenStructure()
                    ToolResult(
                        success = true,
                        messageAr = "تم تحليل بنية الشاشة وعناصرها بنجاح.",
                        messageEn = "Screen structure analyzed successfully.",
                        detail = analysis
                    )
                }
            }
            NovaToolType.VERIFY_SCREEN -> {
                val expected = call.params["expect"].orEmpty().trim()
                if (service == null) {
                    ToolResult(
                        success = false,
                        messageAr = "يلزم تفعيل خدمة إمكانية الوصول للتحقق من الشاشة.",
                        messageEn = "Enable Accessibility Service to verify screen contents.",
                        missingPermission = PermissionRequirement.ACCESSIBILITY
                    )
                } else {
                    val obs = service.observeScreen()
                    val matched = expected.isBlank() ||
                        obs.foregroundPackage.contains(expected, ignoreCase = true) ||
                        obs.summary.contains(expected, ignoreCase = true)
                    if (matched) {
                        ToolResult(
                            success = true,
                            messageAr = "تم التحقق من الشاشة: الحالة متوافقة مع \"$expected\".",
                            messageEn = "Screen verified: matched \"$expected\".",
                            detail = obs.summary
                        )
                    } else {
                        ToolResult(
                            success = false,
                            messageAr = "لم يظهر \"$expected\" على الشاشة بعد.",
                            messageEn = "\"$expected\" not visible on screen yet.",
                            detail = obs.summary,
                            retryable = true
                        )
                    }
                }
            }
            NovaToolType.OPEN_FIRST_RESULT -> {
                if (service == null) {
                    ToolResult(
                        success = false,
                        messageAr = "خدمة إمكانية الوصول مطلوبة لقراءة النتائج وفتح أول فيديو.",
                        messageEn = "Accessibility Service required to open the first result.",
                        missingPermission = PermissionRequirement.ACCESSIBILITY
                    )
                } else {
                    val clickedLabel = service.clickFirstResult()
                    if (!clickedLabel.isNullOrBlank()) {
                        ToolResult(
                            success = true,
                            messageAr = "تم فتح أول نتيجة: \"$clickedLabel\".",
                            messageEn = "Opened first result: \"$clickedLabel\".",
                            detail = clickedLabel,
                            capturedTitle = clickedLabel
                        )
                    } else {
                        ToolResult(
                            success = false,
                            messageAr = "لم أجد نتيجة أو فيديو واضحاً للنقر عليه بعد — سأحاول مجدداً.",
                            messageEn = "Could not find a clear first result yet — will retry.",
                            retryable = true
                        )
                    }
                }
            }
            NovaToolType.SAVE_SCREEN_TITLE -> {
                val explicitTitle = call.params["title"]?.trim().orEmpty()
                val liveTitle = service?.extractPrimaryTitle()?.trim().orEmpty()
                val fallbackContextTitle = context.lastOpenedTitle.trim()
                val chosenTitle = explicitTitle
                    .ifBlank { fallbackContextTitle }
                    .ifBlank { liveTitle }

                if (chosenTitle.isBlank()) {
                    ToolResult(
                        success = false,
                        messageAr = if (service == null) {
                            "لا يوجد عنوان محفوظ في سياق المهمة، وخدمة إمكانية الوصول غير مفعّلة لقراءة الشاشة."
                        } else {
                            "لم أتمكن من قراءة عنوان واضح على الشاشة لحفظه."
                        },
                        messageEn = "No clear title found to save.",
                        missingPermission = if (service == null) PermissionRequirement.ACCESSIBILITY else null,
                        retryable = service != null
                    )
                } else {
                    val sourceApp = context.lastApp.ifBlank {
                        NovaAccessibilityService.currentPackage.value.ifBlank { "NOVA" }
                    }
                    memoryRepository.save(
                        title = chosenTitle,
                        sourceApp = sourceApp,
                        queryContext = context.lastQuery,
                        note = "حُفظ تلقائياً عبر مهمة NOVA"
                    )
                    ToolResult(
                        success = true,
                        messageAr = "تم حفظ الاسم في ذاكرة NOVA: \"$chosenTitle\".",
                        messageEn = "Saved to NOVA memory: \"$chosenTitle\".",
                        detail = "المصدر: $sourceApp",
                        capturedTitle = chosenTitle,
                        savedMemoryTitle = chosenTitle
                    )
                }
            }
            NovaToolType.RECALL_MEMORY -> {
                val recent = memoryRepository.getRecent(5)
                if (recent.isEmpty()) {
                    ToolResult(
                        success = true,
                        messageAr = "ذاكرة NOVA فارغة حالياً — لا توجد عناصر محفوظة بعد.",
                        messageEn = "NOVA memory is currently empty."
                    )
                } else {
                    val listing = recent.joinToString("\n• ") { "${it.title} (${it.sourceApp})" }
                    ToolResult(
                        success = true,
                        messageAr = "آخر العناصر المحفوظة في ذاكرة NOVA:\n• $listing",
                        messageEn = "Recent saved items:\n• $listing"
                    )
                }
            }
            NovaToolType.CLICK_TEXT -> {
                if (service == null) {
                    ToolResult(
                        success = false,
                        messageAr = "خدمة إمكانية الوصول مطلوبة للنقر على عناصر الشاشة.",
                        messageEn = "Accessibility Service required to click screen elements.",
                        missingPermission = PermissionRequirement.ACCESSIBILITY
                    )
                } else {
                    val target = call.params["target"].orEmpty()
                    val ok = service.clickByText(target)
                    if (ok) {
                        ToolResult(
                            success = true,
                            messageAr = "تم النقر على \"$target\".",
                            messageEn = "Clicked \"$target\".",
                            capturedTitle = target
                        )
                    } else {
                        ToolResult(
                            success = false,
                            messageAr = "لم يتم العثور على عنصر ظاهر باسم \"$target\" في الشاشة الحالية.",
                            messageEn = "Could not find visible element \"$target\".",
                            retryable = true
                        )
                    }
                }
            }
            NovaToolType.TYPE_TEXT -> {
                if (service == null) {
                    ToolResult(
                        success = false,
                        messageAr = "خدمة إمكانية الوصول مطلوبة للكتابة داخل الحقول.",
                        messageEn = "Accessibility Service required to type into fields.",
                        missingPermission = PermissionRequirement.ACCESSIBILITY
                    )
                } else {
                    val rawText = call.params["text"].orEmpty()
                    val resolved = rawText.replace("{{last_opened_title}}", context.lastOpenedTitle)
                    val hint = call.params["hint"]
                    val ok = service.typeText(resolved, hint)
                    if (ok) {
                        ToolResult(
                            success = true,
                            messageAr = "تمت كتابة النص في الحقل النشط.",
                            messageEn = "Typed text into active field.",
                            detail = resolved
                        )
                    } else {
                        ToolResult(
                            success = false,
                            messageAr = "لا يوجد حقل إدخال نص نشط أو قابل للتعديل على الشاشة.",
                            messageEn = "No editable text field found on screen.",
                            retryable = true
                        )
                    }
                }
            }
            NovaToolType.SCROLL -> {
                if (service == null) {
                    ToolResult(
                        success = false,
                        messageAr = "خدمة إمكانية الوصول مطلوبة لتمرير الشاشة.",
                        messageEn = "Accessibility Service required to scroll.",
                        missingPermission = PermissionRequirement.ACCESSIBILITY
                    )
                } else {
                    val dir = call.params["direction"] ?: "down"
                    val ok = service.scrollScreen(dir)
                    if (ok) {
                        ToolResult(
                            success = true,
                            messageAr = "تم تمرير الشاشة ($dir).",
                            messageEn = "Scrolled screen ($dir)."
                        )
                    } else {
                        ToolResult(
                            success = false,
                            messageAr = "تعذر تنفيذ التمرير على الشاشة الحالية.",
                            messageEn = "Unable to scroll current screen.",
                            retryable = true
                        )
                    }
                }
            }
            NovaToolType.GLOBAL_ACTION -> {
                if (service == null) {
                    ToolResult(
                        success = false,
                        messageAr = "خدمة إمكانية الوصول مطلوبة لتنفيذ أوامر التنقل العامة.",
                        messageEn = "Accessibility Service required for global navigation actions.",
                        missingPermission = PermissionRequirement.ACCESSIBILITY
                    )
                } else {
                    val action = call.params["action"].orEmpty()
                    val ok = service.executeGlobalActionByName(action)
                    if (ok) {
                        ToolResult(
                            success = true,
                            messageAr = "تم تنفيذ إجراء النظام ($action).",
                            messageEn = "Executed global action ($action)."
                        )
                    } else {
                        ToolResult(
                            success = false,
                            messageAr = "الإجراء \"$action\" غير مدعوم على هذا الإصدار أو فشل تنفيذه.",
                            messageEn = "Global action \"$action\" failed or is unsupported."
                        )
                    }
                }
            }
            NovaToolType.WAIT -> {
                val ms = call.params["ms"]?.toLongOrNull()?.coerceIn(200L, 5000L) ?: 800L
                delay(ms)
                ToolResult(
                    success = true,
                    messageAr = "انتظار قصير (${ms}ms) لاكتمال تحميل الشاشة.",
                    messageEn = "Waited ${ms}ms for screen to load."
                )
            }
        }
    }
}

/**
 * Agentic ToolExecutor implementing the full:
 *   Observe -> Think -> Act -> Verify (+ Retry & Recovery)
 * execution loop with live AgentTaskContext memory, confirmation gate,
 * and immediate Emergency Stop cancellation.
 */
class ToolExecutor(
    private val environment: ToolEnvironment,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    constructor(
        systemTools: SystemControlTools,
        historyRepository: HistoryRepository,
        memoryRepository: MemoryRepository
    ) : this(AndroidToolEnvironment(systemTools, historyRepository, memoryRepository))

    private var activeJob: Job? = null
    private var pendingConfirmation: CompletableDeferred<Boolean>? = null

    private val _session = MutableStateFlow(ExecutionSessionState())
    val session: StateFlow<ExecutionSessionState> = _session.asStateFlow()

    private val _taskContext = MutableStateFlow(AgentTaskContext())
    val taskContext: StateFlow<AgentTaskContext> = _taskContext.asStateFlow()

    val isExecuting: Boolean
        get() = _session.value.status == SessionStatus.RUNNING ||
            _session.value.status == SessionStatus.AWAITING_CONFIRMATION ||
            _session.value.status == SessionStatus.PLANNING

    fun startPlan(
        plan: ToolExecutionPlan,
        languageIsArabic: Boolean,
        confirmSensitiveActions: Boolean,
        onFinished: (ExecutionSessionState) -> Unit = {}
    ) {
        stopImmediately()

        val sessionId = UUID.randomUUID().toString()
        val initialSteps = plan.steps.map { ExecutionStepState(toolCall = it) }
        val startTime = System.currentTimeMillis()

        _taskContext.value = _taskContext.value.copy(
            lastCommand = plan.originalCommand,
            updatedAt = startTime
        )

        _session.value = ExecutionSessionState(
            sessionId = sessionId,
            command = plan.originalCommand,
            status = SessionStatus.RUNNING,
            currentPhase = AgentPhase.OBSERVE,
            summary = if (languageIsArabic) plan.summaryAr else plan.summaryEn,
            providerName = plan.providerName,
            isPlaceholderAi = plan.isPlaceholderAi,
            notice = if (languageIsArabic) plan.noticeAr else plan.noticeEn,
            steps = initialSteps,
            activeStepIndex = 0
        )

        activeJob = scope.launch {
            val mutableSteps = initialSteps.toMutableList()
            var finalStatus = SessionStatus.COMPLETED
            var finalPhase = AgentPhase.COMPLETED

            try {
                for (index in mutableSteps.indices) {
                    val call = mutableSteps[index].toolCall

                    // 1. OBSERVE
                    val beforeObs = environment.observeScreen()
                    mutableSteps[index] = mutableSteps[index].copy(
                        status = StepStatus.RUNNING,
                        phase = AgentPhase.OBSERVE,
                        observedNote = beforeObs.summary
                    )
                    _session.value = _session.value.copy(
                        status = SessionStatus.RUNNING,
                        currentPhase = AgentPhase.OBSERVE,
                        activeStepIndex = index,
                        steps = mutableSteps.toList(),
                        pendingConfirmationStep = null
                    )
                    if (beforeObs.accessibilityAvailable) {
                        _taskContext.value = _taskContext.value.copy(
                            lastForegroundPackage = beforeObs.foregroundPackage,
                            lastScreenSummary = beforeObs.summary,
                            updatedAt = System.currentTimeMillis()
                        )
                    }

                    // 2. THINK (risk check + user confirmation gate)
                    mutableSteps[index] = mutableSteps[index].copy(phase = AgentPhase.THINK)
                    _session.value = _session.value.copy(
                        currentPhase = AgentPhase.THINK,
                        steps = mutableSteps.toList()
                    )

                    val requiresConfirm = (call.riskLevel != RiskLevel.SAFE && confirmSensitiveActions) ||
                        call.riskLevel == RiskLevel.IRREVERSIBLE
                    if (requiresConfirm) {
                        val awaiting = mutableSteps[index].copy(
                            status = StepStatus.AWAITING_CONFIRMATION,
                            phase = AgentPhase.AWAITING_CONFIRMATION
                        )
                        mutableSteps[index] = awaiting
                        _session.value = _session.value.copy(
                            status = SessionStatus.AWAITING_CONFIRMATION,
                            currentPhase = AgentPhase.AWAITING_CONFIRMATION,
                            steps = mutableSteps.toList(),
                            pendingConfirmationStep = awaiting
                        )

                        val deferred = CompletableDeferred<Boolean>()
                        pendingConfirmation = deferred
                        val approved = deferred.await()
                        pendingConfirmation = null

                        if (!approved) {
                            mutableSteps[index] = awaiting.copy(
                                status = StepStatus.CANCELLED,
                                phase = AgentPhase.CANCELLED,
                                outputMessage = if (languageIsArabic) {
                                    "تم رفض العملية الحساسة من قبل المستخدم."
                                } else {
                                    "Sensitive action declined by user."
                                }
                            )
                            _session.value = _session.value.copy(
                                steps = mutableSteps.toList(),
                                pendingConfirmationStep = null
                            )
                            finalStatus = SessionStatus.CANCELLED
                            finalPhase = AgentPhase.CANCELLED
                            break
                        }
                    }

                    // 3. ACT + 4. VERIFY with Retry/Recovery loop
                    val maxAttempts = (call.maxRetries + 1).coerceIn(1, 3)
                    var finalResult: ToolResult? = null
                    var verificationNote = ""

                    for (attempt in 1..maxAttempts) {
                        val isRetry = attempt > 1
                        if (isRetry) {
                            mutableSteps[index] = mutableSteps[index].copy(
                                status = StepStatus.RETRYING,
                                phase = AgentPhase.RETRYING,
                                attempt = attempt
                            )
                            _session.value = _session.value.copy(
                                status = SessionStatus.RUNNING,
                                currentPhase = AgentPhase.RETRYING,
                                steps = mutableSteps.toList()
                            )
                            if (call.retryScrollIfMissing) {
                                environment.scrollDownForRecovery()
                            }
                            environment.pause(650L)
                        }

                        // ACT
                        mutableSteps[index] = mutableSteps[index].copy(
                            status = StepStatus.RUNNING,
                            phase = AgentPhase.ACT,
                            attempt = attempt
                        )
                        _session.value = _session.value.copy(
                            status = SessionStatus.RUNNING,
                            currentPhase = AgentPhase.ACT,
                            steps = mutableSteps.toList()
                        )

                        val result = environment.execute(call, _taskContext.value)
                        finalResult = result

                        if (result.success) {
                            // Update Agent Task Context memory immediately
                            _taskContext.value = _taskContext.value.copy(
                                lastApp = result.capturedApp ?: _taskContext.value.lastApp,
                                lastQuery = result.capturedQuery ?: _taskContext.value.lastQuery,
                                lastOpenedTitle = result.capturedTitle ?: _taskContext.value.lastOpenedTitle,
                                lastSavedItem = result.savedMemoryTitle ?: _taskContext.value.lastSavedItem,
                                updatedAt = System.currentTimeMillis()
                            )

                            // VERIFY
                            mutableSteps[index] = mutableSteps[index].copy(
                                phase = AgentPhase.VERIFY,
                                attempt = attempt
                            )
                            _session.value = _session.value.copy(
                                currentPhase = AgentPhase.VERIFY,
                                steps = mutableSteps.toList()
                            )

                            if (call.verifyScreenChange && beforeObs.accessibilityAvailable) {
                                val afterObs = environment.waitForScreenChange(beforeObs.signature, 1500L)
                                val changed = afterObs.signature != beforeObs.signature
                                verificationNote = if (changed) {
                                    if (languageIsArabic) {
                                        "تم التحقق: تغيّرت الشاشة بنجاح (${afterObs.foregroundPackage.ifBlank { "تم التحديث" }})"
                                    } else {
                                        "Verified: screen updated (${afterObs.foregroundPackage})"
                                    }
                                } else {
                                    if (languageIsArabic) {
                                        "تنبيه تحقق: أُرسل الأمر دون تغيّر فوري في الشاشة"
                                    } else {
                                        "Verify note: action dispatched; screen unchanged"
                                    }
                                }
                                _taskContext.value = _taskContext.value.copy(
                                    lastForegroundPackage = afterObs.foregroundPackage,
                                    lastScreenSummary = afterObs.summary,
                                    updatedAt = System.currentTimeMillis()
                                )
                            } else {
                                verificationNote = if (languageIsArabic) {
                                    "تم التحقق من نجاح الخطوة"
                                } else {
                                    "Step verified successfully"
                                }
                            }
                            break
                        }

                        // Stop retrying if permission is missing or failure is non-retryable
                        if (!result.retryable || result.missingPermission != null || attempt == maxAttempts) {
                            break
                        }
                    }

                    val stepResult = finalResult ?: ToolResult(
                        success = false,
                        messageAr = "لم يتم إرجاع نتيجة من الأداة.",
                        messageEn = "No result returned."
                    )

                    mutableSteps[index] = mutableSteps[index].copy(
                        status = if (stepResult.success) StepStatus.SUCCESS else StepStatus.FAILED,
                        phase = if (stepResult.success) AgentPhase.COMPLETED else AgentPhase.FAILED,
                        outputMessage = if (languageIsArabic) stepResult.messageAr else stepResult.messageEn,
                        detail = stepResult.detail,
                        verificationNote = if (stepResult.success) verificationNote else "",
                        missingPermission = stepResult.missingPermission
                    )
                    _session.value = _session.value.copy(steps = mutableSteps.toList())

                    if (!stepResult.success) {
                        finalStatus = SessionStatus.FAILED
                        finalPhase = AgentPhase.FAILED
                        for (rem in (index + 1) until mutableSteps.size) {
                            mutableSteps[rem] = mutableSteps[rem].copy(status = StepStatus.SKIPPED)
                        }
                        _session.value = _session.value.copy(steps = mutableSteps.toList())
                        break
                    }

                    if (index < mutableSteps.lastIndex && call.tool != NovaToolType.WAIT) {
                        environment.pause(380L)
                    }
                }
            } catch (e: CancellationException) {
                finalStatus = SessionStatus.CANCELLED
                finalPhase = AgentPhase.CANCELLED
                for (i in mutableSteps.indices) {
                    if (mutableSteps[i].status == StepStatus.RUNNING ||
                        mutableSteps[i].status == StepStatus.RETRYING ||
                        mutableSteps[i].status == StepStatus.AWAITING_CONFIRMATION
                    ) {
                        mutableSteps[i] = mutableSteps[i].copy(
                            status = StepStatus.CANCELLED,
                            phase = AgentPhase.CANCELLED,
                            outputMessage = if (languageIsArabic) "تم الإيقاف الفوري." else "Stopped immediately."
                        )
                    } else if (mutableSteps[i].status == StepStatus.PENDING) {
                        mutableSteps[i] = mutableSteps[i].copy(status = StepStatus.SKIPPED)
                    }
                }
            } finally {
                val endState = _session.value.copy(
                    status = finalStatus,
                    currentPhase = finalPhase,
                    steps = mutableSteps.toList(),
                    pendingConfirmationStep = null,
                    activeStepIndex = -1
                )
                _session.value = endState
                persistSession(plan, endState, startTime)
                onFinished(endState)
            }
        }
    }

    fun respondToConfirmation(approved: Boolean) {
        pendingConfirmation?.complete(approved)
    }

    fun stopImmediately() {
        pendingConfirmation?.complete(false)
        pendingConfirmation = null
        activeJob?.cancel()
        activeJob = null
        val cur = _session.value
        if (cur.status == SessionStatus.RUNNING || cur.status == SessionStatus.AWAITING_CONFIRMATION) {
            val updatedSteps = cur.steps.map {
                when (it.status) {
                    StepStatus.RUNNING, StepStatus.RETRYING, StepStatus.AWAITING_CONFIRMATION ->
                        it.copy(
                            status = StepStatus.CANCELLED,
                            phase = AgentPhase.CANCELLED,
                            outputMessage = "تم الإيقاف الفوري."
                        )
                    StepStatus.PENDING -> it.copy(status = StepStatus.SKIPPED)
                    else -> it
                }
            }
            _session.value = cur.copy(
                status = SessionStatus.CANCELLED,
                currentPhase = AgentPhase.CANCELLED,
                steps = updatedSteps,
                pendingConfirmationStep = null,
                activeStepIndex = -1
            )
        }
    }

    fun clearContext() {
        _taskContext.value = AgentTaskContext()
    }

    private suspend fun persistSession(
        plan: ToolExecutionPlan,
        state: ExecutionSessionState,
        startedAt: Long
    ) {
        val stepsJson = JSONArray()
        state.steps.forEach { step ->
            stepsJson.put(
                JSONObject().apply {
                    put("tool", step.toolCall.tool.id)
                    put("title", step.toolCall.titleAr)
                    put("status", step.status.name)
                    put("attempt", step.attempt)
                    put("output", step.outputMessage)
                    put("verify", step.verificationNote)
                    put("detail", step.detail)
                }
            )
        }
        val entity = CommandHistoryEntity(
            command = plan.originalCommand,
            summary = state.summary,
            status = state.status.name,
            providerName = plan.providerName,
            isPlaceholderAi = plan.isPlaceholderAi,
            stepCount = state.steps.size,
            stepsJson = stepsJson.toString(),
            durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
            timestamp = System.currentTimeMillis()
        )
        environment.persistHistory(entity)
    }
}
