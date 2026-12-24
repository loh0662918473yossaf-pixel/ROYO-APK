package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onToggleConfirmSensitive: (Boolean) -> Unit,
    onToggleVoiceAutoExecute: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = settings.languageCode != "en"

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
                    text = if (isArabic) "الحالة والإعدادات والصلاحيات" else "Status, Settings & Permissions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NovaTextPrimary
                )
                Text(
                    text = if (isArabic) {
                        "إدارة صلاحيات Android الرسمية، قدرات NOVA، الفقاعة العائمة، ومزود الذكاء الاصطناعي."
                    } else {
                        "Manage official Android permissions, NOVA capabilities, floating bubble, and AI provider."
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

        // Floating Bubble Toggle + Customization Sliders
        item {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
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
                                .background(NovaCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.BubbleChart, contentDescription = null, tint = NovaCyan)
                        }
                        Column {
                            Text(
                                text = if (isArabic) "الفقاعة العائمة فوق التطبيقات" else "Floating Control Bubble",
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTextPrimary
                            )
                            Text(
                                text = if (permissions.overlayGranted) {
                                    if (isArabic) {
                                        "فتح، صوت، قراءة الشاشة، رجوع، وإيقاف فوري فوق أي تطبيق."
                                    } else {
                                        "Open, Voice, Read Screen, Back, and Emergency Stop over any app."
                                    }
                                } else {
                                    if (isArabic) {
                                        "تتطلب منح صلاحية الظهور فوق التطبيقات أولاً."
                                    } else {
                                        "Requires Display Over Other Apps permission first."
                                    }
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
                            checkedTrackColor = NovaCyan
                        ),
                        modifier = Modifier.testTag("settings_bubble_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "حجم الفقاعة" else "Bubble Size",
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaTextPrimary
                    )
                    Text(
                        text = "${settings.bubbleSizeDp} dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaCyan
                    )
                }
                Slider(
                    value = settings.bubbleSizeDp.toFloat(),
                    onValueChange = { onBubbleSizeChange(it.roundToInt()) },
                    valueRange = 48f..74f,
                    colors = SliderDefaults.colors(
                        thumbColor = NovaCyan,
                        activeTrackColor = NovaCyan,
                        inactiveTrackColor = NovaGlassBorderSubtle
                    ),
                    modifier = Modifier.testTag("bubble_size_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "شفافية الفقاعة" else "Bubble Opacity",
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaTextPrimary
                    )
                    Text(
                        text = "${(settings.bubbleOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaCyan
                    )
                }
                Slider(
                    value = settings.bubbleOpacity,
                    onValueChange = onBubbleOpacityChange,
                    valueRange = 0.45f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = NovaCyan,
                        activeTrackColor = NovaCyan,
                        inactiveTrackColor = NovaGlassBorderSubtle
                    ),
                    modifier = Modifier.testTag("bubble_opacity_slider")
                )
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
                        subtitle = if (isArabic) "لعرض فقاعة NOVA العائمة للتحكم السريع."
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
                        subtitle = if (isArabic) "لاستقبال الأوامر الصوتية بالعربية والإنجليزية."
                        else "Listens for voice commands in Arabic & English.",
                        granted = permissions.microphoneGranted,
                        isArabic = isArabic,
                        icon = Icons.Rounded.Mic,
                        onClick = onRequestMicPermission
                    )
                    PermissionRow(
                        title = if (isArabic) "الإشعارات (Notifications)" else "Notifications",
                        subtitle = if (isArabic) "لإظهار زر إيقاف الفقاعة العائمة في شريط الإشعارات."
                        else "Shows floating bubble controls & emergency stop.",
                        granted = permissions.notificationsGranted,
                        isArabic = isArabic,
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = { onOpenPermission(PermissionRequirement.MICROPHONE) }
                    )
                }
            }
        }

        // Switchable AI Provider Architecture
        item {
            GlassCard(accentBorder = NovaWarning.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NovaCyan)
                    Text(
                        text = if (isArabic) "مزود الذكاء الاصطناعي (قابل للتبديل)" else "AI Provider (Switchable)",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaTextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    providers.forEach { provider ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (provider.isAvailable) NovaCyan.copy(alpha = 0.1f) else NovaObsidian.copy(alpha = 0.5f),
                            border = BorderStroke(
                                1.dp,
                                if (provider.isAvailable) NovaCyan.copy(alpha = 0.5f) else NovaGlassBorderSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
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
                                        text = if (provider.isAvailable) {
                                            if (isArabic) "نشط حالياً" else "Active"
                                        } else {
                                            if (isArabic) "يتطلب Firebase" else "Needs Firebase"
                                        },
                                        color = if (provider.isAvailable) NovaSuccess else NovaWarning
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

        // Safety & Behavior
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = NovaCyan)
                    Text(
                        text = if (isArabic) "الأمان وسلوك التنفيذ" else "Safety & Execution",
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
                            text = if (isArabic) {
                                "مثل المراسلة أو المشاركة أو وضع عدم الإزعاج."
                            } else {
                                "Such as messaging, sharing, or Do Not Disturb."
                            },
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
                            text = if (isArabic) {
                                "يبدأ التخطيط والتنفيذ مباشرة بعد التقاط الصوت."
                            } else {
                                "Starts planning and executing immediately after speech."
                            },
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

        // Transparency & OS Limits (Android 16)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isArabic) "حدود النظام والشفافية (Android 16)" else "OS Limits & Transparency (Android 16)",
                    style = MaterialTheme.typography.titleMedium,
                    color = NovaTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isArabic) {
                        "• لا يتجاوز NOVA حماية التطبيقات أو شاشات النظام المحمية (FLAG_SECURE).\n" +
                            "• يتم منح الصلاحيات الحساسة يدوياً من إعدادات النظام الرسمية.\n" +
                            "• يتم إيقاف جميع الخطوات فوراً عند الضغط على زر \"إيقاف فوري\" من داخل التطبيق أو الفقاعة العائمة."
                    } else {
                        "• NOVA never bypasses protected app screens (FLAG_SECURE).\n" +
                            "• Sensitive permissions are granted manually in official Android settings.\n" +
                            "• All running steps halt immediately on Emergency Stop in the app or floating bubble."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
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
