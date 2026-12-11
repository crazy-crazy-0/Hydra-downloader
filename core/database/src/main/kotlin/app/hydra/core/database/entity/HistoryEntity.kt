package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.hydra.core.model.HistoryStatus

/** Archived download (§54). Searchable through the `history_fts` mirror table. */
@Entity(tableName = "history", indices = [Index("completedAt"), Index("jobId")])
public data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
