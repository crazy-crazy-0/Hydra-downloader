package app.hydra.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import app.hydra.core.database.entity.JobEntity
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason
import kotlinx.coroutines.flow.Flow

/** Job queue persistence (§55). Progress writes are throttled by the caller to one per 2 s. */
@Dao
public interface JobDao {
    @Query("SELECT * FROM jobs ORDER BY priority DESC, createdAt ASC")
    public fun observeAll(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE state IN (:states) ORDER BY priority DESC, createdAt ASC")
    public fun observeByState(states: List<JobState>): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE id = :id")
    public fun observeById(id: Long): Flow<JobEntity?>

    @Query("SELECT * FROM jobs WHERE id = :id")
    public suspend fun getById(id: Long): JobEntity?

    @Query(
        "SELECT * FROM jobs WHERE state IN ('QUEUED', 'WAITING_FOR_NETWORK') " +
            "ORDER BY priority DESC, createdAt ASC LIMIT :limit",
    )
    public suspend fun nextRunnable(limit: Int): List<JobEntity>

    @Query("SELECT COUNT(*) FROM jobs WHERE state IN ('RESOLVING', 'DOWNLOADING', 'POST_PROCESSING')")
    public suspend fun activeCount(): Int

    @Insert
    public suspend fun insert(job: JobEntity): Long

    @Query(
        "UPDATE jobs SET state = :state, pauseReason = :reason, updatedAt = :timestamp WHERE id = :id",
    )
    public suspend fun updateState(
        id: Long,
        state: JobState,
        reason: PauseReason?,
        timestamp: Long,
    )

    @Query(
        "UPDATE jobs SET progressBytes = :bytes, totalBytes = :total, speedBps = :speed, " +
            "etaSeconds = :eta, updatedAt = :timestamp WHERE id = :id",
    )
    public suspend fun updateProgress(
        id: Long,
        bytes: Long,
        total: Long?,
        speed: Long,
        eta: Long?,
        timestamp: Long,
    )

    @Query("UPDATE jobs SET title = :title, thumbnailUrl = :thumbnailUrl WHERE id = :id")
    public suspend fun updateTitle(
        id: Long,
        title: String,
        thumbnailUrl: String?,
    )

    @Query("UPDATE jobs SET retryCount = retryCount + 1 WHERE id = :id")
    public suspend fun incrementRetry(id: Long)

    @Query("UPDATE jobs SET errorCode = :code, updatedAt = :timestamp WHERE id = :id")
    public suspend fun updateError(
        id: Long,
        code: ErrorCode?,
        timestamp: Long,
    )

    @Query("UPDATE jobs SET stage = :stage, updatedAt = :timestamp WHERE id = :id")
    public suspend fun updateStage(
        id: Long,
        stage: String?,
        timestamp: Long,
    )

    @Query("DELETE FROM jobs WHERE id IN (:ids)")
    public suspend fun delete(ids: List<Long>)

    @Query("DELETE FROM jobs WHERE state IN ('COMPLETED', 'CANCELLED')")
    public suspend fun clearFinished()

    @Query("UPDATE jobs SET priority = :priority WHERE id = :id")
    public suspend fun updatePriority(
        id: Long,
        priority: Int,
    )

    /** Applies a new queue order in one transaction so observers never see a partial reorder. */
    @Transaction
    public suspend fun reorder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            updatePriority(id, orderedIds.size - index)
        }
    }
}
