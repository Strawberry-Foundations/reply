package org.strawberryfoundations.reply.core.util

import java.util.Locale

fun formatDuration(seconds: Long, locale: Locale = Locale.getDefault()): String {
    val safeSeconds = seconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3600
    val minutes = (safeSeconds % 3600) / 60
    val secs = safeSeconds % 60
    return if (hours > 0) {
        String.format(locale, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(locale, "%02d:%02d", minutes, secs)
    }
}

fun formatDurationCompact(seconds: Long, locale: Locale = Locale.getDefault()): String {
    val safeSeconds = seconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3600
    val minutes = (safeSeconds % 3600) / 60
    val secs = safeSeconds % 60
    return if (hours > 0) {
        String.format(locale, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(locale, "%d:%02d", minutes, secs)
    }
}
