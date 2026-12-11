package app.hydra.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.hydra.core.database.entity.CookieDomainEntity
import kotlinx.coroutines.flow.Flow

/** Vault index for cookie sets (§55). */
@Dao
public interface CookieDomainDao {

    @Query("SELECT * FROM cookie_domains ORDER BY domain ASC")
    public fun all(): Flow<List<CookieDomainEntity>>

    @Query("SELECT * FROM cookie_domains WHERE :host = domain OR :host LIKE '%.' || domain LIMIT 1")
    public suspend fun forHost(host: String): CookieDomainEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entity: CookieDomainEntity)

    @Query("DELETE FROM cookie_domains")
    public suspend fun deleteAll()
}
