package com.example.util

import java.util.Locale

object FormatUtils {
  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
      gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
      mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
      else -> String.format(Locale.US, "%.0f KB", kb)
    }
  }

  fun formatTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
  }

  fun formatDurationLabel(seconds: Long): String {
    if (seconds <= 0L) return "Feature Film"
    val hours = seconds / 3600L
    val mins = (seconds % 3600L) / 60L
    return when {
      hours > 0L && mins > 0L -> "${hours}h ${mins}m"
      hours > 0L -> "${hours}h"
      mins > 0L -> "${mins}m"
      else -> "${seconds}s"
    }
  }

  fun cleanHtml(raw: String): String {
    return raw
      .replace(Regex("<[^>]*>"), " ")
      .replace("&amp;", "&")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace("&apos;", "'")
      .replace("&nbsp;", " ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }
}
