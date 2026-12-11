package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.Fts4

/**
 * FTS4 mirror of [HistoryEntity] (§53). Room keeps the mirror in sync with triggers because the
 * content entity is declared.
 */
@Fts4(contentEntity = HistoryEntity::class)
@Entity(tableName = "history_fts")
public data class HistoryFtsEntity(
    val title: String,
    val uploader: String,
    val site: String,
)
