package app.hydra.service.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/** Handles the notification actions from §49 through immutable PendingIntents. */
@AndroidEntryPoint
public class NotificationActionReceiver : BroadcastReceiver() {
    @Inject
    public lateinit var jobRepository: JobRepository

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val pending = goAsync()
        val jobId = intent.getLongExtra(Notifier.EXTRA_JOB_ID, -1L)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Notifier.ACTION_PAUSE_ALL -> {
                        jobRepository.observeAll().first().forEach { job ->
                            if (job.state.isActive || job.state == JobState.QUEUED) {
                                jobRepository.updateState(job.id, JobState.PAUSED, PauseReason.USER)
                            }
                        }
                    }

                    Notifier.ACTION_CANCEL_ALL -> {
                        jobRepository.observeAll().first().forEach { job ->
                            if (!job.state.isTerminal) {
                                jobRepository.updateState(job.id, JobState.CANCELLED, null)
                            }
                        }
                    }

                    Notifier.ACTION_RETRY -> {
                        if (jobId > 0) {
                            jobRepository.incrementRetry(jobId)
                            jobRepository.updateState(jobId, JobState.QUEUED, null)
                            DownloadService.start(context)
                        }
                    }

                    else -> {
                        Timber.w("Unknown notification action %s", intent.action)
                    }
                }
            } catch (throwable: Throwable) {
                Timber.e(throwable, "Notification action failed")
            } finally {
                pending.finish()
            }
        }
    }
}
