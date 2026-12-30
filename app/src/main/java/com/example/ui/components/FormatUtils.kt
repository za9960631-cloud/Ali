package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0L) return "نامعلوم سائز"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

fun formatTimeShort(timestamp: Long): String {
    return SimpleDateFormat("hh:mm a", Locale.US).format(Date(timestamp))
}

fun formatDateTimeCompact(timestamp: Long): String {
    return SimpleDateFormat("dd MMM · hh:mm a", Locale.US).format(Date(timestamp))
}
