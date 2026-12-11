package app.hydra.service.download

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Moves jobs left in a running state back to QUEUED after a crash, reboot or service timeout
 * (§63, §64), then starts the service again.
 */
@HiltWorker
public class ResumeDownloadsWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val jobRepository: JobRepository,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val jobs = jobRepository.nextRunnable(limit = 100)
            val interrupted =
                jobs.filter {
                    it.state == JobState.QUEUED || it.pauseReason == PauseReason.RESUME_PENDING
                }
            interrupted.forEach { job ->
                jobRepository.updateState(job.id, JobState.QUEUED, null)
                jobRepository.appendEvent(job.id, "resume", "recovered after interruption")
            }
            if (interrupted.isNotEmpty()) {
                DownloadService.start(applicationContext)
            }
            return Result.success(workDataOf("resumed" to interrupted.size))
        }

        public companion object {
            private const val UNIQUE_NAME = "hydra-resume-downloads"

            /** Enqueues the resume work, replacing any earlier request. */
            public fun enqueue(context: Context) {
                val request = OneTimeWorkRequestBuilder<ResumeDownloadsWorker>().build()
                WorkManager
                    .getInstance(context)
                    .enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.REPLACE, request)
            }
        }
    }
