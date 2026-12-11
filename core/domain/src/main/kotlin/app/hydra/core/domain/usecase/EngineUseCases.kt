package app.hydra.core.domain.usecase

import app.hydra.core.domain.repository.EngineRepository
import app.hydra.core.model.EngineInstall
import app.hydra.core.model.EngineVersions
import app.hydra.core.model.HydraResult
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Reads the runtime versions reported by the bridge (§59). */
public class GetEngineVersionsUseCase
    @Inject
    constructor(
        private val engineRepository: EngineRepository,
    ) {
        public suspend operator fun invoke(): HydraResult<EngineVersions> = engineRepository.versions()
    }

/** Streams the engine install log so the Update Center can show rollback targets (§43). */
public class ObserveEngineInstallsUseCase
    @Inject
    constructor(
        private val engineRepository: EngineRepository,
    ) {
        public operator fun invoke(): Flow<List<EngineInstall>> = engineRepository.observeInstalls()
    }
