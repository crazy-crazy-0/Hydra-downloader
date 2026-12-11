package app.hydra.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import app.hydra.core.database.entity.JobEventEntity

/** Per-job log tail (§55, §61). */
@Dao
public interface JobEventDao {
    @Insert
    public suspend fun append(event: JobEventEntity)

    @Query("SELECT payload FROM job_events WHERE jobId = :jobId ORDER BY ts DESC LIMIT :limit")
    public suspend fun tail(
        jobId: Long,
        limit: Int,
    ): List<String>

    @Query("DELETE FROM job_events WHERE ts < :timestamp")
    public suspend fun purgeOlderThan(timestamp: Long)
}
