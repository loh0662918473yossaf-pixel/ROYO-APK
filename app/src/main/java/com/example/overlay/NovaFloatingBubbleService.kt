package com.example.overlay

import android.accessibilityservice.AccessibilityService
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
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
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
 * Real WindowManager draggable floating bubble overlay over other apps.
 * Supports customizable size/opacity, saved screen position, live AgentPhase ring color,
 * and quick actions (Open, Voice, Read Screen, Back, Emergency Stop).
 */
class NovaFloatingBubbleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var rootContainer: LinearLayout? = null
    private var bubbleView: FrameLayout? = null
    private var bubbleIcon: ImageView? = null
    private var menuRow: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var isMenuExpanded = false
    private var currentRingColor: Int = Color.parseColor("#FF00E5FF")
    private var currentBubbleSizeDp: Int = 58
    private var currentBubbleOpacity: Float = 0.96f
    private var isArabic: Boolean = true

    private var openPill: TextView? = null
    private var voicePill: TextView? = null
    private var readPill: TextView? = null
    private var backPill: TextView? = null
    private var stopPill: TextView? = null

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
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_EMERGENCY_STOP -> {
                (application as? NovaApplication)?.container?.toolExecutor?.stopImmediately()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        serviceScope.cancel()
        removeOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun observeAgentPhase() {
        val executor = (application as? NovaApplication)?.container?.toolExecutor ?: return
        serviceScope.launch {
            executor.session.collect { state ->
                val ringHex = when (state.currentPhase) {
                    AgentPhase.OBSERVE, AgentPhase.THINK, AgentPhase.ACT -> "#FF2979FF"
                    AgentPhase.RETRYING, AgentPhase.AWAITING_CONFIRMATION -> "#FFFFB74D"
                    AgentPhase.VERIFY, AgentPhase.COMPLETED -> "#FF00E6A8"
                    AgentPhase.FAILED, AgentPhase.CANCELLED -> "#FFFF4D6D"
                    AgentPhase.IDLE -> "#FF00E5FF"
                }
                currentRingColor = Color.parseColor(ringHex)
                applyBubbleVisuals()
            }
        }
    }

    private fun observeSettings() {
        val prefsRepo = (application as? NovaApplication)?.container?.preferencesRepository ?: return
        serviceScope.launch {
            prefsRepo.settingsFlow.collect { settings ->
                currentBubbleSizeDp = settings.bubbleSizeDp.coerceIn(48, 74)
                currentBubbleOpacity = settings.bubbleOpacity.coerceIn(0.45f, 1.0f)
                isArabic = settings.languageCode != "en"
                applyBubbleVisuals()
                applyMenuLabels()
            }
        }
    }

    private fun applyBubbleVisuals() {
        val bubble = bubbleView ?: return
        val icon = bubbleIcon ?: return
        val sizePx = dp(currentBubbleSizeDp)
        val lp = bubble.layoutParams as? LinearLayout.LayoutParams
        if (lp != null && (lp.width != sizePx || lp.height != sizePx)) {
            lp.width = sizePx
            lp.height = sizePx
            bubble.layoutParams = lp
        }
        val pad = dp((currentBubbleSizeDp * 0.24f).toInt().coerceAtLeast(10))
        icon.setPadding(pad, pad, pad, pad)
        bubble.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#E60B1A33"), Color.parseColor("#E6061020"))
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke(dp(2), currentRingColor)
        }
        bubble.alpha = currentBubbleOpacity
        icon.setColorFilter(currentRingColor)
        rootContainer?.let { root ->
            params?.let { wmParams ->
                runCatching { windowManager?.updateViewLayout(root, wmParams) }
            }
        }
    }

    private fun applyMenuLabels() {
        openPill?.text = if (isArabic) "فتح" else "Open"
        voicePill?.text = if (isArabic) "صوت" else "Voice"
        readPill?.text = if (isArabic) "شاشة" else "Read"
        backPill?.text = if (isArabic) "رجوع" else "Back"
        stopPill?.text = if (isArabic) "إيقاف" else "Stop"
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

        val savedX = positionPrefs.getInt(KEY_POS_X, dp(18)).coerceAtLeast(0)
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

        val bubbleSize = dp(currentBubbleSizeDp)
        val bubble = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(bubbleSize, bubbleSize)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#E60B1A33"), Color.parseColor("#E6061020"))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), currentRingColor)
            }
            alpha = currentBubbleOpacity
            elevation = dp(10).toFloat()
            contentDescription = "NOVA AI Floating Bubble"
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_nova_notification)
            setColorFilter(currentRingColor)
            val pad = dp(14)
            setPadding(pad, pad, pad, pad)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        bubble.addView(icon)

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            val padH = dp(8)
            val padV = dp(4)
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(24).toFloat()
                setColor(Color.parseColor("#EB0A1426"))
                setStroke(dp(1), Color.parseColor("#6600E5FF"))
            }
            val mlp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
            layoutParams = mlp
        }

        openPill = createActionPill(if (isArabic) "فتح" else "Open", "#FF00E5FF") {
            launchNova(autoVoice = false)
            toggleMenu()
        }.also { menu.addView(it) }

        voicePill = createActionPill(if (isArabic) "صوت" else "Voice", "#FF2979FF") {
            launchNova(autoVoice = true)
            toggleMenu()
        }.also { menu.addView(it) }

        readPill = createActionPill(if (isArabic) "شاشة" else "Read", "#FF00E6A8") {
            val service = NovaAccessibilityService.instance.value
            val message = if (service != null) {
                service.analyzeScreenStructure().lines().take(4).joinToString("\n")
            } else {
                if (isArabic) {
                    "فعّل خدمة Accessibility لقراءة الشاشة"
                } else {
                    "Enable Accessibility service to read screen"
                }
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            toggleMenu()
        }.also { menu.addView(it) }

        backPill = createActionPill(if (isArabic) "رجوع" else "Back", "#FFFFB74D") {
            val service = NovaAccessibilityService.instance.value
            if (service != null) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            } else {
                Toast.makeText(
                    this,
                    if (isArabic) "فعّل خدمة Accessibility للرجوع" else "Enable Accessibility for Back",
                    Toast.LENGTH_SHORT
                ).show()
            }
            toggleMenu()
        }.also { menu.addView(it) }

        stopPill = createActionPill(if (isArabic) "إيقاف" else "Stop", "#FFFF4D6D") {
            (application as? NovaApplication)?.container?.toolExecutor?.stopImmediately()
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
                        positionPrefs.edit()
                            .putInt(KEY_POS_X, currentParams.x)
                            .putInt(KEY_POS_Y, currentParams.y)
                            .apply()
                    } else {
                        toggleMenu()
                    }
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
            setOnClickListener { onClick() }
        }
    }

    private fun toggleMenu() {
        isMenuExpanded = !isMenuExpanded
        menuRow?.visibility = if (isMenuExpanded) View.VISIBLE else View.GONE
    }

    private fun launchNova(autoVoice: Boolean) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_START_VOICE, autoVoice)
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
        readPill = null
        backPill = null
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
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nova_notification)
            .setContentTitle(getString(R.string.bubble_notification_title))
            .setContentText(getString(R.string.bubble_notification_text))
            .setContentIntent(openPending)
            .setOngoing(true)
            .addAction(0, if (isArabic) "إيقاف التنفيذ" else "Stop Task", emergencyPending)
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
