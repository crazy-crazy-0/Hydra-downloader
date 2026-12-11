package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Playlist or multi-URL batch parent (§54). */
@Entity(tableName = "batches")
public data class BatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceUrl: String,
    val total: Int,
    val createdAt: Long,
)
