package app.hydra.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import app.hydra.core.database.entity.EngineInstallEntity
import app.hydra.core.model.EngineInstallStatus
import app.hydra.core.model.EngineModule
import kotlinx.coroutines.flow.Flow

/** Engine install log (§43). */
@Dao
public interface EngineInstallDao {
    @Query("SELECT * FROM engine_installs ORDER BY installedAt DESC")
    public fun observeAll(): Flow<List<EngineInstallEntity>>

    @Query("SELECT * FROM engine_installs WHERE module = :module ORDER BY installedAt DESC")
    public suspend fun history(module: EngineModule): List<EngineInstallEntity>

    @Insert
    public suspend fun insert(entity: EngineInstallEntity): Long

    @Query("UPDATE engine_installs SET status = :status WHERE id = :id")
    public suspend fun markStatus(
        id: Long,
        status: EngineInstallStatus,
    )
}
