package com.example.data.device

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.model.AppCategory
import com.example.data.model.InstalledAppInfo
import com.example.data.model.MessagePlatform
import java.io.File

sealed interface DeviceActionResult {
    data class Success(val messageUrdu: String) : DeviceActionResult
    data class Error(val messageUrdu: String) : DeviceActionResult
}

class DeviceControlManager(private val context: Context) {

    fun getLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val myPkg = context.packageName
        return resolveInfos
            .asSequence()
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                InstalledAppInfo(
                    label = label,
                    packageName = pkg,
                    category = categorizeApp(label, pkg)
                )
            }
            .filter { it.packageName != myPkg }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun findMatchingApp(query: String, apps: List<InstalledAppInfo>): InstalledAppInfo? {
        val normalizedQuery = query.trim().lowercase()
        if (normalizedQuery.isBlank()) return null

        val aliasTarget = URDU_APP_ALIASES[normalizedQuery] ?: normalizedQuery

        return apps.firstOrNull {
            it.packageName.equals(aliasTarget, ignoreCase = true) ||
                it.label.equals(aliasTarget, ignoreCase = true)
        } ?: apps.firstOrNull {
            it.label.lowercase().contains(aliasTarget) ||
                aliasTarget.contains(it.label.lowercase()) ||
                it.packageName.lowercase().contains(aliasTarget)
        }
    }

    fun launchApp(packageName: String, label: String): DeviceActionResult {
        if (packageName == "com.android.settings") {
            return openSystemSettings()
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return DeviceActionResult.Error("معذرت، '$label' ایپ اس ڈیوائس پر نہیں کھولی جا سکی۔")

        return try {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            DeviceActionResult.Success("'$label' ایپ کھول دی گئی ہے۔")
        } catch (e: ActivityNotFoundException) {
            DeviceActionResult.Error("'$label' کے لیے مناسب لانچر دستیاب نہیں ہے۔")
        } catch (e: SecurityException) {
            DeviceActionResult.Error("سسٹم نے '$label' کھولنے کی اجازت نہیں دی۔")
        }
    }

    private fun openSystemSettings(): DeviceActionResult {
        return try {
            val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            DeviceActionResult.Success("فون کی سیٹنگز کھول دی گئی ہیں۔")
        } catch (e: Exception) {
            DeviceActionResult.Error("سیٹنگز کھولنے میں مسئلہ پیش آیا۔")
        }
    }

    fun sendConfirmedMessage(
        platform: MessagePlatform,
        phone: String,
        messageBody: String
    ): DeviceActionResult {
        val cleanBody = messageBody.trim()
        if (cleanBody.isBlank()) {
            return DeviceActionResult.Error("پیغام کا متن خالی نہیں ہو سکتا۔")
        }

        return when (platform) {
            MessagePlatform.SMS -> launchSmsComposer(phone.trim(), cleanBody)
            MessagePlatform.WHATSAPP -> launchWhatsAppComposer(phone.trim(), cleanBody)
        }
    }

    private fun launchSmsComposer(phone: String, body: String): DeviceActionResult {
        val encodedRecipient = Uri.encode(phone)
        val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$encodedRecipient")
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(smsIntent)
            DeviceActionResult.Success("ایس ایم ایس ایپ تصدیق شدہ پیغام کے ساتھ کھول دی گئی ہے۔")
        } catch (e: ActivityNotFoundException) {
            DeviceActionResult.Error("اس ڈیوائس پر کوئی SMS ایپ دستیاب نہیں ہے۔")
        }
    }

    private fun launchWhatsAppComposer(phone: String, body: String): DeviceActionResult {
        val digitsOnly = phone.filter { it.isDigit() }
        val encodedText = Uri.encode(body)
        val waUri = if (digitsOnly.isNotEmpty()) {
            Uri.parse("https://api.whatsapp.com/send?phone=$digitsOnly&text=$encodedText")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encodedText")
        }

        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in candidates) {
            val directIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(directIntent)
                return DeviceActionResult.Success("واٹس ایپ تصدیق شدہ پیغام کے ساتھ کھول دیا گیا ہے۔")
            } catch (_: ActivityNotFoundException) {
                // Try next package or fallback URL
            }
        }

        return try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "پیغام شیئر کریں")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            DeviceActionResult.Success("واٹس ایپ انسٹال نہیں تھا، پیغام شیئرنگ مینو کھول دیا گیا ہے۔")
        } catch (e: ActivityNotFoundException) {
            DeviceActionResult.Error("واٹس ایپ یا پیغام شیئر کرنے کی سہولت دستیاب نہیں ہے۔")
        }
    }

    fun openVerifiedApkInstaller(apkFile: File): DeviceActionResult {
        if (!apkFile.exists()) {
            return DeviceActionResult.Error("ڈاؤن لوڈ شدہ APK فائل موجود نہیں ہے۔")
        }
        return try {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            DeviceActionResult.Success("اینڈرائیڈ انسٹالر کھول دیا گیا ہے۔ براہ کرم سسٹم اسکرین پر تصدیق مکمل کریں۔")
        } catch (e: ActivityNotFoundException) {
            DeviceActionResult.Error("اس ڈیوائس پر APK انسٹالر دستیاب نہیں ہے؛ آپ براؤزر سے GitHub ریلیز صفحہ کھول سکتے ہیں۔")
        } catch (e: Exception) {
            DeviceActionResult.Error("انسٹالر کھولنے میں مسئلہ پیش آیا: ${e.localizedMessage ?: "نامعلوم خرابی"}")
        }
    }

    fun openExternalUrl(url: String): DeviceActionResult {
        val uri = runCatching { Uri.parse(url) }.getOrNull()
        if (uri == null || !uri.scheme.equals("https", ignoreCase = true)) {
            return DeviceActionResult.Error("صرف محفوظ HTTPS لنکس کھولنے کی اجازت ہے۔")
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            DeviceActionResult.Success("محفوظ لنک براؤزر میں کھول دیا گیا ہے۔")
        } catch (e: ActivityNotFoundException) {
            DeviceActionResult.Error("لنک کھولنے کے لیے کوئی براؤزر دستیاب نہیں ہے۔")
        }
    }

    private fun categorizeApp(label: String, packageName: String): AppCategory {
        val key = "$label $packageName".lowercase()
        return when {
            listOf("whatsapp", "sms", "message", "telegram", "signal", "chat", "mail", "gmail", "dial", "phone", "contacts")
                .any { it in key } -> AppCategory.MESSAGING
            listOf("youtube", "music", "spotify", "video", "camera", "gallery", "photo", "media", "podcast", "player", "newpipe")
                .any { it in key } -> AppCategory.MEDIA
            else -> AppCategory.UTILITY
        }
    }

    companion object {
        private val URDU_APP_ALIASES = mapOf(
            "واٹس ایپ" to "whatsapp",
            "یوٹیوب" to "youtube",
            "سیٹنگز" to "settings",
            "ترتیبات" to "settings",
            "کیمرہ" to "camera",
            "کیمرا" to "camera",
            "کروم" to "chrome",
            "براؤزر" to "browser",
            "کیلکولیٹر" to "calculator",
            "گیلری" to "gallery",
            "تصاویر" to "photos",
            "فون" to "phone",
            "ڈائلر" to "dialer",
            "میسجز" to "messages",
            "ایس ایم ایس" to "messages",
            "نقشہ" to "maps",
            "میپس" to "maps",
            "گھڑی" to "clock",
            "الارم" to "clock",
            "پلے اسٹور" to "play store",
            "ٹرمکس" to "termux",
            "نیو پائپ" to "newpipe",
            "جی میل" to "gmail",
            "ای میل" to "gmail"
        )
    }
}
