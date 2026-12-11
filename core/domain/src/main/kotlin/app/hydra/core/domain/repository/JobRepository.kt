package app.hydra.core.domain.repository

import app.hydra.core.model.DownloadJob
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason
import kotlinx.coroutines.flow.Flow

/** Persistence and observation of the download queue (§45, §55). */
public interface JobRepository {
    public fun observeAll(): Flow<List<DownloadJob>>

    public fun observeByState(states: Set<JobState>): Flow<List<DownloadJob>>

    public fun observeById(id: Long): Flow<DownloadJob?>

    public suspend fun get(id: Long): DownloadJob?

    public suspend fun insert(job: DownloadJob): Long

    public suspend fun updateState(
        id: Long,
        state: JobState,
        reason: PauseReason? = null,
    )

    public suspend fun updateProgress(
        id: Long,
        bytes: Long,
        total: Long?,
        speedBps: Long,
        etaSeconds: Long?,
    )

    public suspend fun updateTitle(
        id: Long,
        title: String,
        thumbnailUrl: String?,
    )

    public suspend fun incrementRetry(id: Long)

    public suspend fun nextRunnable(limit: Int): List<DownloadJob>

    public suspend fun reorder(orderedIds: List<Long>)

    public suspend fun delete(ids: List<Long>)

    public suspend fun activeCount(): Int

    public suspend fun appendEvent(
        jobId: Long,
        type: String,
        payload: String,
    )

    public suspend fun tailEvents(
        jobId: Long,
        limit: Int,
    ): List<String>
}
