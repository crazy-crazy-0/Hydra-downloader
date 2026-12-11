package app.hydra.engine.ytdlp

import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError

/**
 * Refines raw engine failures into the §62 taxonomy.
 *
 * The classifier is deliberately conservative: anything it cannot recognise becomes
 * `EXTRACTOR_BROKEN` when the message looks like an extractor failure, and `UNKNOWN` otherwise.
 */
public object ErrorClassifier {
    public fun classify(
        code: String?,
        message: String?,
        retryable: Boolean = true,
    ): HydraError {
        val rawCode = code.orEmpty().uppercase()
        val text = message.orEmpty()
        val lower = text.lowercase()

        val resolved =
            when {
                rawCode in KNOWN_CODES -> ErrorCode.valueOf(rawCode)
                lower.contains("http error 403") || lower.contains("403: forbidden") -> ErrorCode.HTTP_403
                lower.contains("http error 404") -> ErrorCode.HTTP_404
                lower.contains("http error 429") || lower.contains("too many requests") -> ErrorCode.HTTP_429
                lower.contains("http error 5") -> ErrorCode.HTTP_5XX
                lower.contains("not available in your country") || lower.contains("geo") -> ErrorCode.GEO_BLOCKED
                lower.contains("drm") || lower.contains("widevine") -> ErrorCode.DRM_PROTECTED
                lower.contains("no space left") || lower.contains("enospc") -> ErrorCode.DISK_FULL
                lower.contains("unable to download") || lower.contains("extractor") -> ErrorCode.EXTRACTOR_BROKEN
                lower.contains("unsupported url") -> ErrorCode.UNSUPPORTED_URL
                lower.contains("ffmpeg") || lower.contains("postprocessing") -> ErrorCode.FFMPEG_FAILED
                lower.contains("timed out") || lower.contains("unable to resolve host") -> ErrorCode.NETWORK_UNAVAILABLE
                else -> ErrorCode.UNKNOWN
            }
        return HydraError(
            code = resolved,
            message = userMessage(resolved, text),
            retryable = retryable && resolved !in TERMINAL_CODES,
            action = actionFor(resolved),
            raw = text.takeIf { it.isNotBlank() },
        )
    }

    private fun actionFor(code: ErrorCode): ErrorAction =
        when (code) {
            ErrorCode.HTTP_403, ErrorCode.EXTRACTOR_BROKEN, ErrorCode.ENGINE_INCOMPATIBLE -> ErrorAction.UPDATE_ENGINE
            ErrorCode.GEO_BLOCKED, ErrorCode.DRM_PROTECTED -> ErrorAction.NONE
            ErrorCode.DISK_FULL, ErrorCode.STORAGE_PERMISSION_LOST -> ErrorAction.CHOOSE_FOLDER
            ErrorCode.UNKNOWN, ErrorCode.PYTHON_ERROR -> ErrorAction.REPORT
            else -> ErrorAction.RETRY
        }

    private fun userMessage(
        code: ErrorCode,
        fallback: String,
    ): String =
        when (code) {
            ErrorCode.HTTP_403 -> "The site refused the request. Try updating yt-dlp or signing in."
            ErrorCode.HTTP_404 -> "The media is gone or the link is wrong."
            ErrorCode.HTTP_429 -> "The site is rate limiting Hydra. Try again in a few minutes."
            ErrorCode.HTTP_5XX -> "The site is having trouble. Retry later."
            ErrorCode.GEO_BLOCKED -> "Not available in your region."
            ErrorCode.DRM_PROTECTED -> "This stream is DRM protected and cannot be downloaded."
            ErrorCode.DISK_FULL -> "There is not enough free space for this download."
            ErrorCode.EXTRACTOR_BROKEN -> "The site changed and the extractor needs an update."
            ErrorCode.UNSUPPORTED_URL -> "Hydra does not support this link."
            ErrorCode.FFMPEG_FAILED -> "Post-processing failed. The downloaded streams were kept."
            ErrorCode.NETWORK_UNAVAILABLE -> "The network is unreachable right now."
            ErrorCode.CANCELLED -> "Cancelled."
            ErrorCode.ENGINE_INCOMPATIBLE -> "The installed engine does not match this app version."
            ErrorCode.STORAGE_PERMISSION_LOST -> "Hydra lost access to the destination folder."
            ErrorCode.PYTHON_ERROR -> "The engine hit an internal error."
            ErrorCode.UNKNOWN -> fallback.ifBlank { "Something went wrong." }
        }

    private val KNOWN_CODES: Set<String> = ErrorCode.entries.map { it.name }.toSet()

    private val TERMINAL_CODES: Set<ErrorCode> =
        setOf(
            ErrorCode.DRM_PROTECTED,
            ErrorCode.UNSUPPORTED_URL,
            ErrorCode.CANCELLED,
            ErrorCode.ENGINE_INCOMPATIBLE,
        )
}
