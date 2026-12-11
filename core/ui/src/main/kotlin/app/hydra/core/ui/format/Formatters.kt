package app.hydra.core.ui.format

import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Display formatting shared by every screen. Pure functions, unit-tested. */
public object Formatters {
    /** 1536 -> "1.5 KB" using binary units, the convention users expect from a downloader. */
    public fun bytes(value: Long?): String {
        if (value == null || value < 0) return "—"
        if (value < 1024) return "$value B"
        val units = listOf("KB", "MB", "GB", "TB")
        var size = value.toDouble() / 1024.0
        var unit = 0
        while (size >= 1024.0 && unit < units.lastIndex) {
            size /= 1024.0
            unit++
        }
        return if (size >= 100) {
            String.format(Locale.getDefault(), "%.0f %s", size, units[unit])
        } else {
            String.format(Locale.getDefault(), "%.1f %s", size, units[unit])
        }
    }

    /** 1_845_000 ms -> "30:45"; 4_000_000 -> "1:06:40". */
    public fun duration(millis: Long?): String {
        if (millis == null || millis <= 0) return "—"
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(millis)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    /** ETA in seconds -> "2m 10s". */
    public fun eta(seconds: Long?): String {
        if (seconds == null || seconds <= 0) return "—"
        val minutes = seconds / 60
        val rest = seconds % 60
        return if (minutes > 0) "${minutes}m ${rest}s" else "${rest}s"
    }

    /** "1.2 MB/s". */
    public fun speed(bytesPerSecond: Long): String = "${bytes(bytesPerSecond)}/s"

    /** Epoch millis -> localised short date and time. */
    public fun dateTime(epochMillis: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochMillis))

    /** 1_250_000 -> "1.3M" for view counts. */
    public fun compactCount(value: Long?): String {
        if (value == null) return "—"
        return when {
            value >= 1_000_000_000 -> String.format(Locale.getDefault(), "%.1fB", value / 1_000_000_000.0)
            value >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fM", value / 1_000_000.0)
            value >= 1_000 -> String.format(Locale.getDefault(), "%.1fK", value / 1_000.0)
            else -> value.toString()
        }
    }

    /** Progress percentage for a known total. */
    public fun percent(
        progress: Long,
        total: Long?,
    ): String {
        if (total == null || total <= 0) return "—"
        return "${(progress * 100 / total).coerceIn(0, 100)}%"
    }
}
