package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatSerialNumber(serial: Long): String {
    return if (serial > 0) "#${serial.toString().padStart(3, '0')}" else "#---"
}

fun formatTimestampCompact(timestamp: Timestamp?): String {
    if (timestamp == null) return "—"
    val date = timestamp.toDate()
    val now = System.currentTimeMillis()
    val diffMs = now - date.time
    if (diffMs < 0) return formatDateShort(date)

    val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)

    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> formatDateShort(date)
    }
}

fun formatTimestampExact(timestamp: Timestamp?): String {
    if (timestamp == null) return "Never"
    val fmt = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
    return fmt.format(timestamp.toDate())
}

private fun formatDateShort(date: Date): String {
    val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
    return fmt.format(date)
}

fun copyUrlToClipboard(context: Context, label: String, url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, url))
    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
}

fun openUrlExternally(context: Context, rawUrl: String) {
    val normalized = normalizeUrl(rawUrl)
    if (normalized == null) {
        Toast.makeText(context, "Invalid URL", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No app available to open link", Toast.LENGTH_SHORT).show()
    }
}

fun normalizeUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
    val uri = Uri.parse(withScheme)
    val scheme = uri.scheme?.lowercase(Locale.ROOT)
    return if ((scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()) {
        withScheme
    } else {
        null
    }
}
