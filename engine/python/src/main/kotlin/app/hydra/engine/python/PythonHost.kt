package app.hydra.engine.python

import android.content.Context
import app.hydra.core.common.PythonDispatcher
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the embedded CPython 3.11 interpreter (§37, ADR-001).
 *
 * `ensureStarted` is idempotent and guarded by a mutex. Paths (engines, HOME, TMPDIR, cache,
 * certifi) are pushed into the interpreter with `hydra_bridge.api.configure` immediately after
 * start, because the process environment cannot be changed from an Android app.
 */
@Singleton
public class PythonHost
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        @PythonDispatcher private val pythonDispatcher: CoroutineDispatcher,
    ) {
        private val startMutex = Mutex()
        private val json = Json { encodeDefaults = true }

        @Volatile
        private var started: Boolean = false

        /** Directory that holds updatable engine packages, e.g. `filesDir/engines`. */
        public val enginesDir: File get() = File(context.filesDir, "engines").apply { mkdirs() }

        /** Directory of the active yt-dlp package, which lives outside the APK (§37). */
        public val ytDlpDir: File get() = File(enginesDir, "python-libs/ytdlp/active")

        /** Starts the interpreter once and configures its paths. */
        public suspend fun ensureStarted(): HydraResult<Unit> =
            withContext(pythonDispatcher) {
                startMutex.withLock {
                    if (started && Python.isStarted()) return@withLock HydraResult.Success(Unit)
                    runCatching {
                        if (!Python.isStarted()) {
                            Python.start(AndroidPlatform(context))
                        }
                        val api = Python.getInstance().getModule("hydra_bridge.api")
                        api.callAttr("configure", pathsJson())
                        started = true
                        Timber.i("Python started: %s", api.callAttr("version").toString().take(120))
                    }.fold(
                        onSuccess = { HydraResult.Success(Unit) },
                        onFailure = { throwable ->
                            Timber.e(throwable, "Python failed to start")
                            HydraResult.Failure(
                                HydraError(
                                    code = ErrorCode.PYTHON_ERROR,
                                    message = "The bundled Python runtime could not start.",
                                    retryable = false,
                                    action = ErrorAction.REPORT,
                                    raw = throwable.stackTraceToString(),
                                ),
                            )
                        },
                    )
                }
            }

        /** The started interpreter. Call [ensureStarted] first. */
        public fun python(): Python = Python.getInstance()

        private fun pathsJson(): String {
            val home = File(context.filesDir, "python-home").apply { mkdirs() }
            val tmp = File(context.cacheDir, "python-tmp").apply { mkdirs() }
            val cache = File(context.filesDir, "python-cache").apply { mkdirs() }
            val payload =
                buildJsonObject {
                    put("enginesDir", enginesDir.absolutePath)
                    put("ytdlpDir", ytDlpDir.absolutePath)
                    put("home", home.absolutePath)
                    put("tmp", tmp.absolutePath)
                    put("cache", cache.absolutePath)
                    put("cacert", File(home, "cacert.pem").absolutePath)
                    put("sitePackages", File(enginesDir, "python-libs/site-packages").absolutePath)
                }
            return json.encodeToString(
                kotlinx.serialization.json.JsonObject
                    .serializer(),
                payload,
            )
        }
    }
