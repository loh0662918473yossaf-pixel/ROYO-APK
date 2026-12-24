package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenSearchDesktop
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.controller.InstalledAppInfo
import com.example.controller.PermissionRequirement
import com.example.controller.ScreenNodeInfo
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaElectricBlue
import com.example.ui.theme.NovaGlassBorderSubtle
import com.example.ui.theme.NovaGlassFill
import com.example.ui.theme.NovaObsidian
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarning
import com.example.ui.viewmodel.QuickDeviceTelemetry
import kotlin.math.roundToInt

@Composable
fun ToolsScreen(
    telemetry: QuickDeviceTelemetry,
    accessibilityConnected: Boolean,
    screenNodes: List<ScreenNodeInfo>,
    installedApps: List<InstalledAppInfo>,
    onBrightnessApply: (Int) -> Unit,
    onVolumeApply: (String, Int) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onOpenSettingsSection: (String, String) -> Unit,
    onInspectScreen: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var brightnessSlider by remember(telemetry.brightnessPercent) {
        mutableFloatStateOf(telemetry.brightnessPercent.toFloat())
    }
    var mediaSlider by remember(telemetry.mediaVolumePercent) {
        mutableFloatStateOf(telemetry.mediaVolumePercent.toFloat())
    }
    var showScreenDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "أدوات التحكم المباشر",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NovaTextPrimary
                )
                Text(
                    text = "أدوات Android الرسمية الفعلية للسطوع والصوت والإعدادات وقراءة الشاشة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
            }
        }

        // Do Not Disturb Toggle Card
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
                                .background(NovaElectricBlue.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoNotDisturbOn,
                                contentDescription = "عدم الإزعاج",
                                tint = NovaCyan
                            )
                        }
                        Column {
                            Text(
                                text = "وضع عدم الإزعاج",
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTextPrimary
                            )
                            Text(
                                text = if (telemetry.dndEnabled) "مفعّل حالياً" else "متوقف حالياً",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (telemetry.dndEnabled) NovaCyan else NovaTextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = telemetry.dndEnabled,
                        onCheckedChange = { onToggleDnd(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NovaObsidian,
                            checkedTrackColor = NovaCyan
                        ),
                        modifier = Modifier.testTag("dnd_toggle_switch")
                    )
                }
            }
        }

        // Brightness & Volume Sliders
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = NovaCyan)
                        Text(
                            text = "سطوع الشاشة: ${brightnessSlider.roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaTextPrimary
                        )
                    }
                    Button(
                        onClick = { onBrightnessApply(brightnessSlider.roundToInt()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaCyan,
                            contentColor = NovaObsidian
                        ),
                        modifier = Modifier.height(48.dp).testTag("apply_brightness_button")
                    ) {
                        Text("تطبيق")
                    }
                }
                Slider(
                    value = brightnessSlider,
                    onValueChange = { brightnessSlider = it },
                    valueRange = 5f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = NovaCyan,
                        activeTrackColor = NovaCyan,
                        inactiveTrackColor = NovaElectricBlue.copy(alpha = 0.25f)
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = NovaCyan)
                        Text(
                            text = "صوت الوسائط: ${mediaSlider.roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaTextPrimary
                        )
                    }
                    Button(
                        onClick = { onVolumeApply("media", mediaSlider.roundToInt()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElectricBlue,
                            contentColor = NovaTextPrimary
                        ),
                        modifier = Modifier.height(48.dp).testTag("apply_volume_button")
                    ) {
                        Text("تطبيق")
                    }
                }
                Slider(
                    value = mediaSlider,
                    onValueChange = { mediaSlider = it },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = NovaElectricBlue,
                        activeTrackColor = NovaElectricBlue,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    )
                )
            }
        }

        // Accessibility Screen Reader Inspector
        item {
            GlassCard(
                accentBorder = if (accessibilityConnected) NovaSuccess.copy(alpha = 0.45f) else NovaWarning.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenSearchDesktop,
                            contentDescription = "فاحص الشاشة",
                            tint = if (accessibilityConnected) NovaSuccess else NovaWarning
                        )
                        Column {
                            Text(
                                text = "قارئ عناصر الشاشة",
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTextPrimary
                            )
                            Text(
                                text = if (accessibilityConnected) {
                                    "متصل وجاهز لقراءة الشاشة والنقر والتمرير."
                                } else {
                                    "فعّل خدمة إمكانية الوصول لتشغيل الفاحص."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = NovaTextSecondary
                            )
                        }
                    }
                    StatusPill(
                        text = if (accessibilityConnected) "متصل" else "غير متصل",
                        color = if (accessibilityConnected) NovaSuccess else NovaWarning
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (accessibilityConnected) {
                                onInspectScreen()
                                showScreenDialog = true
                            } else {
                                onOpenAccessibilitySettings()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (accessibilityConnected) NovaCyan else NovaWarning,
                            contentColor = NovaObsidian
                        ),
                        modifier = Modifier.height(48.dp).testTag("inspect_screen_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (accessibilityConnected) "فحص الشاشة الآن" else "تفعيل الخدمة")
                    }
                }
            }
        }

        // Settings Deep Links Grid
        item {
            Text(
                text = "اختصارات الإعدادات الرسمية",
                style = MaterialTheme.typography.titleMedium,
                color = NovaTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShortcutTile("الشاشة", Icons.Rounded.DisplaySettings, Modifier.weight(1f)) {
                        onOpenSettingsSection("display", "إعدادات الشاشة")
                    }
                    ShortcutTile("الواي فاي", Icons.Rounded.Wifi, Modifier.weight(1f)) {
                        onOpenSettingsSection("wifi", "إعدادات الواي فاي")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShortcutTile("البلوتوث", Icons.Rounded.Bluetooth, Modifier.weight(1f)) {
                        onOpenSettingsSection("bluetooth", "إعدادات البلوتوث")
                    }
                    ShortcutTile("البطارية", Icons.Rounded.BatterySaver, Modifier.weight(1f)) {
                        onOpenSettingsSection("battery", "إعدادات البطارية")
                    }
                }
            }
        }

        // Installed Launchable Apps
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = NovaCyan)
                Text(
                    text = "التطبيقات المثبتة (${installedApps.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = NovaTextPrimary
                )
            }
        }

        items(installedApps.take(24), key = { it.packageName }) { app ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NovaGlassFill,
                border = BorderStroke(1.dp, NovaGlassBorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLaunchApp(app) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelMedium,
                            color = NovaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "فتح ${app.label}",
                        tint = NovaCyan
                    )
                }
            }
        }
    }

    if (showScreenDialog) {
        AlertDialog(
            onDismissRequest = { showScreenDialog = false },
            containerColor = NovaObsidian,
            title = {
                Text(
                    text = "عناصر الشاشة المقروءة (${screenNodes.size})",
                    color = NovaTextPrimary
                )
            },
            text = {
                if (screenNodes.isEmpty()) {
                    Text(
                        text = "لا توجد عناصر نصية قابلة للقراءة حالياً.",
                        color = NovaTextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(screenNodes) { node ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NovaGlassFill)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = node.text.ifBlank { node.contentDescription.ifBlank { "(${node.className})" } },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NovaTextPrimary
                                )
                                Text(
                                    text = "${node.className} • (${node.centerX},${node.centerY})" +
                                        (if (node.isClickable) " • clickable" else "") +
                                        (if (node.isEditable) " • editable" else ""),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NovaCyan
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScreenDialog = false }) {
                    Text("إغلاق", color = NovaCyan)
                }
            }
        )
    }
}

@Composable
private fun ShortcutTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NovaGlassFill,
        border = BorderStroke(1.dp, NovaGlassBorderSubtle),
        modifier = modifier
            .height(68.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = title, tint = NovaCyan, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = NovaTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
