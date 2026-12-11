package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** State changes and notable log lines for one job (§54, §61). */
@Entity(
    tableName = "job_events",
    indices = [Index("jobId", "ts")],
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
public data class JobEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: Long,
    val ts: Long,
    val type: String,
    val payload: String,
)
