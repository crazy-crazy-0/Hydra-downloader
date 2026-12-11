package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason

/** One download job (§54). Enums are stored by name through [app.hydra.core.database.Converters]. */
@Entity(
    tableName = "jobs",
    indices = [Index("state", "priority", "createdAt"), Index("batchId")],
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
public data class JobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long?,
    val url: String,
    val title: String?,
    val thumbnailUrl: String?,
    val state: JobState,
    val pauseReason: PauseReason?,
    val stage: String?,
    val priority: Int,
    val requestJson: String,
    val progressBytes: Long,
    val totalBytes: Long?,
    val speedBps: Long,
    val etaSeconds: Long?,
    val retryCount: Int,
    val errorCode: ErrorCode?,
    val createdAt: Long,
    val updatedAt: Long,
    val startAt: Long?,
)
