package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 10-minute metadata cache keyed by URL hash (§53). */
@Entity(tableName = "resolve_cache")
public data class ResolveCacheEntity(
    @PrimaryKey val urlHash: String,
    val infoPath: String,
    val expiresAt: Long,
)
