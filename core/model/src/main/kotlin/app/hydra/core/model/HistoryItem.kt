package app.hydra.core.model

/** Status stored in the history archive. */
public enum class HistoryStatus {
    COMPLETED,
    FAILED,
    CANCELLED,
}

/** One archived download. */
public data class HistoryItem(
    val id: Long,
    val jobId: Long,
    val title: String,
    val uploader: String,
    val site: String,
    val url: String,
    val completedAt: Long,
    val status: HistoryStatus,
    val primaryUri: String?,
    val thumbPath: String?,
    val sizeBytes: Long?,
    val durationMs: Long?,
    val engineVersionsJson: String?,
    val optionsJson: String?,
)

/** Sort order for the History screen (§24.4). */
public enum class HistorySort {
    NEWEST,
    OLDEST,
    SIZE,
    TITLE,
}

/** Query, filters and sort for History. */
public data class HistoryFilter(
    val query: String = "",
    val status: HistoryStatus? = null,
    val site: String? = null,
    val sort: HistorySort = HistorySort.NEWEST,
)
