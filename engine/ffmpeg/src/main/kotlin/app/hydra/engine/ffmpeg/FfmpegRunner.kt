package app.hydra.engine.ffmpeg

import android.content.Context
import app.hydra.core.common.IoDispatcher
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Result of one FFmpeg/FFprobe invocation. */
public data class ProcessResult(
    val exitCode: Int,
    val output: String,
)

/**
 * Runs the bundled FFmpeg and FFprobe binaries (§40).
 *
 * Android 10+ forbids executing files from app data, so both binaries ship as `lib*.so` and are
 * started from `nativeLibraryDir` (TR-09).
 */
@Singleton
public class FfmpegRunner
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) {
        /** Absolute path of the bundled binary, or null when the ABI build omitted it. */
        public fun binaryPath(name: String): File? {
            val candidate = File(context.applicationInfo.nativeLibraryDir, "lib$name.so")
            return candidate.takeIf { it.exists() }
        }

        /** Runs ffmpeg with [args]. */
        public suspend fun run(args: List<String>): HydraResult<ProcessResult> = execute("ffmpeg", args)

        /** Runs ffprobe with [args]. */
        public suspend fun probe(args: List<String>): HydraResult<ProcessResult> = execute("ffprobe", args)

        private suspend fun execute(
            name: String,
            args: List<String>,
        ): HydraResult<ProcessResult> =
            withContext(ioDispatcher) {
                val binary =
                    binaryPath(name)
                        ?: return@withContext HydraResult.Failure(
                            HydraError(
                                code = ErrorCode.FFMPEG_FAILED,
                                message = "$name is missing from this build.",
                                retryable = false,
                                action = ErrorAction.UPDATE_ENGINE,
                            ),
                        )
                runCatching {
                    val process =
                        ProcessBuilder(listOf(binary.absolutePath) + args)
                            .redirectErrorStream(true)
                            .start()
                    val output = process.inputStream.bufferedReader().use { it.readText() }
                    val exit = process.waitFor()
                    ProcessResult(exitCode = exit, output = output)
                }.fold(
                    onSuccess = { result ->
                        if (result.exitCode == 0) {
                            HydraResult.Success(result)
                        } else {
                            Timber.w("%s exited %d", name, result.exitCode)
                            HydraResult.Failure(
                                HydraError(
                                    code = ErrorCode.FFMPEG_FAILED,
                                    message = "$name failed with exit code ${result.exitCode}.",
                                    retryable = true,
                                    action = ErrorAction.RETRY,
                                    raw = result.output.takeLast(2_000),
                                ),
                            )
                        }
                    },
                    onFailure = { throwable ->
                        HydraResult.Failure(
                            HydraError(
                                code = ErrorCode.FFMPEG_FAILED,
                                message = throwable.message ?: "$name could not start.",
                                retryable = true,
                                action = ErrorAction.RETRY,
                                raw = throwable.stackTraceToString(),
                            ),
                        )
                    },
                )
            }
    }
