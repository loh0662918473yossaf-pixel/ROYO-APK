package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CommandHistoryEntity
import com.example.data.SavedMemoryEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaDanger
import com.example.ui.theme.NovaGlassBorderSubtle
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarning
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    items: List<CommandHistoryEntity>,
    memories: List<SavedMemoryEntity>,
    isArabic: Boolean = true,
    onRerunCommand: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearAllMemories: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf("HISTORY") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    val filtered = remember(items, selectedFilter) {
        if (selectedFilter == "ALL") items else items.filter { it.status == selectedFilter }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeTab == "HISTORY") {
                        if (isArabic) "سجل الأوامر والعمليات" else "Command & Task History"
                    } else {
                        if (isArabic) "ذاكرة NOVA المحفوظة" else "NOVA Saved Memory"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = NovaTextPrimary
                )
                Text(
                    text = if (activeTab == "HISTORY") {
                        if (isArabic) "محفوظ محلياً على جهازك (${items.size} عملية)."
                        else "Stored locally on device (${items.size} tasks)."
                    } else {
                        if (isArabic) "العناوين والنتائج التي حفظها NOVA (${memories.size} عنصر)."
                        else "Titles and results saved by NOVA (${memories.size} items)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
            }
            if (activeTab == "HISTORY" && items.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.height(48.dp).testTag("clear_history_button")
                ) {
                    Text(if (isArabic) "مسح الكل" else "Clear All", color = NovaDanger)
                }
            } else if (activeTab == "MEMORY" && memories.isNotEmpty()) {
                TextButton(
                    onClick = onClearAllMemories,
                    modifier = Modifier.height(48.dp).testTag("clear_memory_button")
                ) {
                    Text(if (isArabic) "مسح الذاكرة" else "Clear Memory", color = NovaDanger)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Switcher: Logs vs Saved Memory
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeTab == "HISTORY",
                onClick = { activeTab = "HISTORY" },
                label = { Text(if (isArabic) "العمليات (${items.size})" else "Tasks (${items.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NovaCyan.copy(alpha = 0.22f),
                    selectedLabelColor = NovaCyan,
                    labelColor = NovaTextSecondary
                ),
                border = BorderStroke(1.dp, if (activeTab == "HISTORY") NovaCyan else NovaGlassBorderSubtle),
                modifier = Modifier.height(48.dp).testTag("tab_history")
            )
            FilterChip(
                selected = activeTab == "MEMORY",
                onClick = { activeTab = "MEMORY" },
                label = { Text(if (isArabic) "الذاكرة (${memories.size})" else "Memory (${memories.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NovaSuccess.copy(alpha = 0.22f),
                    selectedLabelColor = NovaSuccess,
                    labelColor = NovaTextSecondary
                ),
                border = BorderStroke(1.dp, if (activeTab == "MEMORY") NovaSuccess else NovaGlassBorderSubtle),
                modifier = Modifier.height(48.dp).testTag("tab_memory")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (activeTab == "HISTORY") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "ALL" to if (isArabic) "الكل" else "All",
                    "COMPLETED" to if (isArabic) "ناجح" else "Done",
                    "FAILED" to if (isArabic) "فاشل" else "Failed",
                    "CANCELLED" to if (isArabic) "ملغي" else "Stopped"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NovaCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NovaCyan,
                            labelColor = NovaTextSecondary
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selectedFilter == key) NovaCyan else NovaGlassBorderSubtle
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = NovaCyan.copy(alpha = 0.65f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (isArabic) "لا توجد عمليات مسجلة بعد" else "No tasks recorded yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = if (isArabic) {
                                "كل أمر تنفذه عبر NOVA سيُحفظ هنا مع تفاصيل خطوات التحقق والنتائج."
                            } else {
                                "Every command executed by NOVA is saved here with verification steps and results."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaTextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        val statusColor = when (entry.status) {
                            "COMPLETED" -> NovaSuccess
                            "FAILED" -> NovaDanger
                            "CANCELLED" -> NovaWarning
                            else -> NovaTextSecondary
                        }
                        val statusLabel = when (entry.status) {
                            "COMPLETED" -> if (isArabic) "نجح" else "Completed"
                            "FAILED" -> if (isArabic) "فشل" else "Failed"
                            "CANCELLED" -> if (isArabic) "تم الإيقاف" else "Stopped"
                            else -> entry.status
                        }
                        val isExpanded = expandedId == entry.id

                        GlassCard(
                            accentBorder = statusColor.copy(alpha = 0.3f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedId = if (isExpanded) null else entry.id }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = statusLabel, color = statusColor)
                                Text(
                                    text = dateFormatter.format(Date(entry.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaTextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.command,
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTextPrimary
                            )
                            Text(
                                text = if (isArabic) {
                                    "${entry.stepCount} خطوة • ${entry.durationMs}ms • ${entry.providerName}"
                                } else {
                                    "${entry.stepCount} steps • ${entry.durationMs}ms • ${entry.providerName}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = NovaTextSecondary
                            )

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val parsed = remember(entry.stepsJson) { parseSteps(entry.stepsJson) }
                                    parsed.forEachIndexed { idx, stepObj ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White.copy(alpha = 0.05f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                val retryLabel = if (stepObj.attempt > 1) {
                                                    if (isArabic) " (محاولة ${stepObj.attempt})" else " (Attempt ${stepObj.attempt})"
                                                } else ""
                                                Text(
                                                    text = "${idx + 1}. ${stepObj.title}$retryLabel",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = NovaTextPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (stepObj.output.isNotBlank()) {
                                                    Text(
                                                        text = stepObj.output,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = NovaTextSecondary
                                                    )
                                                }
                                                if (stepObj.verify.isNotBlank()) {
                                                    Text(
                                                        text = stepObj.verify,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NovaSuccess
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { onRerunCommand(entry.command) },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NovaCyan.copy(alpha = 0.12f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay,
                                        contentDescription = if (isArabic) "إعادة تنفيذ الأمر" else "Re-run command",
                                        tint = NovaCyan
                                    )
                                }
                                Spacer(modifier = Modifier.size(8.dp))
                                IconButton(onClick = { onDeleteItem(entry.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isArabic) "حذف السجل" else "Delete entry",
                                        tint = NovaDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Saved Memory View
            if (memories.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = NovaSuccess.copy(alpha = 0.7f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (isArabic) "ذاكرة NOVA فارغة حالياً" else "NOVA memory is empty",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaTextPrimary
                        )
                        Text(
                            text = if (isArabic) {
                                "اطلب من NOVA مثل: «افتح يوتيوب وابحث عن أفضل ألعاب Android ثم افتح أول فيديو واحفظ اسمه» ليُحفظ العنوان هنا."
                            } else {
                                "Try asking: \"Open YouTube and search for best Android games then open the first video and save its title\"."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaTextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(memories, key = { it.id }) { memory ->
                        GlassCard(
                            accentBorder = NovaSuccess.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = memory.sourceApp.ifBlank { "NOVA" }, color = NovaSuccess)
                                Text(
                                    text = dateFormatter.format(Date(memory.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaTextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = memory.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTextPrimary
                            )
                            if (memory.queryContext.isNotBlank()) {
                                Text(
                                    text = if (isArabic) "البحث: ${memory.queryContext}" else "Query: ${memory.queryContext}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaTextSecondary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("NOVA", memory.title))
                                        Toast.makeText(
                                            context,
                                            if (isArabic) "تم نسخ العنوان" else "Title copied",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = if (isArabic) "نسخ العنوان" else "Copy title",
                                        tint = NovaCyan
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteMemory(memory.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isArabic) "حذف من الذاكرة" else "Delete memory",
                                        tint = NovaDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ParsedHistoryStep(
    val title: String,
    val output: String,
    val verify: String,
    val attempt: Int
)

private fun parseSteps(json: String): List<ParsedHistoryStep> {
    return runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            ParsedHistoryStep(
                title = obj.optString("title", obj.optString("tool")),
                output = obj.optString("output"),
                verify = obj.optString("verify"),
                attempt = obj.optInt("attempt", 1)
            )
        }
    }.getOrDefault(emptyList())
}
