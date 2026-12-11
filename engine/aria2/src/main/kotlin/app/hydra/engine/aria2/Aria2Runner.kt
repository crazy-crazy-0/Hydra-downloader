package app.hydra.engine.aria2

import android.content.Context
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Starts and stops the bundled aria2 daemon (§41).
 *
 * The daemon binds to loopback with a per-session RPC secret and is stopped when no aria2 job is
 * active.
 */
@Singleton
public class Aria2Runner
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private var process: Process? = null

        /** Secret the RPC client must present. Rotates on every start. */
        @Volatile
        public var secret: String = ""
            private set

        /** Starts aria2 if it is not running. */
        public fun ensureStarted(): HydraResult<Unit> {
            val running = process?.isAlive == true
            if (running) return HydraResult.Success(Unit)
            val binary = File(context.applicationInfo.nativeLibraryDir, "libaria2c.so")
            if (!binary.exists()) {
                return HydraResult.Failure(
                    HydraError(
                        code = ErrorCode.ENGINE_INCOMPATIBLE,
                        message = "aria2 is not included in this build.",
                        retryable = false,
                        action = ErrorAction.NONE,
                    ),
                )
            }
            return runCatching {
                secret =
                    ByteArray(16)
                        .also { SecureRandom().nextBytes(it) }
                        .joinToString("") { byte -> "%02x".format(byte) }
                val session = File(context.cacheDir, "aria2.session")
                process =
                    ProcessBuilder(
                        binary.absolutePath,
                        "--enable-rpc=true",
                        "--rpc-listen-all=false",
                        "--rpc-listen-port=6800",
                        "--rpc-secret=$secret",
                        "--dir=${context.filesDir.absolutePath}",
                        "--save-session=${session.absolutePath}",
                        "--input-file=${session.absolutePath}",
                        "--save-session-interval=30",
                        "--continue=true",
                        "--quiet=true",
                    ).start()
                HydraResult.Success(Unit)
            }.getOrElse { throwable ->
                Timber.e(throwable, "aria2 failed to start")
                HydraResult.Failure(
                    HydraError(
                        code = ErrorCode.ENGINE_INCOMPATIBLE,
                        message = "aria2 could not start.",
                        retryable = true,
                        action = ErrorAction.REPORT,
                        raw = throwable.stackTraceToString(),
                    ),
                )
            }
        }

        /** Stops the daemon, saving the session. */
        public fun stop() {
            runCatching { process?.destroy() }
            process = null
            secret = ""
        }
    }
