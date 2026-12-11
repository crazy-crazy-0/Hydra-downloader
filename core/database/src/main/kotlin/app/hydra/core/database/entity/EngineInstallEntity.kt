package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.hydra.core.model.EngineInstallStatus
import app.hydra.core.model.EngineModule

/** Install log for rollback (§43, §54). */
@Entity(tableName = "engine_installs", indices = [Index("module", "installedAt")])
public data class EngineInstallEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val module: EngineModule,
    val version: String,
    val path: String,
    val sha256: String,
    val installedAt: Long,
    val status: EngineInstallStatus,
)
