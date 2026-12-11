package app.hydra.core.model

/** Lifecycle of a download job (§45). Persisted as a stable string name. */
public enum class JobState {
    QUEUED,
    RESOLVING,
    DOWNLOADING,
    POST_PROCESSING,
    PAUSED,
    WAITING_FOR_NETWORK,
    COMPLETED,
    FAILED,
    CANCELLED,
    ;

    public val isActive: Boolean
        get() = this == RESOLVING || this == DOWNLOADING || this == POST_PROCESSING

    public val isTerminal: Boolean
        get() = this == COMPLETED || this == FAILED || this == CANCELLED
}

/** Why a job is paused, so the UI can explain it (§63). */
public enum class PauseReason {
    USER,
    RESUME_PENDING,
    STORAGE,
    NETWORK,
    THERMAL,
    TIMEOUT,
}

/** One download job as the UI and the queue see it. */
public data class DownloadJob(
    val id: Long,
    val batchId: Long?,
    val url: String,
    val title: String,
    val thumbnailUrl: String?,
    val state: JobState,
    val pauseReason: PauseReason?,
    val stage: String?,
    val priority: Int,
    val progressBytes: Long,
    val totalBytes: Long?,
    val speedBps: Long,
    val etaSeconds: Long?,
    val retryCount: Int,
    val errorCode: ErrorCode?,
    val request: DownloadRequest,
    val createdAt: Long,
    val updatedAt: Long,
    val startAt: Long?,
) {
    /** 0f..1f, or null when the total size is unknown. */
    public val fraction: Float?
        get() = totalBytes?.takeIf { it > 0L }?.let { (progressBytes.toFloat() / it).coerceIn(0f, 1f) }
}

/** One notable event for a job, shown in the detail sheet log tail (§61). */
public data class JobEvent(
    val id: Long,
    val jobId: Long,
    val timestamp: Long,
    val type: String,
    val payload: String,
)
