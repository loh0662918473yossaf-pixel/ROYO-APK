package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.controller.AgentTaskContext
import com.example.controller.ChatMessage
import com.example.controller.ExecutionSessionState
import com.example.controller.PermissionRequirement
import com.example.controller.SessionStatus
import com.example.permissions.NovaPermissionsSnapshot
import com.example.ui.components.ActiveTaskContextCard
import com.example.ui.components.AgentLoopIndicator
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.ExecutionStepRow
import com.example.ui.components.GlassCard
import com.example.ui.components.NovaVoiceOrb
import com.example.ui.components.StatusPill
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaDanger
import com.example.ui.theme.NovaElectricBlue
import com.example.ui.theme.NovaGlassBorder
import com.example.ui.theme.NovaGlassBorderSubtle
import com.example.ui.theme.NovaGlassFill
import com.example.ui.theme.NovaObsidian
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarning
import com.example.controller.StepStatus
import com.example.voice.VoiceUiState

private val QUICK_COMMANDS_AR = listOf(
    "افتح يوتيوب وابحث عن أفضل ألعاب Android ثم افتح أول فيديو واحفظ اسمه",
    "افتح الإعدادات ثم قسم الشاشة ثم ارفع السطوع إلى ٧٠%",
    "فعّل وضع عدم الإزعاج",
    "ماذا حفظت؟",
    "اقرأ الشاشة الحالية",
    "افتح Free Fire",
    "اكتب رسالة إلى صديقي"
)

private val QUICK_COMMANDS_EN = listOf(
    "Open YouTube and search for best Android games then open the first video and save its title",
    "Open Settings then Display then raise brightness to 70%",
    "Enable Do Not Disturb",
    "What did you save?",
    "Read the current screen",
    "Open notifications"
)

@Composable
fun HomeScreen(
    messages: List<ChatMessage>,
    session: ExecutionSessionState,
    taskContext: AgentTaskContext,
    savedMemoryCount: Int,
    learnedCommands: List<String> = emptyList(),
    isArabic: Boolean = true,
    voiceState: VoiceUiState,
    voiceRms: Float,
    permissions: NovaPermissionsSnapshot,
    bubbleRunning: Boolean,
    onSubmitCommand: (String) -> Unit,
    onVoiceOrbClick: () -> Unit,
    onStopClick: () -> Unit,
    onClearContext: () -> Unit,
    onToggleBubble: () -> Unit,
    onOpenPermission: (PermissionRequirement) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isListening = voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Partial
    val isExecuting = session.status == SessionStatus.RUNNING ||
        session.status == SessionStatus.AWAITING_CONFIRMATION ||
        session.status == SessionStatus.PLANNING

    LaunchedEffect(messages.size, session.status) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_glass_horizon_1798131730298)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Futuristic Glass Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, NovaGlassBorder, RoundedCornerShape(26.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_glass_horizon_1798131730298,
                        contentDescription = "خلفية NOVA",
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(146.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(146.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        NovaObsidian.copy(alpha = 0.22f),
                                        NovaObsidian.copy(alpha = 0.88f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "NOVA AI",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = NovaTextPrimary
                                    )
                                    Text(
                                        text = if (isArabic) "وكيل التحكم الذكي بالهاتف" else "Intelligent Phone Control Agent",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NovaCyan
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (bubbleRunning) NovaCyan.copy(alpha = 0.22f) else NovaGlassFill,
                                    border = BorderStroke(
                                        1.dp,
                                        if (bubbleRunning) NovaCyan else NovaGlassBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onToggleBubble)
                                        .testTag("toggle_bubble_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BubbleChart,
                                            contentDescription = if (isArabic) "الفقاعة العائمة" else "Floating Bubble",
                                            tint = if (bubbleRunning) NovaCyan else NovaTextPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (bubbleRunning) {
                                                if (isArabic) "الفقاعة نشطة" else "Bubble On"
                                            } else {
                                                if (isArabic) "تفعيل الفقاعة" else "Enable Bubble"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (bubbleRunning) NovaCyan else NovaTextPrimary
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = if (permissions.accessibilityEnabled) {
                                        if (isArabic) "Accessibility نشطة" else "Accessibility On"
                                    } else {
                                        if (isArabic) "تفعيل Accessibility" else "Enable Accessibility"
                                    },
                                    color = if (permissions.accessibilityEnabled) NovaSuccess else NovaWarning,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            onOpenPermission(PermissionRequirement.ACCESSIBILITY)
                                        }
                                )
                                StatusPill(
                                    text = if (isArabic) {
                                        "${permissions.readyCount}/${permissions.totalCount} صلاحيات"
                                    } else {
                                        "${permissions.readyCount}/${permissions.totalCount} Perms"
                                    },
                                    color = NovaCyan
                                )
                                if (savedMemoryCount > 0) {
                                    StatusPill(
                                        text = if (isArabic) "$savedMemoryCount بالذاكرة" else "$savedMemoryCount Saved",
                                        color = NovaSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Honest AI Provider Notice Banner
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NovaWarning.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, NovaWarning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = if (isArabic) "تنبيه الذكاء الاصطناعي" else "AI notice",
                            tint = NovaWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isArabic) {
                                "وكيل الأوامر المحلي (تجريبي): يتطلب ربط Gemini السحابي تفعيل Firebase AI Logic. محرك التنفيذ (Observe → Think → Act → Verify) والتحكم بالهاتف وقراءة الشاشة والذاكرة تعمل فعلياً."
                            } else {
                                "Local Command Agent (Experimental): Cloud Gemini requires Firebase AI Logic. The Observe → Think → Act → Verify loop, phone controls, screen reader, and memory work on-device."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = NovaTextPrimary
                        )
                    }
                }
            }

            // Big Circular Luminous Voice Orb
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NovaVoiceOrb(
                        isListening = isListening,
                        isExecuting = isExecuting,
                        phase = session.currentPhase,
                        rmsLevel = voiceRms,
                        onClick = if (isExecuting) onStopClick else onVoiceOrbClick
                    )

                    val orbCaption = when (voiceState) {
                        is VoiceUiState.Listening -> if (isArabic) "جارٍ الاستماع لأمرك الآن..." else "Listening for your command..."
                        is VoiceUiState.Partial -> voiceState.text
                        is VoiceUiState.Error -> voiceState.message
                        is VoiceUiState.Idle -> if (isExecuting) {
                            if (isArabic) "المرحلة الحالية: ${session.currentPhase.labelAr}" else "Phase: ${session.currentPhase.labelEn}"
                        } else {
                            if (isArabic) "اضغط للتحدث مع NOVA بالعربية أو الإنجليزية" else "Tap to speak with NOVA in English or Arabic"
                        }
                    }
                    Text(
                        text = orbCaption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (voiceState is VoiceUiState.Error) NovaDanger else NovaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    AnimatedVisibility(
                        visible = isExecuting,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AgentLoopIndicator(currentPhase = session.currentPhase)
                            EmergencyStopButton(onStop = onStopClick)
                        }
                    }
                }
            }

            // Active Task Context Memory Card
            if (taskContext.hasActiveContext) {
                item {
                    ActiveTaskContextCard(
                        context = taskContext,
                        onClear = onClearContext
                    )
                }
            }

            // Live Tool Execution Plan Card
            if (session.steps.isNotEmpty()) {
                item {
                    GlassCard(
                        strong = true,
                        accentBorder = when (session.status) {
                            SessionStatus.FAILED -> NovaDanger.copy(alpha = 0.55f)
                            SessionStatus.COMPLETED -> NovaSuccess.copy(alpha = 0.45f)
                            SessionStatus.AWAITING_CONFIRMATION -> NovaWarning.copy(alpha = 0.6f)
                            else -> NovaCyan.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NovaCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isArabic) {
                                        "خطة التنفيذ (${session.steps.size} خطوة)"
                                    } else {
                                        "Execution Plan (${session.steps.size} steps)"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NovaTextPrimary
                                )
                            }
                            if (isExecuting) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NovaDanger.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, NovaDanger),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onStopClick)
                                        .testTag("card_stop_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = if (isArabic) "إيقاف" else "Stop",
                                            tint = NovaDanger,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isArabic) "إيقاف" else "Stop",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NovaDanger
                                        )
                                    }
                                }
                            }
                        }

                        val completedCount = session.steps.count {
                            it.status == StepStatus.SUCCESS || it.status == StepStatus.FAILED || it.status == StepStatus.CANCELLED
                        }
                        val targetProgress = if (session.steps.isNotEmpty()) {
                            completedCount.toFloat() / session.steps.size.toFloat()
                        } else 0f
                        val animatedProgress by animateFloatAsState(
                            targetValue = targetProgress.coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 320),
                            label = "plan_progress"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = when (session.status) {
                                SessionStatus.FAILED -> NovaDanger
                                SessionStatus.COMPLETED -> NovaSuccess
                                SessionStatus.AWAITING_CONFIRMATION -> NovaWarning
                                else -> NovaCyan
                            },
                            trackColor = NovaObsidian.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        if (!isExecuting) {
                            Spacer(modifier = Modifier.height(8.dp))
                            AgentLoopIndicator(currentPhase = session.currentPhase)
                        }

                        if (session.summary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = session.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NovaTextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            session.steps.forEachIndexed { idx, step ->
                                ExecutionStepRow(step = step, index = idx)
                                if (step.missingPermission != null && step.missingPermission != PermissionRequirement.NONE) {
                                    AssistChip(
                                        onClick = { onOpenPermission(step.missingPermission) },
                                        label = { Text("منح الصلاحية الآن") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Security,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = NovaWarning.copy(alpha = 0.16f),
                                            labelColor = NovaWarning,
                                            leadingIconContentColor = NovaWarning
                                        ),
                                        border = BorderStroke(1.dp, NovaWarning.copy(alpha = 0.5f)),
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Learned frequent commands from real Room history
            if (learnedCommands.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "أوامرك الأكثر استخداماً" else "Your Frequent Commands",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaSuccess
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            learnedCommands.forEach { cmd ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NovaSuccess.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, NovaSuccess.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { onSubmitCommand(cmd) }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cmd,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NovaSuccess,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Compound Command Suggestions
            item {
                val quickCommands = if (isArabic) QUICK_COMMANDS_AR else QUICK_COMMANDS_EN
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isArabic) "أوامر ذكية متعددة الخطوات" else "Smart Multi-Step Commands",
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaTextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickCommands.forEach { cmd ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NovaGlassFill,
                                border = BorderStroke(1.dp, NovaGlassBorderSubtle),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onSubmitCommand(cmd) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cmd,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NovaCyan,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Conversation Feed
            items(messages.reversed(), key = { it.id }) { msg ->
                ChatBubble(message = msg)
            }
        }

        // Glass Input Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        text = if (isArabic) {
                            "مثال: افتح يوتيوب وابحث عن ألعاب Android ثم افتح أول فيديو"
                        } else {
                            "Ex: Open YouTube and search Android games then open first video"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = NovaTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NovaGlassFill,
                    unfocusedContainerColor = NovaGlassFill,
                    focusedBorderColor = NovaCyan,
                    unfocusedBorderColor = NovaGlassBorderSubtle,
                    focusedTextColor = NovaTextPrimary,
                    unfocusedTextColor = NovaTextPrimary,
                    cursorColor = NovaCyan
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSubmitCommand(inputText)
                            inputText = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_input_field")
            )

            IconButton(
                onClick = onVoiceOrbClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isListening) NovaCyan else NovaGlassFill)
                    .border(1.dp, NovaCyan.copy(alpha = 0.6f), CircleShape)
                    .testTag("composer_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = if (isArabic) "إدخال صوتي" else "Voice input",
                    tint = if (isListening) NovaObsidian else NovaCyan
                )
            }

            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onSubmitCommand(inputText)
                        inputText = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NovaCyan, NovaElectricBlue)))
                    .testTag("send_command_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = if (isArabic) "إرسال الأمر" else "Send command",
                    tint = NovaObsidian
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 315.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .background(
                    if (isUser) NovaElectricBlue.copy(alpha = 0.28f) else NovaGlassFill
                )
                .border(
                    width = 1.dp,
                    color = when {
                        message.isError -> NovaDanger.copy(alpha = 0.5f)
                        isUser -> NovaCyan.copy(alpha = 0.45f)
                        else -> NovaGlassBorderSubtle
                    },
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (!isUser && !message.statusLabel.isNullOrBlank()) {
                Text(
                    text = message.statusLabel + if (message.isPlaceholderNotice) " • يتطلب Firebase للذكاء السحابي" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.isPlaceholderNotice) NovaWarning else NovaCyan,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
            }
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (message.isError) NovaDanger else NovaTextPrimary
            )
        }
    }
}
