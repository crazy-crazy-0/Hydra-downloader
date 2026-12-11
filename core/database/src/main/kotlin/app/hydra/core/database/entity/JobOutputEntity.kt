package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A file produced by a job (§54). */
@Entity(
    tableName = "job_outputs",
    indices = [Index("jobId")],
    foreignKeys = [
        ForeignKey(
            entity = JobEntity::class,
            parentColumns = ["id"],
            childColumns = ["jobId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
public data class JobOutputEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: Long,
    val uri: String,
    val mime: String,
    val sizeBytes: Long,
    val sha256: String?,
    val durationMs: Long?,
    val width: Int?,
    val height: Int?,
)
