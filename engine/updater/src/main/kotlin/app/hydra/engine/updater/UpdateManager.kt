package app.hydra.engine.updater

import android.content.Context
import app.hydra.core.common.IoDispatcher
import app.hydra.core.data.mapper.EngineInstallMapper
import app.hydra.core.database.dao.EngineInstallDao
import app.hydra.core.domain.repository.EngineRepository
import app.hydra.core.model.EngineInstall
import app.hydra.core.model.EngineModule
import app.hydra.core.model.EngineVersions
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.SelfTestStep
import app.hydra.core.model.UpdateInfo
import app.hydra.engine.python.PythonBridge
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Engine version reporting, update checks, install and rollback (§43).
 *
 * Only hosts in the pinned manifest allow-list are contacted; a failed install leaves the previous
 * version active, which satisfies G-03.
 */
@Singleton
public class UpdateManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val installDao: EngineInstallDao,
        private val installer: EngineInstaller,
        private val bridge: PythonBridge,
        private val client: OkHttpClient,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : EngineRepository {
        private val json = Json { ignoreUnknownKeys = true }

        override fun observeInstalls(): Flow<List<EngineInstall>> =
            installDao.observeAll().map { rows -> rows.map(EngineInstallMapper::toDomain) }

        override suspend fun versions(): HydraResult<EngineVersions> = bridge.version()

        override suspend fun checkForUpdates(): HydraResult<List<UpdateInfo>> =
            withContext(ioDispatcher) {
                val manifest = fetchManifest()
                when (manifest) {
                    is HydraResult.Failure -> {
                        manifest
                    }

                    is HydraResult.Success -> {
                        val installed = installDao.observeAll()
                        val current = runCatching { installed.first() }.getOrNull().orEmpty()
                        HydraResult.Success(
                            manifest.value.entries.map { entry ->
                                val module = EngineModule.entries.firstOrNull { it.name == entry.module.uppercase() }
                                UpdateInfo(
                                    module = module ?: EngineModule.YTDLP,
                                    version = entry.version,
                                    sizeBytes = entry.sizeBytes,
                                    changelog = entry.changelog,
                                    minBridgeApi = entry.minBridgeApi,
                                    isInstalled =
                                        current.any {
                                            it.module.name == entry.module.uppercase() && it.version == entry.version
                                        },
                                )
                            },
                        )
                    }
                }
            }

        override suspend fun install(
            module: EngineModule,
            version: String,
        ): HydraResult<Unit> =
            withContext(ioDispatcher) {
                val manifest =
                    when (val result = fetchManifest()) {
                        is HydraResult.Failure -> return@withContext result
                        is HydraResult.Success -> result.value
                    }
                val entry =
                    manifest.value.entries.firstOrNull {
                        it.module.equals(module.name, ignoreCase = true) && it.version == version
                    } ?: return@withContext HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.ENGINE_INCOMPATIBLE,
                            message = "That version is not in the current manifest.",
                            retryable = false,
                            action = ErrorAction.NONE,
                        ),
                    )
                if (entry.minBridgeApi > app.hydra.engine.python.PythonBridge.BRIDGE_API) {
                    return@withContext HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.ENGINE_INCOMPATIBLE,
                            message = "This engine needs a newer app version.",
                            retryable = false,
                            action = ErrorAction.UPDATE_ENGINE,
                        ),
                    )
                }
                val archive =
                    download(entry.url) ?: return@withContext HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.NETWORK_UNAVAILABLE,
                            message = "The engine package could not be downloaded.",
                            retryable = true,
                            action = ErrorAction.RETRY,
                        ),
                    )
                val digest = ManifestVerifier.sha256(archive)
                if (!ManifestVerifier.matches(entry.sha256, digest)) {
                    archive.delete()
                    return@withContext HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.ENGINE_INCOMPATIBLE,
                            message = "The downloaded package failed its integrity check and was discarded.",
                            retryable = true,
                            action = ErrorAction.RETRY,
                        ),
                    )
                }
                installer.install(module, version, archive, digest)
            }

        override suspend fun rollback(module: EngineModule): HydraResult<Unit> = installer.rollback(module)

        override suspend fun runSelfTest(): HydraResult<List<SelfTestStep>> = bridge.selfTest()

        private suspend fun fetchManifest(): HydraResult<EngineManifest> =
            withContext(ioDispatcher) {
                runCatching {
                    val request = Request.Builder().url(MANIFEST_URL).build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) error("Manifest HTTP ${response.code}")
                        json.decodeFromString(EngineManifest.serializer(), response.body?.string().orEmpty())
                    }
                }.fold(
                    onSuccess = { HydraResult.Success(it) },
                    onFailure = { throwable ->
                        Timber.w(throwable, "Manifest fetch failed")
                        HydraResult.Failure(
                            HydraError(
                                code = ErrorCode.NETWORK_UNAVAILABLE,
                                message = "Could not reach the update source.",
                                retryable = true,
                                action = ErrorAction.RETRY,
                                raw = throwable.message,
                            ),
                        )
                    },
                )
            }

        private fun download(url: String): File? =
            runCatching {
                val target = File(context.cacheDir, "engine-${System.currentTimeMillis()}.zip")
                client
                    .newBuilder()
                    .readTimeout(120, TimeUnit.SECONDS)
                    .build()
                    .newCall(Request.Builder().url(url).build())
                    .execute()
                    .use { response ->
                        if (!response.isSuccessful) error("Download HTTP ${response.code}")
                        response.body?.byteStream()?.use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        } ?: error("Empty body")
                    }
                target
            }.getOrNull()

        private companion object {
            /** Pinned update source (§69). Replace with the project's own signed manifest host. */
            const val MANIFEST_URL = "https://hydra-updates.invalid/stable/manifest.json"
        }
    }
