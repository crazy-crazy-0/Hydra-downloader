package app.hydra.core.domain.usecase

import app.hydra.core.domain.repository.AuthRepository
import app.hydra.core.domain.repository.EngineRepository
import app.hydra.core.model.EngineModule
import app.hydra.core.model.HydraResult
import app.hydra.core.model.SelfTestStep
import app.hydra.core.model.UpdateInfo
import javax.inject.Inject

/** Asks the Update Center for available engine updates (§43). */
public class CheckUpdatesUseCase
    @Inject
    constructor(
        private val engineRepository: EngineRepository,
    ) {
        public suspend operator fun invoke(): HydraResult<List<UpdateInfo>> = engineRepository.checkForUpdates()
    }

/** Installs a specific engine version, with automatic rollback on failure (§43). */
public class InstallUpdateUseCase
    @Inject
    constructor(
        private val engineRepository: EngineRepository,
    ) {
        public suspend operator fun invoke(
            module: EngineModule,
            version: String,
        ): HydraResult<Unit> = engineRepository.install(module, version)
    }

/** Rolls an engine module back to its previous installed version. */
public class RollbackEngineUseCase
    @Inject
    constructor(
        private val engineRepository: EngineRepository,
    ) {
        public suspend operator fun invoke(module: EngineModule): HydraResult<Unit> = engineRepository.rollback(module)
    }

/** Runs the offline self-test shown on Diagnostics (§59). */
public class RunSelfTestUseCase
    @Inject
    constructor(
        private val engineRepository: EngineRepository,
    ) {
        public suspend operator fun invoke(): HydraResult<List<SelfTestStep>> = engineRepository.runSelfTest()
    }

/** Imports Netscape-format cookies into the encrypted vault (§24.5 Accounts). */
public class ImportCookiesUseCase
    @Inject
    constructor(
        private val authRepository: AuthRepository,
    ) {
        public suspend operator fun invoke(
            domain: String,
            content: String,
        ): HydraResult<Int> = authRepository.importNetscapeCookies(domain, content)
    }
