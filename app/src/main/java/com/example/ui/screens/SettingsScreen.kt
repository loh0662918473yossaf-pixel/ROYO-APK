package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiProviderDescriptor
import com.example.controller.PermissionRequirement
import com.example.data.NovaSettings
import com.example.permissions.NovaPermissionsSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaElectricBlue
import com.example.ui.theme.NovaGlassBorderSubtle
import com.example.ui.theme.NovaObsidian
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarning
import com.example.ui.viewmodel.HistoryInsights
import kotlin.math.roundToInt

private val BUBBLE_THEMES = listOf(
    "CYAN" to Color(0xFF00E5FF),
    "BLUE" to Color(0xFF2979FF),
    "EMERALD" to Color(0xFF00E6A8),
    "VIOLET" to Color(0xFF9D6BFF),
    "AMBER" to Color(0xFFFFB74D)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    permissions: NovaPermissionsSnapshot,
    settings: NovaSettings,
    providers: List<AiProviderDescriptor>,
    bubbleRunning: Boolean,
    insights: HistoryInsights = HistoryInsights(),
    savedMemoryCount: Int = 0,
    totalToolsCount: Int = 0,
    onOpenPermission: (PermissionRequirement) -> Unit,
    onRequestMicPermission: () -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onBubbleSizeChange: (Int) -> Unit = {},
    onBubbleOpacityChange: (Float) -> Unit = {},
    onBubbleThemeChange: (String) -> Unit = {},
    onBubbleShapeChange: (String) -> Unit = {},
    onBubbleEdgeSnapChange: (Boolean) -> Unit = {},
    onBubbleIdleDimChange: (Boolean) -> Unit = {},
    onBubbleActionToggle: (String, Boolean) -> Unit = { _, _ -> },
    onSelectAiProvider: (String) -> Unit = {},
    onToggleTts: (Boolean) -> Unit = {},
    onTtsRateChange: (Float) -> Unit = {},
    onToggleContinuousVoiceChat: (Boolean) -> Unit = {},
    onToggleConfirmSensitive: (Boolean) -> Unit,
    onToggleVoiceAutoExecute: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = settings.languageCode != "en"
    val previewAccent = BUBBLE_THEMES.firstOrNull { it.first == settings.bubbleThemeColor }?.second ?: NovaCyan

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isArabic) "الحالة والتخصيص والصلاحيات" else "Status, Customization & Permissions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NovaTextPrimary
                )
                Text(
                    text = if (isArabic) {
                        "تخصيص كرة المساعدة، الصوت، Gemini AI، وصلاحيات Android الرسمية."
                    } else {
                        "Customize the floating bubble, AI voice speech, Gemini provider, and Android permissions."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
            }
        }

        // NOVA Status, Metrics & Capabilities Hub
        item {
            GlassCard(
                strong = true,
                accentBorder = NovaCyan.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Insights, contentDescription = null, tint = NovaCyan)
                        Text(
                            text = if (isArabic) "حالة NOVA وقدراته" else "NOVA Status & Capabilities",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaTextPrimary
                        )
                    }
                    StatusPill(
                        text = if (permissions.accessibilityEnabled) {
                            if (isArabic) "جاهز للتحكم" else "Ready"
                        } else {
                            if (isArabic) "صلاحيات مطلوبة" else "Setup Needed"
                        },
                        color = if (permissions.accessibilityEnabled) NovaSuccess else NovaWarning
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = if (isArabic) "نسبة النجاح" else "Success Rate",
                        value = if (insights.totalTasks == 0) "—" else "${insights.successRatePercent}%",
                        accent = NovaSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = if (isArabic) "مهام مكتملة" else "Completed",
                        value = insights.completedTasks.toString(),
                        accent = NovaCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = if (isArabic) "بالذاكرة" else "Memories",
                        value = savedMemoryCount.toString(),
                        accent = NovaElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = if (isArabic) "أدوات متاحة" else "System Tools",
                        value = totalToolsCount.toString(),
                        accent = NovaCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = if (isArabic) "الصلاحيات" else "Permissions",
                        value = "${permissions.readyCount}/${permissions.totalCount}",
                        accent = if (permissions.readyCount == permissions.totalCount) NovaSuccess else NovaWarning,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = if (isArabic) "متوسط الزمن" else "Avg Time",
                        value = if (insights.totalTasks == 0) "—" else "${insights.avgDurationMs}ms",
                        accent = NovaElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Deep Floating Bubble Customization Studio
        item {
            GlassCard(
                strong = true,
                accentBorder = previewAccent.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(previewAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.BubbleChart, contentDescription = null, tint = previewAccent)
                        }
                        Column {
                            Text(
                                text = if (isArabic) "استوديو الكرة العائمة" else "Floating Bubble Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTextPrimary
                            )
                            Text(
                                text = if (permissions.overlayGranted) {
                                    if (isArabic) "تخصيص الشكل واللون والأزرار والسلوك فوق التطبيقات."
                                    else "Customize shape, color, quick buttons & edge snapping."
                                } else {
                                    if (isArabic) "تتطلب منح صلاحية الظهور فوق التطبيقات أولاً."
                                    else "Requires Display Over Other Apps permission first."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = NovaTextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = bubbleRunning,
                        onCheckedChange = onToggleBubble,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NovaObsidian,
                            checkedTrackColor = previewAccent
                        ),
                        modifier = Modifier.testTag("settings_bubble_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Bubble Preview
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NovaObsidian.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, NovaGlassBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewShape = when (settings.bubbleShape) {
                            "SQUIRCLE" -> RoundedCornerShape((settings.bubbleSizeDp * 0.30f).dp)
                            "PILL" -> RoundedCornerShape(50)
                            else -> CircleShape
                        }
                        val previewW = if (settings.bubbleShape == "PILL") (settings.bubbleSizeDp + 18).dp else settings.bubbleSizeDp.dp
                        Box(
                            modifier = Modifier
                                .width(previewW)
                                .height(settings.bubbleSizeDp.dp)
                                .alpha(settings.bubbleOpacity)
                                .clip(previewShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF0C1D3A), Color(0xFF050D1A))
                                    )
                                )
                                .border(2.dp, previewAccent, previewShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = if (isArabic) "معاينة الكرة العائمة" else "Bubble preview",
                                tint = previewAccent,
                                modifier = Modifier.size((settings.bubbleSizeDp * 0.46f).dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isArabic) "لون الإضاءة" else "Glow Theme",
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BUBBLE_THEMES.forEach { (key, color) ->
                        val selected = settings.bubbleThemeColor == key
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = if (selected) 0.95f else 0.45f))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else NovaGlassBorderSubtle,
                                    shape = CircleShape
                                )
                                .clickable { onBubbleThemeChange(key) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isArabic) "شكل الكرة" else "Bubble Shape",
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "CIRCLE" to if (isArabic) "دائري" else "Circle",
                        "SQUIRCLE" to if (isArabic) "مربع ناعم" else "Squircle",
                        "PILL" to if (isArabic) "كبسولة" else "Pill"
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = settings.bubbleShape == code,
                            onClick = { onBubbleShapeChange(code) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = previewAccent.copy(alpha = 0.22f),
                                selectedLabelColor = previewAccent
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (settings.bubbleShape == code) previewAccent else NovaGlassBorderSubtle
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "حجم الكرة" else "Bubble Size",
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaTextPrimary
                    )
                    Text(
                        text = "${settings.bubbleSizeDp} dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = previewAccent
                    )
                }
                Slider(
                    value = settings.bubbleSizeDp.toFloat(),
                    onValueChange = { onBubbleSizeChange(it.roundToInt()) },
                    valueRange = 48f..76f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewAccent,
                        activeTrackColor = previewAccent,
                        inactiveTrackColor = NovaGlassBorderSubtle
                    ),
                    modifier = Modifier.testTag("bubble_size_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "الشفافية" else "Opacity",
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaTextPrimary
                    )
                    Text(
                        text = "${(settings.bubbleOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = previewAccent
                    )
                }
                Slider(
                    value = settings.bubbleOpacity,
                    onValueChange = onBubbleOpacityChange,
                    valueRange = 0.40f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewAccent,
                        activeTrackColor = previewAccent,
                        inactiveTrackColor = NovaGlassBorderSubtle
                    ),
                    modifier = Modifier.testTag("bubble_opacity_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "الالتصاق التلقائي بحافة الشاشة" else "Auto snap to screen edge",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NovaTextPrimary
                    )
                    Switch(
                        checked = settings.bubbleEdgeSnap,
                        onCheckedChange = onBubbleEdgeSnapChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = NovaObsidian, checkedTrackColor = previewAccent)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "خفت تلقائي عند الخمول" else "Auto dim when idle",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NovaTextPrimary
                    )
                    Switch(
                        checked = settings.bubbleIdleDim,
                        onCheckedChange = onBubbleIdleDimChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = NovaObsidian, checkedTrackColor = previewAccent)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isArabic) "الأزرار الظاهرة داخل القائمة العائمة" else "Quick Actions Inside Menu",
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("voice", if (isArabic) "أمر صوتي" else "Voice Cmd", settings.bubbleActionVoice),
                        Triple("chat", if (isArabic) "دردشة AI" else "AI Chat", settings.bubbleActionChat),
                        Triple("read", if (isArabic) "قراءة شاشة" else "Read Screen", settings.bubbleActionRead),
                        Triple("back", if (isArabic) "رجوع" else "Back", settings.bubbleActionBack),
                        Triple("home", if (isArabic) "رئيسية" else "Home", settings.bubbleActionHome)
                    ).forEach { (key, label, active) ->
                        FilterChip(
                            selected = active,
                            onClick = { onBubbleActionToggle(key, !active) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = previewAccent.copy(alpha = 0.22f),
                                selectedLabelColor = previewAccent
                            ),
                            border = BorderStroke(1.dp, if (active) previewAccent else NovaGlassBorderSubtle),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }

        // Voice Conversation & TTS Card
        item {
            GlassCard(accentBorder = Color(0xFF9D6BFF).copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = Color(0xFF9D6BFF))
                    Text(
                        text = if (isArabic) "المحادثة الصوتية ونطق الردود" else "AI Voice Chat & Speech",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaTextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "قراءة ردود AI بصوت مسموع" else "Speak AI replies aloud",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = if (isArabic) "يستخدم محرك النطق الرسمي في Android." else "Uses official Android Text-to-Speech.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.ttsEnabled,
                        onCheckedChange = onToggleTts,
                        colors = SwitchDefaults.colors(checkedThumbColor = NovaObsidian, checkedTrackColor = Color(0xFF9D6BFF))
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "سرعة النطق" else "Speech Rate",
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaTextPrimary
                    )
                    Text(
                        text = "${String.format("%.2f", settings.ttsSpeechRate)}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9D6BFF)
                    )
                }
                Slider(
                    value = settings.ttsSpeechRate,
                    onValueChange = onTtsRateChange,
                    valueRange = 0.75f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF9D6BFF),
                        activeTrackColor = Color(0xFF9D6BFF),
                        inactiveTrackColor = NovaGlassBorderSubtle
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "محادثة صوتية مستمرة" else "Continuous voice chat",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = if (isArabic) "يعيد تشغيل المايك تلقائياً بعد انتهاء AI من الرد."
                            else "Auto-opens the mic after AI finishes speaking.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.continuousVoiceChat,
                        onCheckedChange = onToggleContinuousVoiceChat,
                        colors = SwitchDefaults.colors(checkedThumbColor = NovaObsidian, checkedTrackColor = Color(0xFF9D6BFF))
                    )
                }
            }
        }

        // Switchable AI Provider Architecture (Interactive!)
        item {
            GlassCard(accentBorder = NovaSuccess.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NovaCyan)
                    Text(
                        text = if (isArabic) "محرك الذكاء الاصطناعي" else "AI Engine",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaTextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    providers.forEach { provider ->
                        val isSelected = settings.aiProviderId == provider.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) NovaSuccess.copy(alpha = 0.12f) else NovaObsidian.copy(alpha = 0.48f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NovaSuccess.copy(alpha = 0.6f) else NovaGlassBorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectAiProvider(provider.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) provider.nameAr else provider.nameEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NovaTextPrimary
                                    )
                                    StatusPill(
                                        text = if (isSelected) {
                                            if (isArabic) "مفعّل الآن" else "Active"
                                        } else {
                                            if (isArabic) "اختيار" else "Use"
                                        },
                                        color = if (isSelected) NovaSuccess else NovaCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isArabic) provider.statusNoteAr else provider.statusNoteEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NovaTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Official Android Permissions Center
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "مركز الصلاحيات الرسمية" else "Official Permissions Center",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaTextPrimary
                    )
                    StatusPill(
                        text = if (isArabic) "${permissions.readyCount}/${permissions.totalCount} جاهزة"
                        else "${permissions.readyCount}/${permissions.totalCount} Ready",
                        color = if (permissions.readyCount == permissions.totalCount) NovaSuccess else NovaWarning
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionRow(
                        title = if (isArabic) "خدمة إمكانية الوصول (Accessibility)" else "Accessibility Service",
                        subtitle = if (isArabic) "قراءة الشاشة، النقر، التمرير، والكتابة بعد موافقتك."
                        else "Read screen, tap, scroll, and type after your consent.",
                        granted = permissions.accessibilityEnabled,
                        isArabic = isArabic,
                        icon = Icons.Rounded.AccessibilityNew,
                        onClick = { onOpenPermission(PermissionRequirement.ACCESSIBILITY) }
                    )
                    PermissionRow(
                        title = if (isArabic) "الظهور فوق التطبيقات (Overlay)" else "Display Over Other Apps",
                        subtitle = if (isArabic) "لعرض كرة NOVA العائمة للتحكم السريع."
                        else "Shows the floating NOVA quick-control bubble.",
                        granted = permissions.overlayGranted,
                        isArabic = isArabic,
                        icon = Icons.Rounded.Layers,
                        onClick = { onOpenPermission(PermissionRequirement.OVERLAY) }
                    )
                    PermissionRow(
                        title = if (isArabic) "تعديل إعدادات النظام (Write Settings)" else "Modify System Settings",
                        subtitle = if (isArabic) "لضبط سطوع الشاشة إلى النسبة المطلوبة."
                        else "Adjusts screen brightness to the requested level.",
                        granted = permissions.writeSettingsGranted,
                        isArabic = isArabic,
                        icon = Icons.Rounded.SettingsBrightness,
                        onClick = { onOpenPermission(PermissionRequirement.WRITE_SETTINGS) }
                    )
                    PermissionRow(
                        title = if (isArabic) "سياسة عدم الإزعاج (DND Policy)" else "Do Not Disturb Policy",
                        subtitle = if (isArabic) "لتفعيل وإيقاف وضع عدم الإزعاج رسمياً."
                        else "Officially enables or disables Do Not Disturb.",
                        granted = permissions.dndPolicyGranted,
                        isArabic = isArabic,
                        icon = Icons.Rounded.DoNotDisturbOn,
                        onClick = { onOpenPermission(PermissionRequirement.NOTIFICATION_POLICY) }
                    )
                    PermissionRow(
                        title = if (isArabic) "الميكروفون (Record Audio)" else "Microphone (Record Audio)",
                        subtitle = if (isArabic) "لاستقبال الأوامر الصوتية والمحادثة مع Gemini."
                        else "Listens for voice commands and live Gemini chat.",
                        granted = permissions.microphoneGranted,
                        isArabic = isArabic,
                        icon = Icons.Rounded.Mic,
                        onClick = onRequestMicPermission
                    )
                    PermissionRow(
                        title = if (isArabic) "الإشعارات (Notifications)" else "Notifications",
                        subtitle = if (isArabic) "لإظهار زر إيقاف الكرة العائمة في شريط الإشعارات."
                        else "Shows floating bubble controls & emergency stop.",
                        granted = permissions.notificationsGranted,
                        isArabic = isArabic,
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = { onOpenPermission(PermissionRequirement.MICROPHONE) }
                    )
                }
            }
        }

        // Safety & Language
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = NovaCyan)
                    Text(
                        text = if (isArabic) "الأمان واللغة" else "Safety & Language",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaTextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "طلب موافقة قبل العمليات الحساسة" else "Confirm sensitive actions",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = if (isArabic) "مثل المراسلة أو المشاركة أو وضع عدم الإزعاج."
                            else "Such as messaging, sharing, or Do Not Disturb.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.confirmSensitiveActions,
                        onCheckedChange = onToggleConfirmSensitive,
                        colors = SwitchDefaults.colors(checkedThumbColor = NovaObsidian, checkedTrackColor = NovaCyan)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "تنفيذ الأمر الصوتي تلقائياً" else "Auto-execute voice commands",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = if (isArabic) "يبدأ التخطيط والتنفيذ مباشرة بعد التقاط الصوت."
                            else "Starts planning and executing immediately after speech.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.voiceAutoExecute,
                        onCheckedChange = onToggleVoiceAutoExecute,
                        colors = SwitchDefaults.colors(checkedThumbColor = NovaObsidian, checkedTrackColor = NovaCyan)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isArabic) "لغة الواجهة والصوت" else "UI & Voice Language",
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ar" to "العربية", "en" to "English").forEach { (code, label) ->
                        FilterChip(
                            selected = settings.languageCode == code,
                            onClick = { onSelectLanguage(code) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NovaCyan.copy(alpha = 0.22f),
                                selectedLabelColor = NovaCyan
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (settings.languageCode == code) NovaCyan else NovaGlassBorderSubtle
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NovaObsidian.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NovaTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    isArabic: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (granted) NovaSuccess.copy(alpha = 0.08f) else NovaObsidian.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (granted) NovaSuccess.copy(alpha = 0.35f) else NovaWarning.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = title,
                tint = if (granted) NovaSuccess else NovaWarning,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
            }
            Text(
                text = if (granted) {
                    if (isArabic) "مفعّلة" else "On"
                } else {
                    if (isArabic) "منح" else "Grant"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) NovaSuccess else NovaWarning
            )
        }
    }
}
