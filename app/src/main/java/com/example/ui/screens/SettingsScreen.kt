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
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.AiProviderDescriptor
import com.example.controller.PermissionRequirement
import com.example.data.NovaSettings
import com.example.permissions.NovaPermissionsSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaGlassBorderSubtle
import com.example.ui.theme.NovaObsidian
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarning

@Composable
fun SettingsScreen(
    permissions: NovaPermissionsSnapshot,
    settings: NovaSettings,
    providers: List<AiProviderDescriptor>,
    bubbleRunning: Boolean,
    onOpenPermission: (PermissionRequirement) -> Unit,
    onRequestMicPermission: () -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onToggleConfirmSensitive: (Boolean) -> Unit,
    onToggleVoiceAutoExecute: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "الإعدادات والصلاحيات",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NovaTextPrimary
                )
                Text(
                    text = "إدارة صلاحيات Android الرسمية، الفقاعة العائمة، ومزود الذكاء الاصطناعي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
            }
        }

        // Floating Bubble Toggle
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
                                text = "الفقاعة العائمة فوق التطبيقات",
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTextPrimary
                            )
                            Text(
                                text = if (permissions.overlayGranted) {
                                    "تسمح باستدعاء NOVA وإيقاف التنفيذ الفوري من أي تطبيق."
                                } else {
                                    "تتطلب منح صلاحية الظهور فوق التطبيقات أولاً."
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
                        text = "مركز الصلاحيات الرسمية",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaTextPrimary
                    )
                    StatusPill(
                        text = "${permissions.readyCount}/${permissions.totalCount} جاهزة",
                        color = if (permissions.readyCount == permissions.totalCount) NovaSuccess else NovaWarning
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionRow(
                        title = "خدمة إمكانية الوصول (Accessibility)",
                        subtitle = "قراءة الشاشة، النقر، التمرير، والكتابة بعد موافقتك.",
                        granted = permissions.accessibilityEnabled,
                        icon = Icons.Rounded.AccessibilityNew,
                        onClick = { onOpenPermission(PermissionRequirement.ACCESSIBILITY) }
                    )
                    PermissionRow(
                        title = "الظهور فوق التطبيقات (Overlay)",
                        subtitle = "لعرض فقاعة NOVA العائمة للتحكم السريع.",
                        granted = permissions.overlayGranted,
                        icon = Icons.Rounded.Layers,
                        onClick = { onOpenPermission(PermissionRequirement.OVERLAY) }
                    )
                    PermissionRow(
                        title = "تعديل إعدادات النظام (Write Settings)",
                        subtitle = "لضبط سطوع الشاشة إلى النسبة المطلوبة.",
                        granted = permissions.writeSettingsGranted,
                        icon = Icons.Rounded.SettingsBrightness,
                        onClick = { onOpenPermission(PermissionRequirement.WRITE_SETTINGS) }
                    )
                    PermissionRow(
                        title = "سياسة عدم الإزعاج (DND Policy)",
                        subtitle = "لتفعيل وإيقاف وضع عدم الإزعاج رسمياً.",
                        granted = permissions.dndPolicyGranted,
                        icon = Icons.Rounded.DoNotDisturbOn,
                        onClick = { onOpenPermission(PermissionRequirement.NOTIFICATION_POLICY) }
                    )
                    PermissionRow(
                        title = "الميكروفون (Record Audio)",
                        subtitle = "لاستقبال الأوامر الصوتية بالعربية والإنجليزية.",
                        granted = permissions.microphoneGranted,
                        icon = Icons.Rounded.Mic,
                        onClick = onRequestMicPermission
                    )
                    PermissionRow(
                        title = "الإشعارات (Notifications)",
                        subtitle = "لإظهار زر إيقاف الفقاعة العائمة في شريط الإشعارات.",
                        granted = permissions.notificationsGranted,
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
                        text = "مزود الذكاء الاصطناعي (قابل للتبديل)",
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
                                        text = provider.nameAr,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NovaTextPrimary
                                    )
                                    StatusPill(
                                        text = if (provider.isAvailable) "نشط حالياً" else "يتطلب Firebase",
                                        color = if (provider.isAvailable) NovaSuccess else NovaWarning
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = provider.statusNoteAr,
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
                        text = "الأمان وسلوك التنفيذ",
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
                            text = "طلب موافقة قبل العمليات الحساسة",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = "مثل المراسلة أو وضع عدم الإزعاج أو النقر على أزرار الحذف/الإرسال.",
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
                            text = "تنفيذ الأمر الصوتي تلقائياً",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = "يبدأ التخطيط والتنفيذ مباشرة بعد التقاط الصوت.",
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
                    text = "لغة الصوت والردود",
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
                    text = "حدود النظام والشفافية (Android 16)",
                    style = MaterialTheme.typography.titleMedium,
                    color = NovaTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• لا يتجاوز NOVA حماية التطبيقات أو شاشات النظام المحمية (FLAG_SECURE).\n" +
                        "• يتم منح الصلاحيات الحساسة يدوياً من إعدادات النظام الرسمية.\n" +
                        "• يتم إيقاف جميع الخطوات فوراً عند الضغط على زر \"إيقاف فوري\" من داخل التطبيق أو الفقاعة العائمة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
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
                text = if (granted) "مفعّلة" else "منح",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) NovaSuccess else NovaWarning
            )
        }
    }
}
