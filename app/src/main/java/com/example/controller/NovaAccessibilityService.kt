package com.example.controller

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Official Android Accessibility Service used ONLY on explicit user command
 * to observe visible UI nodes, tap matching elements or first results,
 * scroll, type text, extract titles, and invoke standard global actions.
 */
class NovaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        _instance.value = this
        _isConnected.value = true
        Log.i(TAG, "NovaAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()
        if (!pkg.isNullOrBlank()) {
            _currentPackage.value = pkg
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "NovaAccessibilityService interrupted")
    }

    override fun onDestroy() {
        _isConnected.value = false
        if (_instance.value === this) {
            _instance.value = null
        }
        super.onDestroy()
    }

    fun observeScreen(): ScreenObservation {
        val pkg = rootInActiveWindow?.packageName?.toString()
            ?.ifBlank { _currentPackage.value }
            ?: _currentPackage.value
        val nodes = readScreenNodes(maxNodes = 48)
        val texts = nodes.map { it.text.ifBlank { it.contentDescription } }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
        val signature = "$pkg|${nodes.size}|${texts.joinToString("|").hashCode()}"
        val summary = if (texts.isEmpty()) {
            "التطبيق: ${pkg.ifBlank { "غير معروف" }} (لا توجد نصوص ظاهرة)"
        } else {
            "التطبيق: ${pkg.ifBlank { "غير معروف" }} • ${texts.take(5).joinToString(" | ")}"
        }
        return ScreenObservation(
            accessibilityAvailable = true,
            foregroundPackage = pkg,
            nodeCount = nodes.size,
            signature = signature,
            summary = summary
        )
    }

    fun readScreenNodes(maxNodes: Int = 60): List<ScreenNodeInfo> {
        val root = rootInActiveWindow ?: return emptyList()
        val result = mutableListOf<ScreenNodeInfo>()
        collectNodes(root, result, maxNodes)
        return result
    }

    private fun collectNodes(
        node: AccessibilityNodeInfo?,
        out: MutableList<ScreenNodeInfo>,
        maxNodes: Int
    ) {
        if (node == null || out.size >= maxNodes) return
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        val viewId = node.viewIdResourceName?.substringAfter(":id/").orEmpty()
        val isInteresting = text.isNotEmpty() || desc.isNotEmpty() ||
            node.isEditable || (node.isClickable && viewId.isNotEmpty()) || node.isScrollable

        if (isInteresting && rect.width() > 0 && rect.height() > 0) {
            out.add(
                ScreenNodeInfo(
                    text = text,
                    contentDescription = desc,
                    viewId = viewId,
                    className = node.className?.toString()?.substringAfterLast('.').orEmpty(),
                    isClickable = node.isClickable,
                    isEditable = node.isEditable,
                    isScrollable = node.isScrollable,
                    centerX = rect.centerX(),
                    centerY = rect.centerY()
                )
            )
        }
        for (i in 0 until node.childCount) {
            if (out.size >= maxNodes) break
            collectNodes(node.getChild(i), out, maxNodes)
        }
    }

    fun summarizeScreen(maxItems: Int = 18): String {
        val pkg = _currentPackage.value.ifBlank { "غير معروف" }
        val nodes = readScreenNodes(maxNodes = 50)
            .map { it.text.ifBlank { it.contentDescription } }
            .filter { it.isNotBlank() }
            .distinct()
            .take(maxItems)

        return if (nodes.isEmpty()) {
            "التطبيق الحالي: $pkg — لا توجد نصوص ظاهرة قابلة للقراءة حالياً."
        } else {
            "التطبيق الحالي: $pkg\nالعناصر الظاهرة:\n• " + nodes.joinToString("\n• ")
        }
    }

    /**
     * Classifies visible UI nodes into semantic groups so NOVA understands
     * screen structure (inputs, clickable controls, scrollable views, and titles).
     */
    fun analyzeScreenStructure(): String {
        val pkg = rootInActiveWindow?.packageName?.toString()
            ?.ifBlank { _currentPackage.value }
            ?: _currentPackage.value.ifBlank { "غير معروف" }
        val nodes = readScreenNodes(maxNodes = 64)
        if (nodes.isEmpty()) {
            return "التطبيق: $pkg — لم أجد عناصر قابلة للقراءة (قد تكون الشاشة محمية أو فارغة)."
        }
        val editableCount = nodes.count { it.isEditable }
        val scrollableCount = nodes.count { it.isScrollable }
        val buttons = nodes.filter { it.isClickable }
            .map { it.text.ifBlank { it.contentDescription } }
            .filter { it.isNotBlank() }
            .distinct()
            .take(6)
        val headings = nodes.filter { !it.isEditable }
            .map { it.text.ifBlank { it.contentDescription } }
            .filter { it.length >= 10 }
            .distinct()
            .take(5)

        val sb = StringBuilder()
        sb.append("التطبيق الحالي: $pkg (${nodes.size} عنصر)\n")
        sb.append("حقول الكتابة: $editableCount • مناطق قابلة للتمرير: $scrollableCount\n")
        if (headings.isNotEmpty()) {
            sb.append("أبرز العناوين:\n• ").append(headings.joinToString("\n• ")).append("\n")
        }
        if (buttons.isNotEmpty()) {
            sb.append("أزرار قابلة للنقر:\n• ").append(buttons.joinToString("\n• "))
        }
        return sb.toString().trim()
    }

    /**
     * Intelligently locates the first substantive clickable result/video card
     * inside the main content area (skipping top chrome, search bars, and bottom nav).
     * Returns the extracted label of the clicked item if successful.
     */
    fun clickFirstResult(): String? {
        val root = rootInActiveWindow ?: return null
        val metrics = resources.displayMetrics
        val minTop = (metrics.heightPixels * 0.14f).toInt()
        val maxBottom = (metrics.heightPixels * 0.88f).toInt()

        val ignoredLabels = setOf(
            "back", "navigate up", "search", "clear", "voice search", "more options",
            "filters", "cast", "home", "shorts", "subscriptions", "library", "you",
            "all", "videos", "channels", "playlists", "menu", "share", "close",
            "رجوع", "بحث", "البحث الصوتي", "المزيد", "الرئيسية", "الاشتراكات",
            "المكتبة", "أنت", "الكل", "فيديوهات", "مشاركة", "إغلاق", "الفلاتر", "مسح"
        )

        val candidates = mutableListOf<Pair<AccessibilityNodeInfo, String>>()
        collectResultCandidates(root, minTop, maxBottom, ignoredLabels, candidates)

        val chosen = candidates
            .sortedBy { pair ->
                val r = Rect()
                pair.first.getBoundsInScreen(r)
                r.top
            }
            .firstOrNull()
            ?: return null

        val node = chosen.first
        val label = chosen.second
        var clickable: AccessibilityNodeInfo? = node
        while (clickable != null && !clickable.isClickable) {
            clickable = clickable.parent
        }
        val clicked = if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            true
        } else {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (rect.width() > 0 && rect.height() > 0) {
                dispatchTapImmediate(rect.centerX().toFloat(), rect.centerY().toFloat())
            } else {
                false
            }
        }
        return if (clicked) label else null
    }

    private fun collectResultCandidates(
        node: AccessibilityNodeInfo?,
        minTop: Int,
        maxBottom: Int,
        ignored: Set<String>,
        out: MutableList<Pair<AccessibilityNodeInfo, String>>
    ) {
        if (node == null || out.size >= 24) return
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val rawLabel = (node.text?.toString()?.trim().orEmpty())
            .ifBlank { node.contentDescription?.toString()?.trim().orEmpty() }
            .replace("\n", " ")
            .trim()
        val normalized = rawLabel.lowercase()

        val inMainArea = rect.top >= minTop && rect.centerY() <= maxBottom &&
            rect.width() > 140 && rect.height() > 36
        val looksLikeTitle = rawLabel.length >= 12 &&
            !node.isEditable &&
            ignored.none { normalized == it || normalized.startsWith("$it ") }

        if (inMainArea && looksLikeTitle) {
            val cleanTitle = rawLabel.take(140)
            out.add(node to cleanTitle)
        }
        for (i in 0 until node.childCount) {
            if (out.size >= 24) break
            collectResultCandidates(node.getChild(i), minTop, maxBottom, ignored, out)
        }
    }

    /**
     * Extracts the clearest primary heading / video title visible on screen.
     */
    fun extractPrimaryTitle(): String? {
        val nodes = readScreenNodes(maxNodes = 48)
        val metrics = resources.displayMetrics
        val minY = (metrics.heightPixels * 0.12f).toInt()
        val maxY = (metrics.heightPixels * 0.72f).toInt()
        val ignored = setOf(
            "search", "home", "shorts", "subscribe", "share", "like", "dislike",
            "بحث", "الرئيسية", "اشتراك", "مشاركة", "إعجاب", "تنزيل", "حفظ", "التعليقات"
        )
        return nodes
            .filter { !it.isEditable && it.centerY in minY..maxY }
            .map { it.text.ifBlank { it.contentDescription }.replace("\n", " ").trim() }
            .filter { candidate ->
                candidate.length >= 10 && ignored.none { candidate.equals(it, ignoreCase = true) }
            }
            .maxByOrNull { it.length.coerceAtMost(120) }
    }

    suspend fun waitForScreenChange(
        previousSignature: String,
        timeoutMs: Long = 1800L
    ): ScreenObservation {
        val deadline = System.currentTimeMillis() + timeoutMs
        var latest = observeScreen()
        while (System.currentTimeMillis() < deadline && latest.signature == previousSignature) {
            delay(250L)
            latest = observeScreen()
        }
        return latest
    }

    fun clickByText(query: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val target = query.trim().lowercase()
        if (target.isEmpty()) return false

        val matched = findNodeRecursive(root) { node ->
            val t = node.text?.toString()?.trim()?.lowercase().orEmpty()
            val d = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
            t == target || d == target || t.contains(target) || d.contains(target)
        } ?: return false

        var clickable: AccessibilityNodeInfo? = matched
        while (clickable != null && !clickable.isClickable) {
            clickable = clickable.parent
        }
        return if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            true
        } else {
            val rect = Rect()
            matched.getBoundsInScreen(rect)
            if (rect.width() > 0 && rect.height() > 0) {
                dispatchTapImmediate(rect.centerX().toFloat(), rect.centerY().toFloat())
            } else {
                false
            }
        }
    }

    fun typeText(text: String, targetHint: String? = null): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findNodeRecursive(root) { node ->
                if (!node.isEditable) return@findNodeRecursive false
                if (targetHint.isNullOrBlank()) return@findNodeRecursive true
                val hint = node.hintText?.toString()?.lowercase().orEmpty()
                val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
                val t = node.text?.toString()?.lowercase().orEmpty()
                val h = targetHint.lowercase()
                hint.contains(h) || desc.contains(h) || t.contains(h)
            }
            ?: findNodeRecursive(root) { it.isEditable }
            ?: return false

        focused.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    suspend fun scrollScreen(direction: String): Boolean {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.toFloat()
        val height = metrics.heightPixels.toFloat()
        val normalized = direction.lowercase()

        val root = rootInActiveWindow
        if (root != null) {
            val scrollable = findNodeRecursive(root) { it.isScrollable }
            if (scrollable != null) {
                val action = when (normalized) {
                    "up", "top", "لأعلى", "فوق" -> AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                    else -> AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                }
                if (scrollable.performAction(action)) return true
            }
        }

        val startX = width * 0.5f
        val startY: Float
        val endY: Float
        when (normalized) {
            "up", "top", "لأعلى", "فوق" -> {
                startY = height * 0.30f
                endY = height * 0.78f
            }
            else -> {
                startY = height * 0.78f
                endY = height * 0.28f
            }
        }
        return performSwipe(startX, startY, startX, endY, 320L)
    }

    private fun dispatchTapImmediate(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    suspend fun performSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 320L
    ): Boolean = suspendCancellableCoroutine { cont ->
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
            .build()

        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(false)
                }
            },
            null
        )
        if (!dispatched && cont.isActive) {
            cont.resume(false)
        }
    }

    fun executeGlobalActionByName(name: String): Boolean {
        val action = when (name.lowercase()) {
            "back", "رجوع" -> GLOBAL_ACTION_BACK
            "home", "الرئيسية" -> GLOBAL_ACTION_HOME
            "recents", "التطبيقات الحديثة" -> GLOBAL_ACTION_RECENTS
            "notifications", "الإشعارات" -> GLOBAL_ACTION_NOTIFICATIONS
            "quick_settings", "الإعدادات السريعة" -> GLOBAL_ACTION_QUICK_SETTINGS
            "power", "قائمة الطاقة" -> GLOBAL_ACTION_POWER_DIALOG
            "screenshot", "لقطة شاشة" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    GLOBAL_ACTION_TAKE_SCREENSHOT
                } else {
                    return false
                }
            }
            else -> return false
        }
        return performGlobalAction(action)
    }

    private fun findNodeRecursive(
        node: AccessibilityNodeInfo?,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (node == null) return null
        if (predicate(node)) return node
        for (i in 0 until node.childCount) {
            val found = findNodeRecursive(node.getChild(i), predicate)
            if (found != null) return found
        }
        return null
    }

    companion object {
        private const val TAG = "NovaAccessibility"

        private val _instance = MutableStateFlow<NovaAccessibilityService?>(null)
        val instance: StateFlow<NovaAccessibilityService?> = _instance.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _currentPackage = MutableStateFlow("")
        val currentPackage: StateFlow<String> = _currentPackage.asStateFlow()
    }
}
