package com.example.ai

import com.example.controller.NovaToolType
import com.example.controller.PermissionRequirement
import com.example.controller.RiskLevel
import com.example.controller.ToolCall
import com.example.controller.ToolExecutionPlan

/**
 * Placeholder AI planner used while Firebase AI Logic is disabled/declined.
 *
 * Clearly labeled as a non-cloud local planner (cloud Gemini reasoning requires Firebase),
 * yet decomposes complex multi-step Arabic and English commands ("ثم", "وبعدها", "then",
 * "and") into genuine sequential Observe -> Think -> Act -> Verify ToolCalls.
 */
class OfflineCommandPlannerRepository : AiRepository {

    override val activeProvider: AiProviderDescriptor = AiProviderDescriptor(
        id = "offline_planner",
        nameAr = "وكيل الأوامر المحلي (تجريبي)",
        nameEn = "Offline Agent Planner (Placeholder)",
        isAvailable = true,
        requiresFirebase = false,
        statusNoteAr = "يعمل محلياً بتقسيم المهام المتعددة وحلقة تحقق — يتطلب Gemini السحابي تفعيل Firebase AI Logic.",
        statusNoteEn = "Runs locally with multi-step planning and verification — Cloud Gemini requires Firebase AI Logic."
    )

    override val availableProviders: List<AiProviderDescriptor> = listOf(
        activeProvider,
        AiProviderDescriptor(
            id = "firebase_gemini",
            nameAr = "Gemini (عبر Firebase AI Logic)",
            nameEn = "Gemini (Firebase AI Logic)",
            isAvailable = false,
            requiresFirebase = true,
            statusNoteAr = "غير مفعل لأن إعداد Firebase تم رفضه. يمكنك تفعيله لاحقاً لربط Gemini مباشرة دون مفتاح API.",
            statusNoteEn = "Not connected because Firebase setup was declined. Enable Firebase later to connect Gemini without an API key."
        )
    )

    override suspend fun planCommand(
        userCommand: String,
        currentForegroundPackage: String,
        visibleScreenText: String,
        languageCode: String
    ): ToolExecutionPlan {
        val raw = userCommand.trim()
        val clauses = splitCompoundClauses(raw)
        val steps = mutableListOf<ToolCall>()

        clauses.forEachIndexed { idx, clause ->
            val parsed = parseSingleClause(clause, languageCode, isFollowUp = idx > 0)
            steps.addAll(parsed)
        }

        val noticeAr = "تنبيه AI: هذه الخطة أنشأها وكيل الأوامر المحلي التجريبي (يتطلب فهم Gemini الحر تفعيل Firebase). خطوات التحكم بالهاتف وقراءة الشاشة وحفظ الذاكرة حقيقية وتُنفذ فعلياً."
        val noticeEn = "AI Notice: Planned by the Offline Placeholder Agent (Cloud Gemini requires Firebase). All phone control, screen reading, and memory saving steps execute genuinely on your device."

        if (steps.isEmpty()) {
            steps.add(
                ToolCall(
                    tool = NovaToolType.SEARCH_WEB,
                    titleAr = "البحث في الويب عن: $raw",
                    titleEn = "Search web for: $raw",
                    params = mapOf("query" to raw),
                    verifyScreenChange = true
                )
            )
            return ToolExecutionPlan(
                originalCommand = raw,
                summaryAr = "لم أجد أداة نظام مطابقة مباشرة؛ جهزت بحثاً في الويب كبديل آمن.",
                summaryEn = "No direct local tool matched; prepared a safe web search.",
                steps = steps,
                providerName = activeProvider.nameAr,
                isPlaceholderAi = true,
                noticeAr = noticeAr,
                noticeEn = noticeEn
            )
        }

        val summaryAr = if (steps.size > 1) {
            "قسّمت المهمة إلى ${steps.size} خطوات متتابعة بحلقة (ملاحظة ← تحليل ← تنفيذ ← تحقق)."
        } else {
            "سأنفذ خطوة \"${steps.first().titleAr}\" وأتحقق من النتيجة."
        }
        val summaryEn = if (steps.size > 1) {
            "Decomposed into ${steps.size} sequential steps using Observe → Think → Act → Verify."
        } else {
            "Executing \"${steps.first().titleEn}\" with verification."
        }

        return ToolExecutionPlan(
            originalCommand = raw,
            summaryAr = summaryAr,
            summaryEn = summaryEn,
            steps = steps,
            providerName = activeProvider.nameAr,
            isPlaceholderAi = true,
            noticeAr = noticeAr,
            noticeEn = noticeEn
        )
    }

    internal fun splitCompoundClauses(command: String): List<String> {
        val separatorRegex = Regex(
            "(?:\\s+ثم\\s+|\\s+وبعدها\\s+|\\s+وبعدين\\s+|\\s+بعدين\\s+|\\s+بعد ذلك\\s+|\\s+وبعد ذلك\\s+|\\s+then\\s+|\\s+after that\\s+|\\s+and then\\s+|\\s*;\\s*)",
            RegexOption.IGNORE_CASE
        )
        val normalizedDigits = normalizeDigits(command)
        val normalized = normalizedDigits
            .replace(Regex("\\s+واحفظ\\s+"), " ثم احفظ ")
            .replace(Regex("\\s+وانسخ\\s+"), " ثم انسخ ")
            .replace(Regex("\\s+وشارك\\s+"), " ثم شارك ")
            .replace(Regex("\\s+وارسل\\s+"), " ثم ارسل ")
            .replace(Regex("\\s+وأرسل\\s+"), " ثم أرسل ")
            .replace(Regex("\\s+واقرأ\\s+"), " ثم اقرأ ")
            .replace(Regex("\\s+وإقرأ\\s+"), " ثم اقرأ ")
            .replace(Regex("\\s+ومرر\\s+"), " ثم مرر ")
            .replace(Regex("\\s+وافتح\\s+"), " ثم افتح ")
            .replace(Regex("\\s+وارفع\\s+"), " ثم ارفع ")
            .replace(Regex("\\s+وخفف\\s+"), " ثم خفف ")
            .replace(Regex("\\s+واضغط\\s+"), " ثم اضغط ")
            .replace(Regex("\\s+and save\\s+", RegexOption.IGNORE_CASE), " then save ")
            .replace(Regex("\\s+and copy\\s+", RegexOption.IGNORE_CASE), " then copy ")
            .replace(Regex("\\s+and share\\s+", RegexOption.IGNORE_CASE), " then share ")
            .replace(Regex("\\s+and open first\\s+", RegexOption.IGNORE_CASE), " then open first ")

        return normalized.split(separatorRegex)
            .map { it.trim().trimStart('و').trim().takeIf { c -> c.isNotEmpty() } ?: "" }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf(normalizedDigits.trim()) }
    }

    private fun normalizeDigits(input: String): String {
        val arabicIndic = "٠١٢٣٤٥٦٧٨٩"
        val persian = "۰۱۲۳۴۵۶۷۸۹"
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val ai = arabicIndic.indexOf(ch)
            val pi = persian.indexOf(ch)
            when {
                ai >= 0 -> sb.append('0' + ai)
                pi >= 0 -> sb.append('0' + pi)
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseSingleClause(clause: String, languageCode: String, isFollowUp: Boolean): List<ToolCall> {
        val raw = clause.trim()
        val lower = raw.lowercase()
        val out = mutableListOf<ToolCall>()

        // A. YouTube + Search (e.g., "افتح يوتيوب وابحث عن أفضل ألعاب Android")
        if ((lower.contains("youtube") || lower.contains("يوتيوب")) &&
            (lower.contains("ابحث") || lower.contains("بحث") || lower.contains("search") || lower.contains("find"))
        ) {
            val query = extractAfterKeywords(
                raw,
                listOf("ابحث عن", "بحث عن", "ابحث", "search for", "search", "find")
            ).ifBlank { "أحدث أخبار التكنولوجيا" }

            out.add(
                ToolCall(
                    tool = NovaToolType.SEARCH_YOUTUBE,
                    titleAr = "فتح YouTube والبحث عن: $query",
                    titleEn = "Open YouTube and search: $query",
                    params = mapOf("query" to query),
                    verifyScreenChange = true
                )
            )
            return out
        }

        // B. Open first video / result
        if (lower.contains("أول فيديو") || lower.contains("اول فيديو") ||
            lower.contains("أول نتيجة") || lower.contains("اول نتيجة") ||
            lower.contains("first video") || lower.contains("first result")
        ) {
            if (isFollowUp) {
                out.add(
                    ToolCall(
                        tool = NovaToolType.WAIT,
                        titleAr = "انتظار تحميل نتائج البحث",
                        titleEn = "Wait for search results to load",
                        params = mapOf("ms" to "1500")
                    )
                )
            }
            out.add(
                ToolCall(
                    tool = NovaToolType.OPEN_FIRST_RESULT,
                    titleAr = "قراءة النتائج وفتح أول فيديو/نتيجة",
                    titleEn = "Inspect results and open the first video/item",
                    requiredPermission = PermissionRequirement.ACCESSIBILITY,
                    maxRetries = 2,
                    retryScrollIfMissing = true,
                    verifyScreenChange = true
                )
            )
            return out
        }

        // C. Save title / name into persistent Room Memory
        if (lower.contains("احفظ") || lower.contains("حفظ اسمه") || lower.contains("حفظ العنوان") ||
            lower.contains("سجل اسمه") || lower.contains("save its name") || lower.contains("save title") ||
            lower.contains("save name") || lower == "save"
        ) {
            if (isFollowUp) {
                out.add(
                    ToolCall(
                        tool = NovaToolType.WAIT,
                        titleAr = "انتظار استقرار الشاشة لقراءة العنوان",
                        titleEn = "Wait for title to render",
                        params = mapOf("ms" to "1100")
                    )
                )
            }
            out.add(
                ToolCall(
                    tool = NovaToolType.SAVE_SCREEN_TITLE,
                    titleAr = "استخراج وحفظ العنوان في ذاكرة NOVA",
                    titleEn = "Extract and save title to NOVA memory",
                    maxRetries = 1
                )
            )
            return out
        }

        // D. Recall Memory
        if (lower.contains("ماذا حفظت") || lower.contains("المحفوظات") || lower.contains("الذاكرة") ||
            lower.contains("what did you save") || lower.contains("recall memory") || lower.contains("saved items")
        ) {
            out.add(
                ToolCall(
                    tool = NovaToolType.RECALL_MEMORY,
                    titleAr = "استرجاع العناصر المحفوظة من ذاكرة NOVA",
                    titleEn = "Recall saved items from NOVA memory"
                )
            )
            return out
        }

        // D2. Copy to clipboard (supports context reference "انسخ اسمه")
        if (lower.startsWith("انسخ") || lower.startsWith("نسخ") || lower.startsWith("copy")) {
            val explicit = extractAfterKeywords(raw, listOf("انسخ النص", "انسخ", "نسخ", "copy text", "copy"))
            val text = if (explicit.isBlank() || explicit in listOf("اسمه", "العنوان", "الاسم", "it", "its name", "title", "name")) {
                "{{last_opened_title}}"
            } else {
                explicit
            }
            out.add(
                ToolCall(
                    tool = NovaToolType.COPY_TEXT,
                    titleAr = "نسخ إلى الحافظة",
                    titleEn = "Copy to clipboard",
                    params = mapOf("text" to text)
                )
            )
            return out
        }

        // D3. Share text (sensitive confirmation gate)
        if (lower.startsWith("شارك") || lower.startsWith("share")) {
            val explicit = extractAfterKeywords(raw, listOf("شارك", "share"))
            val text = if (explicit.isBlank() || explicit in listOf("اسمه", "العنوان", "الاسم", "it", "its name", "title", "name")) {
                "{{last_opened_title}}"
            } else {
                explicit
            }
            out.add(
                ToolCall(
                    tool = NovaToolType.SHARE_TEXT,
                    titleAr = "مشاركة النص أو العنوان",
                    titleEn = "Share text or title",
                    params = mapOf("text" to text),
                    riskLevel = RiskLevel.SENSITIVE,
                    confirmationPromptAr = "هل تريد فتح قائمة المشاركة بهذا النص؟\n\"$text\"",
                    confirmationPromptEn = "Open Share sheet with this text?\n\"$text\""
                )
            )
            return out
        }

        // D4. Open website / URL
        val urlMatch = Regex("(https?://\\S+|\\b[a-zA-Z0-9-]+\\.(?:com|org|net|io|ai|app|dev|edu)\\S*)").find(raw)
        if (urlMatch != null && (lower.contains("افتح") || lower.contains("موقع") || lower.contains("open") || lower.contains("http"))) {
            val url = urlMatch.value
            out.add(
                ToolCall(
                    tool = NovaToolType.OPEN_URL,
                    titleAr = "فتح الموقع: $url",
                    titleEn = "Open website: $url",
                    params = mapOf("url" to url),
                    verifyScreenChange = true
                )
            )
            return out
        }

        // E. Web / Google Search
        if ((lower.contains("google") || lower.contains("جوجل") || lower.contains("الويب") || lower.contains("متصفح") || lower.contains("browser")) &&
            (lower.contains("ابحث") || lower.contains("search"))
        ) {
            val query = extractAfterKeywords(raw, listOf("ابحث عن", "search for", "search", "عن")).ifBlank { raw }
            out.add(
                ToolCall(
                    tool = NovaToolType.SEARCH_WEB,
                    titleAr = "البحث في الويب عن: $query",
                    titleEn = "Search web for: $query",
                    params = mapOf("query" to query),
                    verifyScreenChange = true
                )
            )
            return out
        }

        // F. Do Not Disturb
        if (lower.contains("عدم الإزعاج") || lower.contains("عدم الازعاج") ||
            lower.contains("dnd") || lower.contains("do not disturb")
        ) {
            val disable = lower.contains("ايقاف") || lower.contains("إيقاف") ||
                lower.contains("اطفئ") || lower.contains("أطفئ") ||
                lower.contains("عطل") || lower.contains("عطّل") ||
                lower.contains("off") || lower.contains("disable")
            val enable = !disable
            out.add(
                ToolCall(
                    tool = NovaToolType.SET_DND,
                    titleAr = if (enable) "تفعيل وضع عدم الإزعاج" else "إيقاف وضع عدم الإزعاج",
                    titleEn = if (enable) "Enable Do Not Disturb" else "Disable Do Not Disturb",
                    params = mapOf("enabled" to enable.toString()),
                    requiredPermission = PermissionRequirement.NOTIFICATION_POLICY,
                    riskLevel = RiskLevel.SENSITIVE,
                    confirmationPromptAr = if (enable) "هل تريد فعلاً تفعيل وضع عدم الإزعاج وكتم الإشعارات؟" else "هل تريد إيقاف وضع عدم الإزعاج؟",
                    confirmationPromptEn = if (enable) "Enable Do Not Disturb and silence notifications?" else "Disable Do Not Disturb?"
                )
            )
            return out
        }

        // G. Screen Brightness
        if (lower.contains("سطوع") || lower.contains("brightness") || lower.contains("الاضاءة") || lower.contains("الإضاءة")) {
            val percent = Regex("(\\d{1,3})").find(raw)?.groupValues?.get(1)?.toIntOrNull()
                ?: when {
                    lower.contains("ارفع") || lower.contains("زد") || lower.contains("up") || lower.contains("max") -> 85
                    lower.contains("اخفض") || lower.contains("قلل") || lower.contains("خفض") || lower.contains("down") || lower.contains("low") -> 25
                    else -> 70
                }
            out.add(
                ToolCall(
                    tool = NovaToolType.SET_BRIGHTNESS,
                    titleAr = "ضبط سطوع الشاشة إلى ${percent.coerceIn(5, 100)}%",
                    titleEn = "Set brightness to ${percent.coerceIn(5, 100)}%",
                    params = mapOf("level" to percent.coerceIn(5, 100).toString()),
                    requiredPermission = PermissionRequirement.WRITE_SETTINGS
                )
            )
            return out
        }

        // H. Volume Control
        if (lower.contains("صوت") || lower.contains("volume") || lower.contains("الرنين") || lower.contains("الميديا")) {
            val stream = when {
                lower.contains("رنين") || lower.contains("ring") -> "ring"
                lower.contains("منبه") || lower.contains("alarm") -> "alarm"
                lower.contains("اشعار") || lower.contains("إشعار") || lower.contains("notif") -> "notification"
                else -> "media"
            }
            val percent = Regex("(\\d{1,3})").find(raw)?.groupValues?.get(1)?.toIntOrNull()
                ?: when {
                    lower.contains("اكتم") || lower.contains("mute") -> 0
                    lower.contains("ارفع") || lower.contains("up") || lower.contains("max") -> 85
                    lower.contains("اخفض") || lower.contains("خفض") || lower.contains("down") -> 25
                    else -> 60
                }
            out.add(
                ToolCall(
                    tool = NovaToolType.SET_VOLUME,
                    titleAr = "ضبط مستوى الصوت ($stream) إلى ${percent.coerceIn(0, 100)}%",
                    titleEn = "Set $stream volume to ${percent.coerceIn(0, 100)}%",
                    params = mapOf("stream" to stream, "level" to percent.coerceIn(0, 100).toString())
                )
            )
            return out
        }

        // I. Settings sections (handles "افتح الإعدادات ثم قسم الشاشة")
        if (lower.contains("إعدادات") || lower.contains("اعدادات") || lower.contains("settings") ||
            lower.startsWith("قسم ")
        ) {
            val section = when {
                lower.contains("شاشة") || lower.contains("display") || lower.contains("screen") -> "display"
                lower.contains("واي فاي") || lower.contains("wifi") || lower.contains("wi-fi") -> "wifi"
                lower.contains("بلوتوث") || lower.contains("bluetooth") -> "bluetooth"
                lower.contains("صوت") || lower.contains("sound") || lower.contains("audio") -> "sound"
                lower.contains("بطارية") || lower.contains("battery") -> "battery"
                lower.contains("تطبيقات") || lower.contains("apps") -> "apps"
                lower.contains("وصول") || lower.contains("accessibility") -> "accessibility"
                lower.contains("موقع") || lower.contains("location") -> "location"
                else -> "general"
            }
            out.add(
                ToolCall(
                    tool = NovaToolType.OPEN_SETTINGS,
                    titleAr = "فتح قسم الإعدادات ($section)",
                    titleEn = "Open Settings ($section)",
                    params = mapOf("section" to section),
                    verifyScreenChange = true
                )
            )
            return out
        }

        // J. Compose message (sensitive confirmation gate!)
        if (lower.contains("رسالة") || lower.contains("راسل") || lower.contains("message") || lower.contains("sms")) {
            val body = extractAfterKeywords(raw, listOf("محتواها", "نصها", "قل له", "تقول", "saying", "that"))
                .ifBlank {
                    if (isFollowUp) "{{last_opened_title}}"
                    else if (languageCode == "ar") "مرحباً! كيف حالك؟"
                    else "Hello! How are you?"
                }
            out.add(
                ToolCall(
                    tool = NovaToolType.COMPOSE_MESSAGE,
                    titleAr = "تجهيز مسودة رسالة للمراجعة والإرسال",
                    titleEn = "Draft message for review before sending",
                    params = mapOf("recipient" to "", "message" to body),
                    riskLevel = RiskLevel.SENSITIVE,
                    confirmationPromptAr = "هل توافق على فتح تطبيق الرسائل بهذه المسودة لتختار المستلم وترسلها بنفسك؟\n\"$body\"",
                    confirmationPromptEn = "Open Messages with this draft so you can choose the recipient and send?\n\"$body\""
                )
            )
            return out
        }

        // K. Read screen
        if (lower.contains("اقرأ") || lower.contains("اقرا") || lower.contains("read screen") || lower.contains("inspect")) {
            out.add(
                ToolCall(
                    tool = NovaToolType.READ_SCREEN,
                    titleAr = "قراءة عناصر الشاشة الحالية",
                    titleEn = "Read current screen contents",
                    requiredPermission = PermissionRequirement.ACCESSIBILITY
                )
            )
            return out
        }

        // L. Scroll
        if (lower.contains("مرر") || lower.contains("انزل") || lower.contains("اصعد") || lower.contains("scroll") || lower.contains("swipe")) {
            val isUp = lower.contains("أعلى") || lower.contains("اعلى") || lower.contains("فوق") || lower.contains("اصعد") || lower.contains("up")
            out.add(
                ToolCall(
                    tool = NovaToolType.SCROLL,
                    titleAr = if (isUp) "تمرير الشاشة لأعلى" else "تمرير الشاشة لأسفل",
                    titleEn = if (isUp) "Scroll screen up" else "Scroll screen down",
                    params = mapOf("direction" to if (isUp) "up" else "down"),
                    requiredPermission = PermissionRequirement.ACCESSIBILITY,
                    verifyScreenChange = true
                )
            )
            return out
        }

        // M. Global navigation
        when {
            lower in listOf("رجوع", "ارجع", "back", "go back") -> {
                out.add(
                    ToolCall(
                        tool = NovaToolType.GLOBAL_ACTION,
                        titleAr = "تنفيذ زر الرجوع",
                        titleEn = "Press Back",
                        params = mapOf("action" to "back"),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY,
                        verifyScreenChange = true
                    )
                )
                return out
            }
            lower.contains("الرئيسية") || lower.contains("home screen") || lower == "home" -> {
                out.add(
                    ToolCall(
                        tool = NovaToolType.GLOBAL_ACTION,
                        titleAr = "الانتقال إلى الشاشة الرئيسية",
                        titleEn = "Go to Home screen",
                        params = mapOf("action" to "home"),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY,
                        verifyScreenChange = true
                    )
                )
                return out
            }
            lower.contains("لقطة شاشة") || lower.contains("سكرين شوت") || lower.contains("screenshot") -> {
                out.add(
                    ToolCall(
                        tool = NovaToolType.GLOBAL_ACTION,
                        titleAr = "التقاط لقطة شاشة",
                        titleEn = "Take Screenshot",
                        params = mapOf("action" to "screenshot"),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY
                    )
                )
                return out
            }
            lower.contains("الإشعارات") || lower.contains("الاشعارات") || lower.contains("notifications") -> {
                out.add(
                    ToolCall(
                        tool = NovaToolType.GLOBAL_ACTION,
                        titleAr = "فتح لوحة الإشعارات",
                        titleEn = "Open Notifications panel",
                        params = mapOf("action" to "notifications"),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY,
                        verifyScreenChange = true
                    )
                )
                return out
            }
            lower.contains("الإعدادات السريعة") || lower.contains("quick settings") -> {
                out.add(
                    ToolCall(
                        tool = NovaToolType.GLOBAL_ACTION,
                        titleAr = "فتح الإعدادات السريعة",
                        titleEn = "Open Quick Settings",
                        params = mapOf("action" to "quick_settings"),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY,
                        verifyScreenChange = true
                    )
                )
                return out
            }
            lower.contains("التطبيقات الحديثة") || lower.contains("recent apps") || lower == "recents" -> {
                out.add(
                    ToolCall(
                        tool = NovaToolType.GLOBAL_ACTION,
                        titleAr = "عرض التطبيقات الحديثة",
                        titleEn = "Open Recent Apps",
                        params = mapOf("action" to "recents"),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY,
                        verifyScreenChange = true
                    )
                )
                return out
            }
        }

        // N. Click text
        if (lower.startsWith("اضغط على ") || lower.startsWith("انقر على ") || lower.startsWith("اضغط ") ||
            lower.startsWith("click ") || lower.startsWith("tap ")
        ) {
            val target = extractAfterKeywords(raw, listOf("اضغط على", "انقر على", "اضغط", "click on", "click", "tap on", "tap"))
            if (target.isNotBlank()) {
                val sensitiveKeywords = listOf("حذف", "مسح", "إرسال", "ارسال", "شراء", "دفع", "إلغاء تثبيت", "delete", "send", "buy", "pay", "uninstall", "reset")
                val isSensitive = sensitiveKeywords.any { target.lowercase().contains(it) }
                out.add(
                    ToolCall(
                        tool = NovaToolType.CLICK_TEXT,
                        titleAr = "النقر على العنصر: $target",
                        titleEn = "Click element: $target",
                        params = mapOf("target" to target),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY,
                        riskLevel = if (isSensitive) RiskLevel.IRREVERSIBLE else RiskLevel.SAFE,
                        confirmationPromptAr = if (isSensitive) "تحذير: النقر على \"$target\" قد ينفذ عملية حساسة. هل تريد المتابعة؟" else null,
                        confirmationPromptEn = if (isSensitive) "Warning: tapping \"$target\" may trigger a sensitive action. Continue?" else null,
                        maxRetries = 2,
                        retryScrollIfMissing = true,
                        verifyScreenChange = true
                    )
                )
                return out
            }
        }

        // O. Type text
        if (lower.startsWith("اكتب ") || lower.startsWith("type ")) {
            val text = extractAfterKeywords(raw, listOf("اكتب", "type"))
            if (text.isNotBlank()) {
                out.add(
                    ToolCall(
                        tool = NovaToolType.TYPE_TEXT,
                        titleAr = "كتابة النص في الحقل النشط",
                        titleEn = "Type text into active field",
                        params = mapOf("text" to text),
                        requiredPermission = PermissionRequirement.ACCESSIBILITY,
                        maxRetries = 1
                    )
                )
                return out
            }
        }

        // P. Open App
        if (lower.startsWith("افتح ") || lower.startsWith("شغل ") || lower.startsWith("شغّل ") ||
            lower.startsWith("open ") || lower.startsWith("launch ")
        ) {
            val appName = extractAfterKeywords(raw, listOf("افتح تطبيق", "افتح لعبة", "افتح", "شغل", "شغّل", "open", "launch"))
            if (appName.isNotBlank()) {
                out.add(
                    ToolCall(
                        tool = NovaToolType.OPEN_APP,
                        titleAr = "فتح تطبيق $appName",
                        titleEn = "Open $appName",
                        params = mapOf("app" to appName),
                        verifyScreenChange = true
                    )
                )
                return out
            }
        }

        // Q. Play Store search
        if (lower.contains("متجر") || lower.contains("play store")) {
            val q = extractAfterKeywords(raw, listOf("ابحث عن", "عن", "search", "for")).ifBlank { raw }
            out.add(
                ToolCall(
                    tool = NovaToolType.SEARCH_PLAY_STORE,
                    titleAr = "البحث في المتجر عن: $q",
                    titleEn = "Search Play Store for: $q",
                    params = mapOf("query" to q),
                    verifyScreenChange = true
                )
            )
            return out
        }

        // R. Verify screen
        if (lower.startsWith("تأكد") || lower.startsWith("تحقق") || lower.startsWith("verify")) {
            val expect = extractAfterKeywords(raw, listOf("تأكد من", "تحقق من", "تأكد أن", "تحقق أن", "verify"))
            out.add(
                ToolCall(
                    tool = NovaToolType.VERIFY_SCREEN,
                    titleAr = "التحقق من ظهور: ${expect.ifBlank { "الحالة الحالية" }}",
                    titleEn = "Verify screen shows: ${expect.ifBlank { "current state" }}",
                    params = mapOf("expect" to expect),
                    requiredPermission = PermissionRequirement.ACCESSIBILITY,
                    maxRetries = 1
                )
            )
            return out
        }

        return out
    }

    private fun extractAfterKeywords(input: String, keywords: List<String>): String {
        val lower = input.lowercase()
        for (kw in keywords) {
            val idx = lower.indexOf(kw.lowercase())
            if (idx >= 0) {
                return input.substring(idx + kw.length)
                    .trim()
                    .trimStart(':', '،', ',', '-')
                    .trim()
            }
        }
        return ""
    }
}
