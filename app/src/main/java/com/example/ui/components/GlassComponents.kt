package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.controller.AgentPhase
import com.example.controller.AgentTaskContext
import com.example.controller.ExecutionStepState
import com.example.controller.StepStatus
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaDanger
import com.example.ui.theme.NovaElectricBlue
import com.example.ui.theme.NovaGlassBorder
import com.example.ui.theme.NovaGlassBorderSubtle
import com.example.ui.theme.NovaGlassFill
import com.example.ui.theme.NovaGlassFillStrong
import com.example.ui.theme.NovaObsidian
import com.example.ui.theme.NovaSuccess
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaWarning

@Composable
fun NovaAmbientBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaObsidian)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NovaElectricBlue.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.maxDimension * 0.58f
                ),
                radius = size.maxDimension * 0.58f,
                center = Offset(size.width * 0.14f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NovaCyan.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.40f),
                    radius = size.maxDimension * 0.50f
                ),
                radius = size.maxDimension * 0.50f,
                center = Offset(size.width * 0.88f, size.height * 0.40f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NovaElectricBlue.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.94f),
                    radius = size.maxDimension * 0.46f
                ),
                radius = size.maxDimension * 0.46f,
                center = Offset(size.width * 0.5f, size.height * 0.94f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    strong: Boolean = false,
    accentBorder: Color = if (strong) NovaGlassBorder else NovaGlassBorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (strong) NovaGlassFillStrong else NovaGlassFill)
            .border(1.dp, accentBorder, shape)
            .animateContentSize()
            .padding(16.dp),
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Live Observe -> Think -> Act -> Verify agent loop indicator bar.
 */
@Composable
fun AgentLoopIndicator(
    currentPhase: AgentPhase,
    modifier: Modifier = Modifier
) {
    val stages = listOf(
        Triple(AgentPhase.OBSERVE, "ملاحظة", Icons.Rounded.Visibility),
        Triple(AgentPhase.THINK, "تحليل", Icons.Rounded.Psychology),
        Triple(AgentPhase.ACT, "تنفيذ", Icons.Rounded.TouchApp),
        Triple(AgentPhase.VERIFY, "تحقق", Icons.Rounded.Verified)
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NovaObsidian.copy(alpha = 0.55f))
            .border(1.dp, NovaGlassBorderSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        stages.forEachIndexed { idx, (phase, label, icon) ->
            val isActive = currentPhase == phase ||
                (phase == AgentPhase.ACT && currentPhase == AgentPhase.RETRYING) ||
                (phase == AgentPhase.THINK && currentPhase == AgentPhase.AWAITING_CONFIRMATION)
            val isPassed = currentPhase == AgentPhase.COMPLETED ||
                (currentPhase == AgentPhase.THINK && idx == 0) ||
                ((currentPhase == AgentPhase.ACT || currentPhase == AgentPhase.RETRYING) && idx < 2) ||
                (currentPhase == AgentPhase.VERIFY && idx < 3)

            val tint by animateColorAsState(
                targetValue = when {
                    currentPhase == AgentPhase.RETRYING && phase == AgentPhase.ACT -> NovaWarning
                    currentPhase == AgentPhase.AWAITING_CONFIRMATION && phase == AgentPhase.THINK -> NovaWarning
                    currentPhase == AgentPhase.FAILED && isActive -> NovaDanger
                    isActive -> NovaCyan
                    isPassed -> NovaSuccess
                    else -> NovaTextMuted
                },
                label = "stage_color_$idx"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isActive) tint.copy(alpha = 0.18f) else Color.Transparent)
                    .border(
                        width = if (isActive) 1.dp else 0.dp,
                        color = if (isActive) tint.copy(alpha = 0.55f) else Color.Transparent,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Compact glass card showing active Task Context Memory remembered across commands.
 */
@Composable
fun ActiveTaskContextCard(
    context: AgentTaskContext,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 18.dp,
        accentBorder = NovaCyan.copy(alpha = 0.28f),
        modifier = modifier.fillMaxWidth()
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
                    imageVector = Icons.Rounded.BookmarkAdded,
                    contentDescription = "سياق المهمة",
                    tint = NovaCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "سياق المهمة النشطة",
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTextPrimary
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.testTag("clear_context_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "مسح سياق المهمة",
                    tint = NovaTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (context.lastApp.isNotBlank()) {
                ContextDetailLine("التطبيق:", context.lastApp)
            }
            if (context.lastQuery.isNotBlank()) {
                ContextDetailLine("آخر بحث:", context.lastQuery)
            }
            if (context.lastOpenedTitle.isNotBlank()) {
                ContextDetailLine("العنصر المفتوح:", context.lastOpenedTitle)
            }
            if (context.lastSavedItem.isNotBlank()) {
                ContextDetailLine("آخر عنصر محفوظ:", context.lastSavedItem, accent = NovaSuccess)
            }
        }
    }
}

@Composable
private fun ContextDetailLine(
    label: String,
    value: String,
    accent: Color = NovaCyan
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = NovaTextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Large glowing circular voice orb backed by generated orbital aura art and
 * dual rotating reactive Canvas rings synced to listening, agent phase, and audio RMS.
 */
@Composable
fun NovaVoiceOrb(
    isListening: Boolean,
    isExecuting: Boolean,
    phase: AgentPhase,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "nova_orb")
    val spinOuter by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isExecuting) 2800 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin_outer"
    )
    val spinInner by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isExecuting) 4200 else 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin_inner"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 600 else 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val activeColor by animateColorAsState(
        targetValue = when {
            isListening -> NovaCyan
            phase == AgentPhase.RETRYING || phase == AgentPhase.AWAITING_CONFIRMATION -> NovaWarning
            phase == AgentPhase.VERIFY -> NovaSuccess
            phase == AgentPhase.FAILED || phase == AgentPhase.CANCELLED -> NovaDanger
            isExecuting -> NovaElectricBlue
            else -> NovaCyan
        },
        label = "orb_color"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_nova_orb_aura_1798131728086)
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(188.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("nova_voice_orb_button"),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_nova_orb_aura_1798131728086,
            contentDescription = "هالة NOVA الصوتية",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension * 0.34f
            val reactiveBoost = if (isListening) rmsLevel * 19.dp.toPx() else 0f
            val outerRadius = (baseRadius * pulse) + reactiveBoost + 14.dp.toPx()

            drawCircle(
                color = activeColor.copy(alpha = if (isListening || isExecuting) 0.26f else 0.13f),
                radius = outerRadius
            )

            rotate(spinOuter) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, activeColor, NovaElectricBlue, Color.Transparent)
                    ),
                    startAngle = 0f,
                    sweepAngle = 250f,
                    useCenter = false,
                    style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            rotate(spinInner) {
                val inset = 12.dp.toPx()
                drawArc(
                    color = activeColor.copy(alpha = 0.52f),
                    startAngle = 40f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(106.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            activeColor.copy(alpha = 0.44f),
                            NovaObsidian.copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(listOf(activeColor, NovaElectricBlue)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isExecuting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(44.dp),
                    color = activeColor,
                    strokeWidth = 3.dp
                )
            } else {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "جارٍ الاستماع" else "تحدث مع NOVA",
                    tint = NovaTextPrimary,
                    modifier = Modifier.size(42.dp)
                )
            }
        }
    }
}

@Composable
fun ExecutionStepRow(
    step: ExecutionStepState,
    index: Int,
    modifier: Modifier = Modifier
) {
    val statusColor = when (step.status) {
        StepStatus.SUCCESS -> NovaSuccess
        StepStatus.FAILED -> NovaDanger
        StepStatus.RUNNING -> NovaCyan
        StepStatus.RETRYING, StepStatus.AWAITING_CONFIRMATION -> NovaWarning
        StepStatus.CANCELLED, StepStatus.SKIPPED -> NovaTextMuted
        StepStatus.PENDING -> NovaTextSecondary
    }
    val icon: ImageVector = when (step.status) {
        StepStatus.SUCCESS -> Icons.Rounded.CheckCircle
        StepStatus.FAILED -> Icons.Rounded.ErrorOutline
        StepStatus.RETRYING -> Icons.Rounded.AutoMode
        StepStatus.AWAITING_CONFIRMATION -> Icons.Rounded.Security
        StepStatus.CANCELLED, StepStatus.SKIPPED -> Icons.Rounded.PauseCircleOutline
        StepStatus.PENDING, StepStatus.RUNNING -> Icons.Rounded.HourglassTop
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, statusColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .animateContentSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (step.status == StepStatus.RUNNING || step.status == StepStatus.RETRYING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = statusColor,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = step.status.name,
                    tint = statusColor,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${index + 1}. ${step.toolCall.titleAr}",
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (step.attempt > 1) {
                    Text(
                        text = "محاولة ${step.attempt}/${step.toolCall.maxRetries + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaWarning
                    )
                }
            }
            Text(
                text = "${step.toolCall.tool.id} • ${step.phase.labelAr}",
                style = MaterialTheme.typography.labelMedium,
                color = NovaCyan.copy(alpha = 0.78f)
            )
            if (step.outputMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = step.outputMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor
                )
            }
            if (step.verificationNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = NovaSuccess,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = step.verificationNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaSuccess
                    )
                }
            }
            if (step.detail.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = step.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaTextSecondary
                )
            }
        }
    }
}

@Composable
fun EmergencyStopButton(
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onStop,
        colors = ButtonDefaults.buttonColors(
            containerColor = NovaDanger,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(50),
        modifier = modifier
            .height(48.dp)
            .testTag("emergency_stop_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = "إيقاف فوري",
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "إيقاف فوري",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SensitiveActionConfirmDialog(
    step: ExecutionStepState,
    onApprove: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = NovaObsidian,
        iconContentColor = NovaWarning,
        titleContentColor = NovaTextPrimary,
        textContentColor = NovaTextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = "تأكيد عملية حساسة",
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "تأكيد مطلوب قبل التنفيذ",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = step.toolCall.confirmationPromptAr ?: step.toolCall.titleAr,
                    style = MaterialTheme.typography.bodyLarge,
                    color = NovaTextPrimary
                )
                StatusPill(
                    text = "الأداة: ${step.toolCall.tool.id}",
                    color = NovaWarning
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NovaCyan,
                    contentColor = NovaObsidian
                ),
                modifier = Modifier.testTag("confirm_sensitive_action_button")
            ) {
                Text("موافق، نفّذ الآن")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDecline,
                border = BorderStroke(1.dp, NovaDanger.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NovaDanger),
                modifier = Modifier.testTag("decline_sensitive_action_button")
            ) {
                Text("إلغاء")
            }
        }
    )
}
