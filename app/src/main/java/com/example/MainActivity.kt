package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.overlay.NovaFloatingBubbleService
import com.example.ui.components.NovaAmbientBackground
import com.example.ui.components.SensitiveActionConfirmDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaDeepNavy
import com.example.ui.theme.NovaObsidian
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTheme
import com.example.ui.viewmodel.NovaInteractionMode
import com.example.ui.viewmodel.NovaViewModel

private const val ROUTE_HOME = "nova_home"
private const val ROUTE_TOOLS = "nova_tools"
private const val ROUTE_HISTORY = "nova_history"
private const val ROUTE_SETTINGS = "nova_settings"

private data class NovaDestination(
    val route: String,
    val labelRes: Int,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NOVA_DESTINATIONS = listOf(
    NovaDestination(ROUTE_HOME, R.string.nav_home, "NOVA", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_home"),
    NovaDestination(ROUTE_TOOLS, R.string.nav_tools, "Tools", Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_tools"),
    NovaDestination(ROUTE_HISTORY, R.string.nav_history, "History", Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    NovaDestination(ROUTE_SETTINGS, R.string.nav_settings, "Status", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    private val viewModel: NovaViewModel by viewModels()
    private val pendingVoiceTrigger = mutableStateOf(false)
    private val pendingChatMode = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Must run before setContent, ViewModels, or any Firebase AI call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(NovaFloatingBubbleService.EXTRA_START_VOICE, false) == true) {
            pendingVoiceTrigger.value = true
        }
        if (intent?.getBooleanExtra(NovaFloatingBubbleService.EXTRA_LAUNCH_CHAT_MODE, false) == true) {
            pendingChatMode.value = true
        }

        setContent {
            NovaTheme {
                NovaAppRoot(
                    viewModel = viewModel,
                    shouldAutoStartVoice = pendingVoiceTrigger.value,
                    shouldLaunchChatMode = pendingChatMode.value,
                    onVoiceTriggerHandled = {
                        pendingVoiceTrigger.value = false
                        pendingChatMode.value = false
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(NovaFloatingBubbleService.EXTRA_LAUNCH_CHAT_MODE, false)) {
            pendingChatMode.value = true
        }
        if (intent.getBooleanExtra(NovaFloatingBubbleService.EXTRA_START_VOICE, false)) {
            pendingVoiceTrigger.value = true
        }
    }
}

@Composable
private fun NovaAppRoot(
    viewModel: NovaViewModel,
    shouldAutoStartVoice: Boolean,
    shouldLaunchChatMode: Boolean,
    onVoiceTriggerHandled: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_HOME

    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val session by viewModel.executionSession.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val voiceRms by viewModel.voiceRms.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val bubbleRunning by viewModel.bubbleRunning.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val accessibilityConnected by viewModel.accessibilityConnected.collectAsStateWithLifecycle()
    val screenNodes by viewModel.screenNodes.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val historyInsights by viewModel.historyInsights.collectAsStateWithLifecycle()
    val savedMemories by viewModel.savedMemories.collectAsStateWithLifecycle()
    val taskContext by viewModel.taskContext.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val interactionMode by viewModel.interactionMode.collectAsStateWithLifecycle()
    val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isArabic = settings.languageCode != "en"

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemState()
        if (granted) {
            viewModel.startVoiceRecognition()
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemState()
    }

    val triggerVoice: () -> Unit = {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            viewModel.startVoiceRecognition()
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleToggleBubble: (Boolean) -> Unit = { enable ->
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifOk = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifOk) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        viewModel.toggleFloatingBubble(enable)
    }

    LaunchedEffect(shouldAutoStartVoice, shouldLaunchChatMode) {
        if (shouldLaunchChatMode) {
            viewModel.setInteractionMode(NovaInteractionMode.VOICE_CHAT)
        } else if (shouldAutoStartVoice) {
            viewModel.setInteractionMode(NovaInteractionMode.CONTROL)
        }
        if (shouldAutoStartVoice || shouldLaunchChatMode) {
            navController.navigate(ROUTE_HOME) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            if (shouldAutoStartVoice) {
                triggerVoice()
            }
            onVoiceTriggerHandled()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NovaAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = NovaDeepNavy.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NOVA_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val labelText = if (isArabic) stringResource(dest.labelRes) else dest.labelEn
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = labelText
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NovaObsidian,
                                        selectedTextColor = NovaCyan,
                                        indicatorColor = NovaCyan,
                                        unselectedIconColor = NovaTextMuted,
                                        unselectedTextColor = NovaTextMuted
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = NovaDeepNavy.copy(alpha = 0.88f),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            NOVA_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val labelText = if (isArabic) stringResource(dest.labelRes) else dest.labelEn
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = labelText
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NovaObsidian,
                                        selectedTextColor = NovaCyan,
                                        indicatorColor = NovaCyan,
                                        unselectedIconColor = NovaTextMuted,
                                        unselectedTextColor = NovaTextMuted
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    messages = messages,
                                    session = session,
                                    taskContext = taskContext,
                                    savedMemoryCount = savedMemories.size,
                                    learnedCommands = historyInsights.frequentCommands,
                                    isArabic = isArabic,
                                    interactionMode = interactionMode,
                                    isAiThinking = isAiThinking,
                                    isSpeaking = isSpeaking,
                                    activeProviderId = settings.aiProviderId,
                                    voiceState = voiceState,
                                    voiceRms = voiceRms,
                                    permissions = permissions,
                                    bubbleRunning = bubbleRunning,
                                    onModeChange = viewModel::setInteractionMode,
                                    onSubmitCommand = viewModel::submitInput,
                                    onVoiceOrbClick = triggerVoice,
                                    onStopClick = viewModel::stopImmediately,
                                    onSpeakMessage = viewModel::speakMessage,
                                    onStopSpeaking = viewModel::stopSpeaking,
                                    onClearContext = viewModel::clearTaskContext,
                                    onToggleBubble = { handleToggleBubble(!bubbleRunning) },
                                    onOpenPermission = viewModel::openPermissionSettings
                                )
                            }
                            composable(ROUTE_TOOLS) {
                                ToolsScreen(
                                    telemetry = telemetry,
                                    accessibilityConnected = accessibilityConnected,
                                    screenNodes = screenNodes,
                                    installedApps = installedApps,
                                    onBrightnessApply = viewModel::setBrightnessQuick,
                                    onVolumeApply = viewModel::setVolumeQuick,
                                    onToggleDnd = viewModel::toggleDndQuick,
                                    onOpenSettingsSection = viewModel::openSettingsSection,
                                    onInspectScreen = viewModel::inspectCurrentScreen,
                                    onOpenAccessibilitySettings = {
                                        viewModel.openPermissionSettings(
                                            com.example.controller.PermissionRequirement.ACCESSIBILITY
                                        )
                                    },
                                    onLaunchApp = viewModel::launchApp
                                )
                            }
                            composable(ROUTE_HISTORY) {
                                HistoryScreen(
                                    items = history,
                                    memories = savedMemories,
                                    isArabic = isArabic,
                                    onRerunCommand = { cmd ->
                                        viewModel.setInteractionMode(NovaInteractionMode.CONTROL)
                                        navigateTo(ROUTE_HOME)
                                        viewModel.submitCommand(cmd)
                                    },
                                    onDeleteItem = viewModel::deleteHistoryItem,
                                    onClearAll = viewModel::clearAllHistory,
                                    onDeleteMemory = viewModel::deleteMemoryItem,
                                    onClearAllMemories = viewModel::clearAllMemories
                                )
                            }
                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    permissions = permissions,
                                    settings = settings,
                                    providers = viewModel.allAiProviders,
                                    bubbleRunning = bubbleRunning,
                                    insights = historyInsights,
                                    savedMemoryCount = savedMemories.size,
                                    totalToolsCount = viewModel.totalToolsCount,
                                    onOpenPermission = viewModel::openPermissionSettings,
                                    onRequestMicPermission = triggerVoice,
                                    onToggleBubble = handleToggleBubble,
                                    onBubbleSizeChange = viewModel::setBubbleSizeDp,
                                    onBubbleOpacityChange = viewModel::setBubbleOpacity,
                                    onBubbleThemeChange = viewModel::setBubbleThemeColor,
                                    onBubbleShapeChange = viewModel::setBubbleShape,
                                    onBubbleEdgeSnapChange = viewModel::setBubbleEdgeSnap,
                                    onBubbleIdleDimChange = viewModel::setBubbleIdleDim,
                                    onBubbleActionToggle = viewModel::setBubbleActionVisibility,
                                    onSelectAiProvider = viewModel::setAiProvider,
                                    onToggleTts = viewModel::setTtsEnabled,
                                    onTtsRateChange = viewModel::setTtsSpeechRate,
                                    onToggleContinuousVoiceChat = viewModel::setContinuousVoiceChat,
                                    onToggleConfirmSensitive = viewModel::setConfirmSensitive,
                                    onToggleVoiceAutoExecute = viewModel::setVoiceAutoExecute,
                                    onSelectLanguage = viewModel::setLanguage
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Gate Dialog for Sensitive or Irreversible Operations
    session.pendingConfirmationStep?.let { pendingStep ->
        SensitiveActionConfirmDialog(
            step = pendingStep,
            onApprove = { viewModel.confirmPendingAction(true) },
            onDecline = { viewModel.confirmPendingAction(false) }
        )
    }
}
