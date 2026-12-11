package app.hydra.service.download

import app.hydra.core.common.QueueDispatcher
import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.JobState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps up to `maxParallel` jobs running (§46).
 *
 * All mutations happen on the queue dispatcher under a mutex, so a pause-all racing with a job
 * completion cannot start a job that was just stopped.
 */
@Singleton
public class QueueManager
    @Inject
    constructor(
        private val jobRepository: JobRepository,
        private val settingsRepository: SettingsRepository,
        private val engine: DownloadEngine,
        @QueueDispatcher private val queueDispatcher: CoroutineDispatcher,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + queueDispatcher)
        private val mutex = Mutex()
        private val running = mutableMapOf<Long, Job>()

        /** True while at least one job is running. */
        public val hasActiveJobs: Boolean
            get() = running.isNotEmpty()

        /** Starts draining the queue. Safe to call repeatedly. */
        public fun start() {
            scope.launch { drain() }
        }

        /** Pauses everything that is running and stops scheduling. */
        public suspend fun pauseAll() =
            mutex.withLock {
                running.values.forEach { it.cancel() }
                running.clear()
                jobRepository
                    .observeAll()
                    .first()
                    .filter { it.state == JobState.DOWNLOADING || it.state == JobState.QUEUED }
                    .forEach {
                        jobRepository.updateState(
                            it.id,
                            JobState.PAUSED,
                            app.hydra.core.model.PauseReason.USER,
                        )
                    }
            }

        /** Schedules as many runnable jobs as the parallelism setting allows. */
        private suspend fun drain() {
            while (scope.isActive) {
                val settings = settingsRepository.settings.first()
                mutex.withLock {
                    running.entries.removeAll { it.value.isCompleted }
                    val free = (settings.maxParallel - running.size).coerceAtLeast(0)
                    if (free > 0) {
                        jobRepository.nextRunnable(free).forEach { job -> launchJob(job) }
                    }
                }
                delay(POLL_INTERVAL_MS)
            }
        }

        private fun launchJob(job: DownloadJob) {
            if (running.containsKey(job.id)) return
            running[job.id] =
                scope.launch {
                    try {
                        engine.execute(job)
                    } catch (cancellation: kotlinx.coroutines.CancellationException) {
                        throw cancellation
                    } catch (throwable: Throwable) {
                        Timber.e(throwable, "Job %d crashed", job.id)
                        jobRepository.updateState(job.id, JobState.FAILED, null)
                    } finally {
                        mutex.withLock { running.remove(job.id) }
                    }
                }
        }

        private companion object {
            const val POLL_INTERVAL_MS = 1_000L
        }
    }
