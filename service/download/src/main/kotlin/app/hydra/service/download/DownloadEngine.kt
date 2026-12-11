package app.hydra.service.download

import android.content.Context
import app.hydra.core.common.IoDispatcher
import app.hydra.core.domain.repository.AuthRepository
import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason
import app.hydra.engine.python.PythonBridge
import app.hydra.engine.ytdlp.ErrorClassifier
import app.hydra.engine.ytdlp.YtDlpJobBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs one job to completion (§45).
 *
 * In demo mode it simulates progress so the queue, notifications and history can be exercised
 * without an installed engine. Otherwise it hands the job to the bridge and consumes its events
 * through a channel — the callback arrives on a Python thread, so it must not touch the database.
 */
@Singleton
public class DownloadEngine
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val jobRepository: JobRepository,
        private val settingsRepository: SettingsRepository,
        private val authRepository: AuthRepository,
        private val bridge: PythonBridge,
        private val notifier: Notifier,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) {
        private val json = Json { ignoreUnknownKeys = true }

        /** Executes [job]; returns when the job reaches a terminal or paused state. */
        public suspend fun execute(job: DownloadJob) {
            val settings = settingsRepository.settings.first()
            jobRepository.updateState(job.id, JobState.DOWNLOADING, null)
            jobRepository.appendEvent(job.id, "start", job.url)
            val outcome = if (settings.demoMode) simulate(job) else runBridge(job)
            when (outcome) {
                Outcome.COMPLETED -> {
                    jobRepository.updateState(job.id, JobState.COMPLETED, null)
                    notifier.notifyCompleted(job, null)
                }

                Outcome.PAUSED -> {
                    jobRepository.updateState(job.id, JobState.PAUSED, PauseReason.USER)
                }

                Outcome.CANCELLED -> {
                    jobRepository.updateState(job.id, JobState.CANCELLED, null)
                }

                is Outcome.Failed -> {
                    jobRepository.updateState(job.id, JobState.FAILED, null)
                    notifier.notifyFailed(job, outcome.error.message)
                }
            }
        }

        private suspend fun simulate(job: DownloadJob): Outcome {
            val total = job.totalBytes ?: DEMO_TOTAL_BYTES
            var written = job.progressBytes
            while (written < total) {
                when (jobRepository.get(job.id)?.state) {
                    JobState.PAUSED -> return Outcome.PAUSED
                    JobState.CANCELLED -> return Outcome.CANCELLED
                    else -> Unit
                }
                written = (written + DEMO_CHUNK_BYTES).coerceAtMost(total)
                jobRepository.updateProgress(job.id, written, total, DEMO_SPEED, 12)
                delay(DEMO_TICK_MS)
            }
            jobRepository.updateProgress(job.id, total, total, 0, null)
            return Outcome.COMPLETED
        }

        private suspend fun runBridge(job: DownloadJob): Outcome =
            withContext(ioDispatcher) {
                val workDir = File(context.filesDir, "downloads/${job.id}").apply { mkdirs() }
                val cookies = authRepository.cookieFileFor(job.url)
                val payload = YtDlpJobBuilder.jobJson(job.request, workDir.absolutePath)
                val events = Channel<String>(Channel.UNLIMITED)

                val started =
                    bridge.startDownload(payload) { eventJson ->
                        // Runs on a Python thread: hand the event over and return immediately.
                        events.trySend(eventJson)
                    }
                if (cookies != null) File(cookies).delete()
                if (started is HydraResult.Failure) {
                    events.close()
                    return@withContext Outcome.Failed(started.error)
                }

                val outcome =
                    withTimeoutOrNull(BRIDGE_TIMEOUT_MS) {
                        for (eventJson in events) {
                            val event =
                                runCatching { json.parseToJsonElement(eventJson).jsonObject }.getOrNull()
                                    ?: continue
                            when (event["t"]?.jsonPrimitive?.content) {
                                "progress" -> {
                                    val bytes = event["bytes"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
                                    val total = event["total"]?.jsonPrimitive?.content?.toLongOrNull()
                                    val speed = event["speed"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
                                    val eta = event["eta"]?.jsonPrimitive?.content?.toLongOrNull()
                                    jobRepository.updateProgress(job.id, bytes, total, speed, eta)
                                }

                                "stage" -> {
                                    jobRepository.appendEvent(
                                        job.id,
                                        "stage",
                                        event["name"]?.jsonPrimitive?.content.orEmpty(),
                                    )
                                }

                                "done" -> {
                                    return@withTimeoutOrNull Outcome.COMPLETED
                                }

                                "error" -> {
                                    val code = event["code"]?.jsonPrimitive?.content
                                    val message = event["message"]?.jsonPrimitive?.content
                                    val error = ErrorClassifier.classify(code, message)
                                    return@withTimeoutOrNull if (code ==
                                        "CANCELLED"
                                    ) {
                                        Outcome.CANCELLED
                                    } else {
                                        Outcome.Failed(error)
                                    }
                                }
                            }
                        }
                        null
                    }
                events.close()
                outcome ?: Outcome.Failed(
                    HydraError(
                        code = app.hydra.core.model.ErrorCode.NETWORK_UNAVAILABLE,
                        message = "The engine stopped reporting progress.",
                        retryable = true,
                    ),
                )
            }

        private sealed interface Outcome {
            data object COMPLETED : Outcome

            data object PAUSED : Outcome

            data object CANCELLED : Outcome

            data class Failed(
                val error: HydraError,
            ) : Outcome
        }

        private companion object {
            const val DEMO_TOTAL_BYTES = 48_000_000L
            const val DEMO_CHUNK_BYTES = 1_200_000L
            const val DEMO_SPEED = 3_400_000L
            const val DEMO_TICK_MS = 400L
            const val BRIDGE_TIMEOUT_MS = 60L * 60 * 1000
        }
    }
