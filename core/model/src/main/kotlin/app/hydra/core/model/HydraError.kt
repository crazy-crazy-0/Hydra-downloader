package app.hydra.core.model

/** Stable error taxonomy (§62). Every code has a user message and a primary action. */
public enum class ErrorCode {
    HTTP_403,
    HTTP_404,
    HTTP_429,
    HTTP_5XX,
    GEO_BLOCKED,
    NETWORK_UNAVAILABLE,
    DISK_FULL,
    EXTRACTOR_BROKEN,
    UNSUPPORTED_URL,
    DRM_PROTECTED,
    FFMPEG_FAILED,
    STORAGE_PERMISSION_LOST,
    ENGINE_INCOMPATIBLE,
    CANCELLED,
    PYTHON_ERROR,
    UNKNOWN,
}

/** Primary recovery action offered by the UI for a given error. */
public enum class ErrorAction {
    RETRY,
    UPDATE_ENGINE,
    SIGN_IN,
    CHOOSE_FOLDER,
    REPORT,
    NONE,
}

/** A modelled failure. Never thrown across a repository boundary (§34). */
public data class HydraError(
    val code: ErrorCode,
    val message: String,
    val retryable: Boolean,
    val action: ErrorAction = ErrorAction.RETRY,
    val raw: String? = null,
) {
    public companion object {
        public fun network(message: String): HydraError =
            HydraError(ErrorCode.NETWORK_UNAVAILABLE, message, retryable = true, action = ErrorAction.RETRY)

        public fun unknown(
            message: String,
            raw: String? = null,
        ): HydraError =
            HydraError(ErrorCode.UNKNOWN, message, retryable = false, action = ErrorAction.REPORT, raw = raw)
    }
}

/** Result type used by every repository and use case (§34). */
public sealed interface HydraResult<out T> {
    public data class Success<T>(
        val value: T,
    ) : HydraResult<T>

    public data class Failure(
        val error: HydraError,
    ) : HydraResult<Nothing>
}

/** Maps the success value, preserving failures. */
public inline fun <T, R> HydraResult<T>.map(transform: (T) -> R): HydraResult<R> =
    when (this) {
        is HydraResult.Success -> HydraResult.Success(transform(value))
        is HydraResult.Failure -> this
    }

/** Returns the value or null. */
public fun <T> HydraResult<T>.getOrNull(): T? = (this as? HydraResult.Success)?.value
