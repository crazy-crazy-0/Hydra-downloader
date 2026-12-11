package app.hydra.core.domain.repository

import app.hydra.core.model.EngineInstall
import app.hydra.core.model.EngineModule
import app.hydra.core.model.EngineVersions
import app.hydra.core.model.HydraResult
import app.hydra.core.model.SelfTestStep
import app.hydra.core.model.UpdateInfo
import kotlinx.coroutines.flow.Flow

/** Engine versions, updates, rollback and self-test (§43, §59). */
public interface EngineRepository {
    public fun observeInstalls(): Flow<List<EngineInstall>>

    public suspend fun versions(): HydraResult<EngineVersions>

    public suspend fun checkForUpdates(): HydraResult<List<UpdateInfo>>

    public suspend fun install(
        module: EngineModule,
        version: String,
    ): HydraResult<Unit>

    public suspend fun rollback(module: EngineModule): HydraResult<Unit>

    public suspend fun runSelfTest(): HydraResult<List<SelfTestStep>>
}
