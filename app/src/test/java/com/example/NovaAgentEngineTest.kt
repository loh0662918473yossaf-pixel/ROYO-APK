package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.OfflineCommandPlannerRepository
import com.example.controller.AgentPhase
import com.example.controller.AgentTaskContext
import com.example.controller.NovaToolType
import com.example.controller.RiskLevel
import com.example.controller.ScreenObservation
import com.example.controller.SessionStatus
import com.example.controller.StepStatus
import com.example.controller.ToolCall
import com.example.controller.ToolEnvironment
import com.example.controller.ToolExecutor
import com.example.controller.ToolExecutionPlan
import com.example.controller.ToolResult
import com.example.data.CommandHistoryEntity
import com.example.data.NovaDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeToolEnvironment(
    private val onExecute: (ToolCall, AgentTaskContext, Int) -> ToolResult
) : ToolEnvironment {
    var observationCounter = 0
    var scrollRecoveryCalls = 0
    val persistedHistory = mutableListOf<CommandHistoryEntity>()
    val executedCalls = mutableListOf<ToolCall>()
    private val attemptMap = mutableMapOf<String, Int>()

    override fun observeScreen(): ScreenObservation {
        observationCounter++
        return ScreenObservation(
            accessibilityAvailable = true,
            foregroundPackage = "com.google.android.youtube",
            nodeCount = 18,
            signature = "sig_$observationCounter",
            summary = "YouTube results visible #$observationCounter"
        )
    }

    override suspend fun waitForScreenChange(
        previousSignature: String,
        timeoutMs: Long
    ): ScreenObservation {
        observationCounter++
        return ScreenObservation(
            accessibilityAvailable = true,
            foregroundPackage = "com.google.android.youtube",
            nodeCount = 24,
            signature = "changed_$observationCounter",
            summary = "Video player opened"
        )
    }

    override suspend fun execute(call: ToolCall, context: AgentTaskContext): ToolResult {
        executedCalls.add(call)
        val attempt = (attemptMap[call.id] ?: 0) + 1
        attemptMap[call.id] = attempt
        return onExecute(call, context, attempt)
    }

    override suspend fun scrollDownForRecovery(): Boolean {
        scrollRecoveryCalls++
        return true
    }

    override suspend fun persistHistory(entity: CommandHistoryEntity) {
        persistedHistory.add(entity)
    }

    override suspend fun pause(ms: Long) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaAgentEngineTest {

    @Test
    fun `planner decomposes complex YouTube search open first video and save title`() = runTest {
        val planner = OfflineCommandPlannerRepository()
        val plan = planner.planCommand(
            userCommand = "افتح يوتيوب وابحث عن أفضل ألعاب Android ثم افتح أول فيديو واحفظ اسمه",
            currentForegroundPackage = "",
            visibleScreenText = "",
            languageCode = "ar"
        )

        val tools = plan.steps.map { it.tool }
        assertTrue("Expected SEARCH_YOUTUBE in $tools", tools.contains(NovaToolType.SEARCH_YOUTUBE))
        assertTrue("Expected OPEN_FIRST_RESULT in $tools", tools.contains(NovaToolType.OPEN_FIRST_RESULT))
        assertTrue("Expected SAVE_SCREEN_TITLE in $tools", tools.contains(NovaToolType.SAVE_SCREEN_TITLE))

        val ytStep = plan.steps.first { it.tool == NovaToolType.SEARCH_YOUTUBE }
        assertEquals("أفضل ألعاب Android", ytStep.params["query"])
        assertTrue("Plan must remain honestly labeled as placeholder AI", plan.isPlaceholderAi)
    }

    @Test
    fun `planner decomposes chained settings display and brightness`() = runTest {
        val planner = OfflineCommandPlannerRepository()
        val plan = planner.planCommand(
            userCommand = "افتح الإعدادات ثم قسم الشاشة ثم ارفع السطوع إلى 70%",
            currentForegroundPackage = "",
            visibleScreenText = "",
            languageCode = "ar"
        )

        assertTrue(plan.steps.any { it.tool == NovaToolType.OPEN_SETTINGS })
        val brightness = plan.steps.firstOrNull { it.tool == NovaToolType.SET_BRIGHTNESS }
        assertEquals("70", brightness?.params?.get("level"))
    }

    @Test
    fun `executor runs Observe Think Act Verify retries once and keeps task context`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val executorScope = TestScope(dispatcher)

        val fakeEnv = FakeToolEnvironment { call, ctx, attempt ->
            when (call.tool) {
                NovaToolType.SEARCH_YOUTUBE -> ToolResult(
                    success = true,
                    messageAr = "بحث ناجح",
                    messageEn = "Searched",
                    capturedApp = "YouTube",
                    capturedQuery = call.params["query"]
                )
                NovaToolType.OPEN_FIRST_RESULT -> {
                    if (attempt == 1) {
                        ToolResult(
                            success = false,
                            messageAr = "قيد التحميل",
                            messageEn = "Loading",
                            retryable = true
                        )
                    } else {
                        ToolResult(
                            success = true,
                            messageAr = "تم فتح الفيديو",
                            messageEn = "Opened video",
                            capturedTitle = "أفضل 10 ألعاب أندرويد 2026"
                        )
                    }
                }
                NovaToolType.SAVE_SCREEN_TITLE -> {
                    assertEquals("أفضل 10 ألعاب أندرويد 2026", ctx.lastOpenedTitle)
                    ToolResult(
                        success = true,
                        messageAr = "تم الحفظ",
                        messageEn = "Saved",
                        savedMemoryTitle = ctx.lastOpenedTitle
                    )
                }
                else -> ToolResult(true, "تم", "ok")
            }
        }

        val executor = ToolExecutor(fakeEnv, executorScope)
        val plan = ToolExecutionPlan(
            originalCommand = "افتح يوتيوب وابحث عن أفضل ألعاب Android ثم افتح أول فيديو واحفظ اسمه",
            summaryAr = "اختبار الحلقة الكاملة",
            summaryEn = "Test loop",
            providerName = "Offline Test",
            steps = listOf(
                ToolCall(tool = NovaToolType.SEARCH_YOUTUBE, titleAr = "بحث", titleEn = "Search", params = mapOf("query" to "ألعاب Android"), verifyScreenChange = true),
                ToolCall(tool = NovaToolType.OPEN_FIRST_RESULT, titleAr = "أول فيديو", titleEn = "First", maxRetries = 2, retryScrollIfMissing = true, verifyScreenChange = true),
                ToolCall(tool = NovaToolType.SAVE_SCREEN_TITLE, titleAr = "حفظ", titleEn = "Save")
            )
        )

        executor.startPlan(plan, languageIsArabic = true, confirmSensitiveActions = true)
        executorScope.advanceUntilIdle()

        val finalState = executor.session.value
        assertEquals(SessionStatus.COMPLETED, finalState.status)
        assertEquals(AgentPhase.COMPLETED, finalState.currentPhase)
        assertEquals(1, fakeEnv.scrollRecoveryCalls)
        assertEquals(2, finalState.steps[1].attempt)
        assertTrue(finalState.steps[1].verificationNote.contains("تغيّرت الشاشة"))
        assertEquals("أفضل 10 ألعاب أندرويد 2026", executor.taskContext.value.lastSavedItem)
        assertEquals(1, fakeEnv.persistedHistory.size)
    }

    @Test
    fun `sensitive action confirmation declined stops execution safely`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val executorScope = TestScope(dispatcher)
        val fakeEnv = FakeToolEnvironment { _, _, _ -> ToolResult(true, "تم", "ok") }
        val executor = ToolExecutor(fakeEnv, executorScope)

        val plan = ToolExecutionPlan(
            originalCommand = "فعّل وضع عدم الإزعاج",
            summaryAr = "تفعيل",
            summaryEn = "Enable",
            providerName = "Test",
            steps = listOf(
                ToolCall(
                    tool = NovaToolType.SET_DND,
                    titleAr = "عدم الإزعاج",
                    titleEn = "DND",
                    riskLevel = RiskLevel.SENSITIVE,
                    confirmationPromptAr = "تأكيد؟"
                )
            )
        )

        executor.startPlan(plan, languageIsArabic = true, confirmSensitiveActions = true)
        executorScope.runCurrent()

        assertEquals(SessionStatus.AWAITING_CONFIRMATION, executor.session.value.status)
        executor.respondToConfirmation(approved = false)
        executorScope.advanceUntilIdle()

        assertEquals(SessionStatus.CANCELLED, executor.session.value.status)
        assertEquals(StepStatus.CANCELLED, executor.session.value.steps.first().status)
        assertTrue(fakeEnv.executedCalls.isEmpty())
    }

    @Test
    fun `room database v2 persists saved memory and history entries`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NovaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val memoryRepo = com.example.data.MemoryRepository(db.savedMemoryDao())
            val historyRepo = com.example.data.HistoryRepository(db.commandHistoryDao())

            memoryRepo.save(
                title = "أفضل ألعاب Android لعام 2026",
                sourceApp = "YouTube",
                queryContext = "أفضل ألعاب Android"
            )
            historyRepo.insert(
                CommandHistoryEntity(
                    command = "افتح يوتيوب",
                    summary = "نجح",
                    status = "COMPLETED",
                    providerName = "Offline",
                    isPlaceholderAi = true,
                    stepCount = 1,
                    stepsJson = "[]",
                    durationMs = 250L
                )
            )

            val savedList = memoryRepo.allMemories.first()
            val historyList = historyRepo.allHistory.first()

            assertEquals(1, savedList.size)
            assertEquals("أفضل ألعاب Android لعام 2026", savedList.first().title)
            assertEquals(1, historyList.size)
            assertFalse(historyList.first().command.isBlank())
        } finally {
            db.close()
        }
    }

    @Test
    fun `planner normalizes Arabic-Indic digits for brightness`() = runTest {
        val planner = OfflineCommandPlannerRepository()
        val plan = planner.planCommand(
            userCommand = "ارفع السطوع إلى ٧٠%",
            currentForegroundPackage = "",
            visibleScreenText = "",
            languageCode = "ar"
        )
        val brightness = plan.steps.firstOrNull { it.tool == NovaToolType.SET_BRIGHTNESS }
        assertEquals("70", brightness?.params?.get("level"))
    }

    @Test
    fun `planner handles copy share with confirmation and open url`() = runTest {
        val planner = OfflineCommandPlannerRepository()

        val sharePlan = planner.planCommand(
            userCommand = "افتح يوتيوب وابحث عن أخبار التقنية ثم افتح أول فيديو وانسخ اسمه وشارك اسمه",
            currentForegroundPackage = "",
            visibleScreenText = "",
            languageCode = "ar"
        )
        assertTrue(sharePlan.steps.any { it.tool == NovaToolType.COPY_TEXT })
        val shareStep = sharePlan.steps.firstOrNull { it.tool == NovaToolType.SHARE_TEXT }
        assertEquals(RiskLevel.SENSITIVE, shareStep?.riskLevel)

        val urlPlan = planner.planCommand(
            userCommand = "open https://developer.android.com",
            currentForegroundPackage = "",
            visibleScreenText = "",
            languageCode = "en"
        )
        assertTrue(urlPlan.steps.any { it.tool == NovaToolType.OPEN_URL })
    }

    @Test
    fun `planner supports global actions and computes history insights`() = runTest {
        val planner = OfflineCommandPlannerRepository()
        val notifPlan = planner.planCommand(
            userCommand = "افتح الإشعارات",
            currentForegroundPackage = "",
            visibleScreenText = "",
            languageCode = "ar"
        )
        val notifStep = notifPlan.steps.firstOrNull { it.tool == NovaToolType.GLOBAL_ACTION }
        assertEquals("notifications", notifStep?.params?.get("action"))

        val history = listOf(
            CommandHistoryEntity(command = "افتح يوتيوب", summary = "ok", status = "COMPLETED", providerName = "Offline", isPlaceholderAi = true, stepCount = 1, stepsJson = "[]", durationMs = 200L),
            CommandHistoryEntity(command = "افتح يوتيوب", summary = "ok", status = "COMPLETED", providerName = "Offline", isPlaceholderAi = true, stepCount = 1, stepsJson = "[]", durationMs = 400L),
            CommandHistoryEntity(command = "ارفع السطوع", summary = "err", status = "FAILED", providerName = "Offline", isPlaceholderAi = true, stepCount = 1, stepsJson = "[]", durationMs = 300L)
        )
        val insights = com.example.ui.viewmodel.computeHistoryInsights(history)
        assertEquals(3, insights.totalTasks)
        assertEquals(2, insights.completedTasks)
        assertEquals(1, insights.failedTasks)
        assertEquals(66, insights.successRatePercent)
        assertEquals(300L, insights.avgDurationMs)
        assertEquals("افتح يوتيوب", insights.frequentCommands.first())
    }
}
