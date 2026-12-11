package app.hydra.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.hydra.core.database.entity.ResolveCacheEntity

/** Ten-minute resolve cache (§53). */
@Dao
public interface ResolveCacheDao {
    @Query("SELECT * FROM resolve_cache WHERE urlHash = :urlHash AND expiresAt > :now LIMIT 1")
    public suspend fun get(
        urlHash: String,
        now: Long,
    ): ResolveCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun put(entity: ResolveCacheEntity)

    @Query("DELETE FROM resolve_cache WHERE expiresAt <= :now")
    public suspend fun purgeExpired(now: Long)
}
