package app.hydra.core.common

import java.text.Normalizer

/**
 * Sanitising pipeline from §51.
 *
 * Applied after yt-dlp expansion and again before publish. Pure Kotlin so it is unit-testable
 * without Android.
 */
public object FileNameSanitizer {
    private const val MAX_COMPONENT_BYTES = 200

    private val FORBIDDEN = charArrayOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

    private val RESERVED =
        setOf(
            "CON",
            "PRN",
            "AUX",
            "NUL",
            "COM1",
            "COM2",
            "COM3",
            "COM4",
            "COM5",
            "COM6",
            "COM7",
            "COM8",
            "COM9",
            "LPT1",
            "LPT2",
            "LPT3",
            "LPT4",
            "LPT5",
            "LPT6",
            "LPT7",
            "LPT8",
            "LPT9",
        )

    private val MEDIA_EXTENSIONS =
        setOf(
            "mp4",
            "mkv",
            "webm",
            "m4a",
            "mp3",
            "opus",
            "flac",
            "wav",
            "aac",
            "ogg",
            "vtt",
            "srt",
            "ass",
            "jpg",
            "jpeg",
            "png",
            "webp",
        )

    /**
     * Sanitises a single path component. [fallback] is used when the input collapses to nothing.
     */
    public fun sanitize(
        raw: String,
        fallback: String = "hydra-download",
    ): String {
        val nfc = Normalizer.normalize(raw, Normalizer.Form.NFC)
        val withoutControl = nfc.filterNot { it.isISOControl() }
        val replaced =
            buildString(withoutControl.length) {
                for (ch in withoutControl) {
                    append(if (ch in FORBIDDEN) '_' else ch)
                }
            }
        val collapsed = replaced.replace(Regex("\\s+"), " ").trim().trimEnd('.', ' ')
        val truncated = truncateUtf8(collapsed, MAX_COMPONENT_BYTES)
        if (truncated.isBlank()) return fallback
        val stem = truncated.substringBeforeLast('.', truncated)
        if (stem.uppercase() in RESERVED) return "_$truncated"
        return truncated
    }

    /** Lower-cases and validates the extension; unknown extensions fall back to [default]. */
    public fun safeExtension(
        rawExtension: String,
        default: String = "bin",
    ): String {
        val ext = rawExtension.lowercase().removePrefix(".")
        return if (ext in MEDIA_EXTENSIONS) ext else default
    }

    /** Builds `name (1).ext` for the auto-rename collision policy (§50). */
    public fun withSuffix(
        name: String,
        index: Int,
    ): String {
        val dot = name.lastIndexOf('.')
        if (dot <= 0) return "$name ($index)"
        return "${name.substring(0, dot)} ($index)${name.substring(dot)}"
    }

    private fun truncateUtf8(
        value: String,
        maxBytes: Int,
    ): String {
        if (value.toByteArray(Charsets.UTF_8).size <= maxBytes) return value
        var end = value.length
        while (end > 0 && value.substring(0, end).toByteArray(Charsets.UTF_8).size > maxBytes) {
            end--
        }
        // Never cut a surrogate pair in half.
        if (end > 0 && value[end - 1].isHighSurrogate()) end--
        return value.substring(0, end)
    }
}
