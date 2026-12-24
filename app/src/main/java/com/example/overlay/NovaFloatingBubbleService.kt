package com.example.overlay

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.NovaApplication
import com.example.R
import com.example.controller.AgentPhase
import com.example.controller.NovaAccessibilityService
import com.example.data.NovaSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Upgraded floating control orb over other apps with deep customization:
 * size, opacity, color theme, shape (circle/squircle/pill), smooth edge snapping,
 * idle auto-dimming, live AgentPhase ring colors, and toggleable quick actions
 * including direct AI Voice Chat launch.
 */
class NovaFloatingBubbleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val idleHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var rootContainer: LinearLayout? = null
    private var bubbleView: FrameLayout? = null
    private var bubbleIcon: ImageView? = null
    private var menuRow: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var isMenuExpanded = false
    private var currentSettings = NovaSettings()
    private var currentPhase: AgentPhase = AgentPhase.IDLE
    private var isDimmed = false

    private var openPill: TextView? = null
    private var voicePill: TextView? = null
    private var chatPill: TextView? = null
    private var readPill: TextView? = null
    private var backPill: TextView? = null
    private var homePill: TextView? = null
    private var stopPill: TextView? = null

    private val dimRunnable = Runnable {
        if (!isMenuExpanded && currentSettings.bubbleIdleDim && currentPhase == AgentPhase.IDLE) {
            isDimmed = true
            bubbleView?.animate()?.alpha((currentSettings.bubbleOpacity * 0.48f).coerceAtLeast(0.28f))?.setDuration(300)?.start()
        }
    }

    private val positionPrefs by lazy {
        getSharedPreferences(PREFS_BUBBLE_POS, Context.MODE_PRIVATE)
    }

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        attachOverlayBubble()
        observeAgentPhase()
        observeSettings()
        scheduleIdleDim()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_EMERGENCY_STOP -> {
                (application as? NovaApplication)?.container?.let {
                    it.voiceReplyManager.stop()
                    it.toolExecutor.stopImmediately()
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        idleHandler.removeCallbacks(dimRunnable)
        serviceScope.cancel()
        removeOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun observeAgentPhase() {
        val executor = (application as? NovaApplication)?.container?.toolExecutor ?: return
        serviceScope.launch {
            executor.session.collect { state ->
                currentPhase = state.currentPhase
                if (currentPhase != AgentPhase.IDLE) {
                    wakeBubble()
                } else {
                    scheduleIdleDim()
                }
                applyBubbleVisuals()
            }
        }
    }

    private fun observeSettings() {
        val prefsRepo = (application as? NovaApplication)?.container?.preferencesRepository ?: return
        serviceScope.launch {
            prefsRepo.settingsFlow.collect { settings ->
                currentSettings = settings
                applyBubbleVisuals()
                applyMenuCustomization()
                scheduleIdleDim()
            }
        }
    }

    private fun resolveRingColor(): Int {
        val themeHex = when (currentSettings.bubbleThemeColor) {
            "BLUE" -> "#FF2979FF"
            "EMERALD" -> "#FF00E6A8"
            "VIOLET" -> "#FF9D6BFF"
            "AMBER" -> "#FFFFB74D"
            else -> "#FF00E5FF"
        }
        val phaseHex = when (currentPhase) {
            AgentPhase.OBSERVE, AgentPhase.THINK, AgentPhase.ACT -> "#FF2979FF"
            AgentPhase.RETRYING, AgentPhase.AWAITING_CONFIRMATION -> "#FFFFB74D"
            AgentPhase.VERIFY, AgentPhase.COMPLETED -> "#FF00E6A8"
            AgentPhase.FAILED, AgentPhase.CANCELLED -> "#FFFF4D6D"
            AgentPhase.IDLE -> themeHex
        }
        return Color.parseColor(phaseHex)
    }

    private fun applyBubbleVisuals() {
        val bubble = bubbleView ?: return
        val icon = bubbleIcon ?: return
        val sizeDp = currentSettings.bubbleSizeDp.coerceIn(48, 76)
        val heightPx = dp(sizeDp)
        val widthPx = if (currentSettings.bubbleShape == "PILL") dp(sizeDp + 18) else heightPx

        val lp = bubble.layoutParams as? LinearLayout.LayoutParams
        if (lp != null && (lp.width != widthPx || lp.height != heightPx)) {
            lp.width = widthPx
            lp.height = heightPx
            bubble.layoutParams = lp
        }

        val pad = dp((sizeDp * 0.24f).toInt().coerceAtLeast(10))
        icon.setPadding(pad, pad, pad, pad)

        val ringColor = resolveRingColor()
        val drawable = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#EB0C1D3A"), Color.parseColor("#EB050D1A"))
        ).apply {
            when (currentSettings.bubbleShape) {
                "SQUIRCLE" -> {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp((sizeDp * 0.30f).toInt()).toFloat()
                }
                "PILL" -> {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(sizeDp).toFloat()
                }
                else -> shape = GradientDrawable.OVAL
            }
            setStroke(dp(2), ringColor)
        }
        bubble.background = drawable
        icon.setColorFilter(ringColor)

        val targetAlpha = if (isDimmed && !isMenuExpanded && currentPhase == AgentPhase.IDLE) {
            (currentSettings.bubbleOpacity * 0.48f).coerceAtLeast(0.28f)
        } else {
            currentSettings.bubbleOpacity.coerceIn(0.40f, 1.0f)
        }
        bubble.alpha = targetAlpha

        rootContainer?.let { root ->
            params?.let { wmParams ->
                runCatching { windowManager?.updateViewLayout(root, wmParams) }
            }
        }
    }

    private fun applyMenuCustomization() {
        val isArabic = currentSettings.languageCode != "en"
        val ringHex = String.format("#%06X", 0xFFFFFF and resolveRingColor())
        openPill?.text = if (isArabic) "فتح" else "Open"
        voicePill?.apply {
            text = if (isArabic) "تحكم" else "Cmd"
            visibility = if (currentSettings.bubbleActionVoice) View.VISIBLE else View.GONE
        }
        chatPill?.apply {
            text = if (isArabic) "دردشة AI" else "AI Chat"
            visibility = if (currentSettings.bubbleActionChat) View.VISIBLE else View.GONE
        }
        readPill?.apply {
            text = if (isArabic) "شاشة" else "Read"
            visibility = if (currentSettings.bubbleActionRead) View.VISIBLE else View.GONE
        }
        backPill?.apply {
            text = if (isArabic) "رجوع" else "Back"
            visibility = if (currentSettings.bubbleActionBack) View.VISIBLE else View.GONE
        }
        homePill?.apply {
            text = if (isArabic) "رئيسية" else "Home"
            visibility = if (currentSettings.bubbleActionHome) View.VISIBLE else View.GONE
        }
        stopPill?.text = if (isArabic) "إيقاف" else "Stop"

        menuRow?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(24).toFloat()
            setColor(Color.parseColor("#F00A1426"))
            setStroke(dp(1), Color.parseColor("#77${ringHex.removePrefix("#")}"))
        }
    }

    private fun wakeBubble() {
        isDimmed = false
        idleHandler.removeCallbacks(dimRunnable)
        bubbleView?.animate()?.alpha(currentSettings.bubbleOpacity.coerceIn(0.40f, 1.0f))?.setDuration(150)?.start()
    }

    private fun scheduleIdleDim() {
        idleHandler.removeCallbacks(dimRunnable)
        if (currentSettings.bubbleIdleDim && !isMenuExpanded && currentPhase == AgentPhase.IDLE) {
            idleHandler.postDelayed(dimRunnable, 4200L)
        }
    }

    private fun snapToEdge(container: View, lp: WindowManager.LayoutParams) {
        if (!currentSettings.bubbleEdgeSnap) return
        val screenWidth = resources.displayMetrics.widthPixels
        val targetX = if (lp.x + container.width / 2 < screenWidth / 2) {
            dp(10)
        } else {
            (screenWidth - container.width - dp(10)).coerceAtLeast(0)
        }
        val startX = lp.x
        ValueAnimator.ofInt(startX, targetX).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                lp.x = anim.animatedValue as Int
                runCatching { windowManager?.updateViewLayout(container, lp) }
            }
            start()
        }
        positionPrefs.edit().putInt(KEY_POS_X, targetX).putInt(KEY_POS_Y, lp.y).apply()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlayBubble() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val savedX = positionPrefs.getInt(KEY_POS_X, dp(16)).coerceAtLeast(0)
        val savedY = positionPrefs.getInt(KEY_POS_Y, dp(180)).coerceAtLeast(0)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX
            y = savedY
        }
        params = lp

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val bubbleSize = dp(currentSettings.bubbleSizeDp)
        val bubble = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(bubbleSize, bubbleSize)
            elevation = dp(12).toFloat()
            contentDescription = "NOVA AI Floating Bubble"
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_nova_notification)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        bubble.addView(icon)

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
        }

        openPill = createActionPill("فتح", "#FF00E5FF") {
            launchNova(mode = LAUNCH_OPEN)
            toggleMenu()
        }.also { menu.addView(it) }

        voicePill = createActionPill("تحكم", "#FF2979FF") {
            launchNova(mode = LAUNCH_VOICE_CONTROL)
            toggleMenu()
        }.also { menu.addView(it) }

        chatPill = createActionPill("دردشة AI", "#FF9D6BFF") {
            launchNova(mode = LAUNCH_VOICE_CHAT)
            toggleMenu()
        }.also { menu.addView(it) }

        readPill = createActionPill("شاشة", "#FF00E6A8") {
            val isAr = currentSettings.languageCode != "en"
            val service = NovaAccessibilityService.instance.value
            val message = if (service != null) {
                service.analyzeScreenStructure().lines().take(4).joinToString("\n")
            } else {
                if (isAr) "فعّل خدمة Accessibility لقراءة الشاشة" else "Enable Accessibility to read screen"
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            toggleMenu()
        }.also { menu.addView(it) }

        backPill = createActionPill("رجوع", "#FFFFB74D") {
            val service = NovaAccessibilityService.instance.value
            if (service != null) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            } else {
                val isAr = currentSettings.languageCode != "en"
                Toast.makeText(
                    this,
                    if (isAr) "فعّل خدمة Accessibility للرجوع" else "Enable Accessibility for Back",
                    Toast.LENGTH_SHORT
                ).show()
            }
            toggleMenu()
        }.also { menu.addView(it) }

        homePill = createActionPill("رئيسية", "#FF00E5FF") {
            val service = NovaAccessibilityService.instance.value
            if (service != null) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }
            toggleMenu()
        }.also { menu.addView(it) }

        stopPill = createActionPill("إيقاف", "#FFFF4D6D") {
            (application as? NovaApplication)?.container?.let {
                it.voiceReplyManager.stop()
                it.toolExecutor.stopImmediately()
            }
            toggleMenu()
        }.also { menu.addView(it) }

        menu.addView(createActionPill("×", "#FFB0BEC5") {
            stopSelf()
        })

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            val currentParams = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    wakeBubble()
                    initialX = currentParams.x
                    initialY = currentParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        moved = true
                        currentParams.x = (initialX + dx).coerceAtLeast(0)
                        currentParams.y = (initialY + dy).coerceAtLeast(0)
                        runCatching { wm.updateViewLayout(container, currentParams) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        if (!isMenuExpanded && currentSettings.bubbleEdgeSnap) {
                            snapToEdge(container, currentParams)
                        } else {
                            positionPrefs.edit()
                                .putInt(KEY_POS_X, currentParams.x)
                                .putInt(KEY_POS_Y, currentParams.y)
                                .apply()
                        }
                    } else {
                        toggleMenu()
                    }
                    scheduleIdleDim()
                    true
                }
                else -> false
            }
        }

        container.addView(bubble)
        container.addView(menu)
        rootContainer = container
        bubbleView = bubble
        bubbleIcon = icon
        menuRow = menu
        applyBubbleVisuals()
        applyMenuCustomization()
        runCatching { wm.addView(container, lp) }
    }

    private fun createActionPill(label: String, colorHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(colorHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(9), dp(8), dp(9), dp(8))
            minHeight = dp(42)
            gravity = Gravity.CENTER
            setOnClickListener {
                wakeBubble()
                onClick()
            }
        }
    }

    private fun toggleMenu() {
        isMenuExpanded = !isMenuExpanded
        menuRow?.visibility = if (isMenuExpanded) View.VISIBLE else View.GONE
        if (isMenuExpanded) wakeBubble() else scheduleIdleDim()
    }

    private fun launchNova(mode: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_START_VOICE, mode == LAUNCH_VOICE_CONTROL || mode == LAUNCH_VOICE_CHAT)
            putExtra(EXTRA_LAUNCH_CHAT_MODE, mode == LAUNCH_VOICE_CHAT)
        }
        startActivity(intent)
    }

    private fun removeOverlay() {
        val root = rootContainer
        if (root != null) {
            runCatching { windowManager?.removeView(root) }
        }
        rootContainer = null
        bubbleView = null
        bubbleIcon = null
        menuRow = null
        openPill = null
        voicePill = null
        chatPill = null
        readPill = null
        backPill = null
        homePill = null
        stopPill = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.bubble_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.bubble_channel_description)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPending = PendingIntent.getService(
            this,
            2,
            Intent(this, NovaFloatingBubbleService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val emergencyPending = PendingIntent.getService(
            this,
            3,
            Intent(this, NovaFloatingBubbleService::class.java).apply { action = ACTION_EMERGENCY_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val isAr = currentSettings.languageCode != "en"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nova_notification)
            .setContentTitle(getString(R.string.bubble_notification_title))
            .setContentText(getString(R.string.bubble_notification_text))
            .setContentIntent(openPending)
            .setOngoing(true)
            .addAction(0, if (isAr) "إيقاف التنفيذ" else "Stop Task", emergencyPending)
            .addAction(0, getString(R.string.bubble_notification_stop), stopPending)
            .build()
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        const val CHANNEL_ID = "nova_bubble_channel"
        const val NOTIFICATION_ID = 4109
        const val ACTION_STOP_SERVICE = "com.example.overlay.STOP_BUBBLE"
        const val ACTION_EMERGENCY_STOP = "com.example.overlay.EMERGENCY_STOP"
        const val EXTRA_START_VOICE = "extra_start_voice"
        const val EXTRA_LAUNCH_CHAT_MODE = "extra_launch_chat_mode"
        private const val LAUNCH_OPEN = "open"
        private const val LAUNCH_VOICE_CONTROL = "voice_control"
        private const val LAUNCH_VOICE_CHAT = "voice_chat"
        private const val PREFS_BUBBLE_POS = "nova_bubble_pos"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, NovaFloatingBubbleService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, NovaFloatingBubbleService::class.java))
        }
    }
}
