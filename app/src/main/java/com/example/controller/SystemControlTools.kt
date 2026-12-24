package com.example.controller

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlin.math.roundToInt

/**
 * Safe, official Android system tool runner.
 * Never bypasses OS permissions or claims to do actions disallowed by Android.
 */
class SystemControlTools(private val context: Context) {

    private val appAliases: Map<String, List<String>> = mapOf(
        "youtube" to listOf("com.google.android.youtube"),
        "يوتيوب" to listOf("com.google.android.youtube"),
        "free fire" to listOf("com.dts.freefireth", "com.dts.freefiremax"),
        "freefire" to listOf("com.dts.freefireth", "com.dts.freefiremax"),
        "فري فاير" to listOf("com.dts.freefireth", "com.dts.freefiremax"),
        "whatsapp" to listOf("com.whatsapp", "com.whatsapp.w4b"),
        "واتساب" to listOf("com.whatsapp", "com.whatsapp.w4b"),
        "واتس" to listOf("com.whatsapp", "com.whatsapp.w4b"),
        "telegram" to listOf("org.telegram.messenger"),
        "تيليجرام" to listOf("org.telegram.messenger"),
        "تلجرام" to listOf("org.telegram.messenger"),
        "chrome" to listOf("com.android.chrome"),
        "كروم" to listOf("com.android.chrome"),
        "instagram" to listOf("com.instagram.android"),
        "انستجرام" to listOf("com.instagram.android"),
        "انستقرام" to listOf("com.instagram.android"),
        "tiktok" to listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        "تيك توك" to listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        "maps" to listOf("com.google.android.apps.maps"),
        "خرائط" to listOf("com.google.android.apps.maps"),
        "الخرائط" to listOf("com.google.android.apps.maps"),
        "spotify" to listOf("com.spotify.music"),
        "سبوتيفاي" to listOf("com.spotify.music"),
        "gmail" to listOf("com.google.android.gm"),
        "جيميل" to listOf("com.google.android.gm"),
        "play store" to listOf("com.android.vending"),
        "المتجر" to listOf("com.android.vending"),
        "camera" to listOf("com.android.camera", "com.google.android.GoogleCamera"),
        "الكاميرا" to listOf("com.android.camera", "com.google.android.GoogleCamera"),
        "settings" to listOf("com.android.settings"),
        "الاعدادات" to listOf("com.android.settings"),
        "الإعدادات" to listOf("com.android.settings")
    )

    fun listLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolveInfos
            .map {
                InstalledAppInfo(
                    label = it.loadLabel(pm).toString(),
                    packageName = it.activityInfo.packageName
                )
            }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun openApp(appQuery: String): ToolResult {
        val cleaned = appQuery.trim().lowercase()
        val pm = context.packageManager

        // Special case: Settings
        if (cleaned in listOf("settings", "الاعدادات", "الإعدادات", "اعدادات")) {
            return openSettingsSection("general")
        }

        // 1. Direct alias package lookup
        val aliasPackages = appAliases.entries
            .firstOrNull { (key, _) -> cleaned == key || cleaned.contains(key) }
            ?.value.orEmpty()

        for (pkg in aliasPackages) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return ToolResult(
                    success = true,
                    messageAr = "تم فتح $appQuery بنجاح.",
                    messageEn = "Opened $appQuery.",
                    detail = pkg
                )
            }
        }

        // 2. Match among installed launchable apps by label or package name
        val installed = listLaunchableApps()
        val match = installed.firstOrNull {
            it.label.lowercase() == cleaned || it.packageName.lowercase() == cleaned
        } ?: installed.firstOrNull {
            it.label.lowercase().contains(cleaned) || it.packageName.lowercase().contains(cleaned)
        }

        if (match != null) {
            val launch = pm.getLaunchIntentForPackage(match.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return ToolResult(
                    success = true,
                    messageAr = "تم فتح تطبيق ${match.label}.",
                    messageEn = "Opened ${match.label}.",
                    detail = match.packageName
                )
            }
        }

        return ToolResult(
            success = false,
            messageAr = "التطبيق \"$appQuery\" غير مثبت على هذا الجهاز أو غير متاح للفتح.",
            messageEn = "App \"$appQuery\" is not installed or cannot be launched."
        )
    }

    fun searchYouTube(query: String): ToolResult {
        return try {
            val ytIntent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (ytIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(ytIntent)
                ToolResult(
                    success = true,
                    messageAr = "تم فتح YouTube والبحث عن: \"$query\".",
                    messageEn = "Searching YouTube for \"$query\"."
                )
            } else {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(webIntent)
                ToolResult(
                    success = true,
                    messageAr = "تطبيق YouTube غير متاح، تم فتح نتائج البحث عبر المتصفح لـ \"$query\".",
                    messageEn = "YouTube app unavailable; opened web search for \"$query\"."
                )
            }
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر البحث في YouTube: ${e.localizedMessage}",
                messageEn = "Failed to search YouTube: ${e.localizedMessage}"
            )
        }
    }

    fun searchWeb(query: String): ToolResult {
        return try {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            ToolResult(
                success = true,
                messageAr = "تم فتح البحث في الويب عن: \"$query\".",
                messageEn = "Opened web search for \"$query\"."
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر فتح المتصفح: ${e.localizedMessage}",
                messageEn = "Failed to open browser: ${e.localizedMessage}"
            )
        }
    }

    fun searchPlayStore(query: String): ToolResult {
        return try {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://search?q=${Uri.encode(query)}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/search?q=${Uri.encode(query)}")
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                )
            }
            ToolResult(
                success = true,
                messageAr = "تم فتح البحث في المتجر عن: \"$query\".",
                messageEn = "Opened Play Store search for \"$query\"."
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر فتح المتجر: ${e.localizedMessage}",
                messageEn = "Failed to open Play Store: ${e.localizedMessage}"
            )
        }
    }

    fun openSettingsSection(section: String): ToolResult {
        val action = when (section.trim().lowercase()) {
            "display", "screen", "brightness", "الشاشة", "شاشة", "السطوع" -> Settings.ACTION_DISPLAY_SETTINGS
            "wifi", "wi-fi", "الواي فاي", "واي فاي", "انترنت" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth", "البلوتوث", "بلوتوث" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "sound", "audio", "volume", "الصوت", "صوت" -> Settings.ACTION_SOUND_SETTINGS
            "battery", "البطارية", "بطارية" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "apps", "applications", "التطبيقات", "تطبيقات" -> Settings.ACTION_APPLICATION_SETTINGS
            "accessibility", "الوصول", "إمكانية الوصول" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "dnd", "zen", "عدم الإزعاج" -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            "location", "الموقع", "موقع" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "date", "time", "التاريخ", "الوقت" -> Settings.ACTION_DATE_SETTINGS
            "overlay", "bubble", "الفقاعة" -> Settings.ACTION_MANAGE_OVERLAY_PERMISSION
            "write_settings", "السطوع" -> Settings.ACTION_MANAGE_WRITE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return try {
            val intent = Intent(action).apply {
                if (action == Settings.ACTION_MANAGE_OVERLAY_PERMISSION || action == Settings.ACTION_MANAGE_WRITE_SETTINGS) {
                    data = Uri.parse("package:${context.packageName}")
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolResult(
                success = true,
                messageAr = "تم فتح قسم الإعدادات المطلوب ($section).",
                messageEn = "Opened settings section ($section).",
                detail = action
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر فتح قسم الإعدادات: ${e.localizedMessage}",
                messageEn = "Failed to open settings: ${e.localizedMessage}"
            )
        }
    }

    fun setBrightness(percent: Int): ToolResult {
        val clamped = percent.coerceIn(5, 100)
        if (!Settings.System.canWrite(context)) {
            return ToolResult(
                success = false,
                messageAr = "يلزم منح صلاحية \"تعديل إعدادات النظام\" لضبط سطوع الشاشة إلى $clamped%.",
                messageEn = "Grant 'Modify System Settings' permission to set brightness to $clamped%.",
                missingPermission = PermissionRequirement.WRITE_SETTINGS
            )
        }
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val systemValue = ((clamped / 100f) * 255f).roundToInt().coerceIn(10, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                systemValue
            )
            ToolResult(
                success = true,
                messageAr = "تم ضبط سطوع الشاشة إلى $clamped%.",
                messageEn = "Screen brightness set to $clamped%.",
                detail = "brightness=$systemValue/255"
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر تعديل السطوع: ${e.localizedMessage}",
                messageEn = "Failed to set brightness: ${e.localizedMessage}"
            )
        }
    }

    fun getCurrentBrightnessPercent(): Int {
        return try {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            ((raw / 255f) * 100f).roundToInt().coerceIn(0, 100)
        } catch (_: Exception) {
            50
        }
    }

    fun setDoNotDisturb(enable: Boolean): ToolResult {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            return ToolResult(
                success = false,
                messageAr = "يلزم منح صلاحية الوصول إلى وضع \"عدم الإزعاج\" لتفعيله أو إيقافه.",
                messageEn = "Grant Do Not Disturb access permission to toggle it.",
                missingPermission = PermissionRequirement.NOTIFICATION_POLICY
            )
        }
        return try {
            val filter = if (enable) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(filter)
            val ar = if (enable) "تم تفعيل وضع عدم الإزعاج." else "تم إيقاف وضع عدم الإزعاج."
            val en = if (enable) "Do Not Disturb enabled." else "Do Not Disturb disabled."
            ToolResult(success = true, messageAr = ar, messageEn = en)
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر تغيير وضع عدم الإزعاج: ${e.localizedMessage}",
                messageEn = "Failed to change DND: ${e.localizedMessage}"
            )
        }
    }

    fun isDoNotDisturbActive(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun setVolume(streamName: String, percent: Int): ToolResult {
        val clamped = percent.coerceIn(0, 100)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val streamType = when (streamName.lowercase()) {
            "ring", "رنّة", "الرنين", "رنين" -> AudioManager.STREAM_RING
            "alarm", "منبه", "المنبه" -> AudioManager.STREAM_ALARM
            "notification", "إشعارات", "الاشعارات" -> AudioManager.STREAM_NOTIFICATION
            else -> AudioManager.STREAM_MUSIC
        }
        return try {
            val max = audio.getStreamMaxVolume(streamType)
            val target = ((clamped / 100f) * max).roundToInt().coerceIn(0, max)
            audio.setStreamVolume(streamType, target, AudioManager.FLAG_SHOW_UI)
            ToolResult(
                success = true,
                messageAr = "تم ضبط الصوت ($streamName) إلى $clamped%.",
                messageEn = "Set $streamName volume to $clamped%.",
                detail = "$target/$max"
            )
        } catch (e: SecurityException) {
            ToolResult(
                success = false,
                messageAr = "نظام Android يمنع تغيير صوت الرنين حالياً بسبب وضع عدم الإزعاج أو الصلاحيات.",
                messageEn = "Android blocked changing volume due to DND or policy.",
                missingPermission = PermissionRequirement.NOTIFICATION_POLICY
            )
        }
    }

    fun getVolumePercent(streamType: Int): Int {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val current = audio.getStreamVolume(streamType)
        return ((current.toFloat() / max.toFloat()) * 100f).roundToInt()
    }

    fun composeMessage(recipient: String, body: String): ToolResult {
        return try {
            val uri = Uri.parse("smsto:${Uri.encode(recipient.trim())}")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                ToolResult(
                    success = true,
                    messageAr = "تم فتح تطبيق الرسائل بمسودة جاهزة لتراجعها وترسلها بنفسك.",
                    messageEn = "Opened Messages with a ready draft for you to review and send."
                )
            } else {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, body)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "إرسال رسالة عبر")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                ToolResult(
                    success = true,
                    messageAr = "تم فتح نافذة المشاركة بالرسالة الجاهزة لتختار التطبيق المناسب.",
                    messageEn = "Opened share sheet with your drafted message."
                )
            }
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر فتح مسودة الرسالة: ${e.localizedMessage}",
                messageEn = "Failed to compose message: ${e.localizedMessage}"
            )
        }
    }

    fun copyToClipboard(text: String): ToolResult {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return ToolResult(
                success = false,
                messageAr = "لا يوجد نص صالح للنسخ إلى الحافظة.",
                messageEn = "No text available to copy."
            )
        }
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("NOVA AI", clean))
            ToolResult(
                success = true,
                messageAr = "تم نسخ النص إلى الحافظة بنجاح.",
                messageEn = "Copied text to clipboard.",
                detail = clean
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر النسخ إلى الحافظة: ${e.localizedMessage}",
                messageEn = "Failed to copy to clipboard: ${e.localizedMessage}"
            )
        }
    }

    fun shareText(text: String): ToolResult {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return ToolResult(
                success = false,
                messageAr = "لا يوجد نص جاهز للمشاركة.",
                messageEn = "No text ready to share."
            )
        }
        return try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, "مشاركة عبر NOVA")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            ToolResult(
                success = true,
                messageAr = "تم فتح قائمة المشاركة بالنص الجاهز.",
                messageEn = "Opened Share sheet with text.",
                detail = clean
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر فتح قائمة المشاركة: ${e.localizedMessage}",
                messageEn = "Failed to open Share sheet: ${e.localizedMessage}"
            )
        }
    }

    fun openWebsite(rawUrl: String): ToolResult {
        val trimmed = rawUrl.trim().trimEnd('.', '،', ',')
        if (trimmed.isEmpty()) {
            return ToolResult(
                success = false,
                messageAr = "الرابط غير صالح.",
                messageEn = "Invalid URL."
            )
        }
        val normalized = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolResult(
                success = true,
                messageAr = "تم فتح الموقع: $normalized",
                messageEn = "Opened website: $normalized",
                detail = normalized
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                messageAr = "تعذر فتح الموقع: ${e.localizedMessage}",
                messageEn = "Failed to open website: ${e.localizedMessage}"
            )
        }
    }
}
