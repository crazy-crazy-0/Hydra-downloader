package app.hydra.engine.updater

import android.content.Context
import app.hydra.core.common.HydraClock
import app.hydra.core.common.IoDispatcher
import app.hydra.core.data.mapper.EngineInstallMapper
import app.hydra.core.database.dao.EngineInstallDao
import app.hydra.core.model.EngineInstall
import app.hydra.core.model.EngineInstallStatus
import app.hydra.core.model.EngineModule
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Installs, activates and rolls back engine packages (§43).
 *
 * Layout: `filesDir/engines/<module>/<version>/` with a symlink-free `active` pointer file, so a
 * rollback is a pointer swap and never a re-download.
 */
@Singleton
public class EngineInstaller
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val installDao: EngineInstallDao,
        private val clock: HydraClock,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) {
        /** Installs an already-downloaded and verified archive, then activates it. */
        public suspend fun install(
            module: EngineModule,
            version: String,
            archive: File,
            sha256: String,
        ): HydraResult<Unit> =
            withContext(ioDispatcher) {
                runCatching {
                    val target = File(moduleRoot(module), version)
                    if (target.exists()) target.deleteRecursively()
                    target.mkdirs()
                    ZipInputStream(archive.inputStream()).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            val out = File(target, entry.name)
                            if (!out.canonicalPath.startsWith(target.canonicalPath)) {
                                error("Archive entry escapes the install directory: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                out.mkdirs()
                            } else {
                                out.parentFile?.mkdirs()
                                out.outputStream().use { sink -> zip.copyTo(sink) }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                    activate(module, version)
                    installDao.insert(
                        EngineInstallMapper.toEntity(
                            EngineInstall(
                                id = 0,
                                module = module,
                                version = version,
                                path = target.absolutePath,
                                sha256 = sha256,
                                installedAt = clock.nowMillis(),
                                status = EngineInstallStatus.INSTALLED,
                            ),
                        ),
                    )
                    archive.delete()
                    Unit
                }.fold(
                    onSuccess = { HydraResult.Success(Unit) },
                    onFailure = { throwable ->
                        Timber.e(throwable, "Install of %s %s failed", module, version)
                        HydraResult.Failure(
                            HydraError(
                                code = ErrorCode.ENGINE_INCOMPATIBLE,
                                message = "Install failed; the previous engine version stays active.",
                                retryable = true,
                                action = ErrorAction.RETRY,
                                raw = throwable.stackTraceToString(),
                            ),
                        )
                    },
                )
            }

        /** Points `active` at [version]. */
        public suspend fun activate(
            module: EngineModule,
            version: String,
        ) {
            withContext(ioDispatcher) {
                val pointer = File(moduleRoot(module), "active")
                pointer.writeText(version)
            }
        }

        /** Rolls back to the previous installed version, if there is one. */
        public suspend fun rollback(module: EngineModule): HydraResult<Unit> =
            withContext(ioDispatcher) {
                val history = installDao.history(module)
                val current = File(moduleRoot(module), "active").takeIf { it.exists() }?.readText()?.trim()
                val previous =
                    history.firstOrNull { it.version != current }
                        ?: return@withContext HydraResult.Failure(
                            HydraError(
                                code = ErrorCode.ENGINE_INCOMPATIBLE,
                                message = "There is no earlier version of ${module.name} to roll back to.",
                                retryable = false,
                                action = ErrorAction.NONE,
                            ),
                        )
                runCatching {
                    activate(module, previous.version)
                    installDao.markStatus(previous.id, EngineInstallStatus.ROLLED_BACK)
                    Unit
                }.fold(
                    onSuccess = { HydraResult.Success(Unit) },
                    onFailure = { throwable ->
                        HydraResult.Failure(
                            HydraError(
                                code = ErrorCode.ENGINE_INCOMPATIBLE,
                                message = throwable.message ?: "Rollback failed.",
                                retryable = true,
                                action = ErrorAction.REPORT,
                            ),
                        )
                    },
                )
            }

        /** Directory of one engine module. */
        public fun moduleRoot(module: EngineModule): File =
            File(context.filesDir, "engines/${module.name.lowercase()}").apply { mkdirs() }
    }
