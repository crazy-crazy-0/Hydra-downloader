package app.hydra.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import app.hydra.core.database.dao.CookieDomainDao
import app.hydra.core.database.dao.EngineInstallDao
import app.hydra.core.database.dao.HistoryDao
import app.hydra.core.database.dao.JobDao
import app.hydra.core.database.dao.JobEventDao
import app.hydra.core.database.dao.ResolveCacheDao
import app.hydra.core.database.entity.BatchEntity
import app.hydra.core.database.entity.CookieDomainEntity
import app.hydra.core.database.entity.EngineInstallEntity
import app.hydra.core.database.entity.HistoryEntity
import app.hydra.core.database.entity.HistoryFtsEntity
import app.hydra.core.database.entity.JobEntity
import app.hydra.core.database.entity.JobEventEntity
import app.hydra.core.database.entity.JobOutputEntity
import app.hydra.core.database.entity.ResolveCacheEntity

/**
 * Room database `hydra.db`, version 1 (§53).
 *
 * Migrations are explicit; `fallbackToDestructiveMigration` is forbidden.
 */
@Database(
    entities = [
        JobEntity::class,
        JobEventEntity::class,
        JobOutputEntity::class,
        BatchEntity::class,
        HistoryEntity::class,
        HistoryFtsEntity::class,
        ResolveCacheEntity::class,
        CookieDomainEntity::class,
        EngineInstallEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
public abstract class HydraDatabase : RoomDatabase() {
    public abstract fun jobDao(): JobDao

    public abstract fun jobEventDao(): JobEventDao

    public abstract fun historyDao(): HistoryDao

    public abstract fun resolveCacheDao(): ResolveCacheDao

    public abstract fun cookieDomainDao(): CookieDomainDao

    public abstract fun engineInstallDao(): EngineInstallDao
}
