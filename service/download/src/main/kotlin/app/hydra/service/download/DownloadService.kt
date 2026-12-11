package app.hydra.service.download

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import app.hydra.core.domain.repository.JobRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Foreground service that owns active transfers (§48).
 *
 * `dataSync` type, `exported=false`. The notification is posted immediately in `onStartCommand`,
 * and the service stops itself 30 s after the queue goes idle (§17.3).
 */
@AndroidEntryPoint
public class DownloadService : Service() {
    @Inject
    public lateinit var queueManager: QueueManager

    @Inject
    public lateinit var jobRepository: JobRepository

    @Inject
    public lateinit var notifier: Notifier

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var idleWatcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notifier.createChannels()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val notification = notifier.buildOngoing(emptyList())
        ServiceCompat.startForeground(
            this,
            Notifier.ONGOING_NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
        queueManager.start()
        watchIdle()
        return START_STICKY
    }

    /**
     * Android 15+ may time out a `dataSync` service; the platform calls `onTimeout`, and the queue
     * is checkpointed so the work resumes through WorkManager (§17.3, §63).
     */
    override fun onTimeout(startId: Int) {
        Timber.w("DownloadService timed out; checkpointing")
        scope.launch {
            jobRepository
                .observeAll()
                .first()
                .filter { it.state.isActive }
                .forEach {
                    jobRepository.updateState(
                        it.id,
                        app.hydra.core.model.JobState.PAUSED,
                        app.hydra.core.model.PauseReason.RESUME_PENDING,
                    )
                }
            ResumeDownloadsWorker.enqueue(applicationContext)
            stopSelf()
        }
    }

    private fun watchIdle() {
        idleWatcher?.cancel()
        idleWatcher =
            scope.launch {
                while (true) {
                    delay(IDLE_CHECK_MS)
                    if (!queueManager.hasActiveJobs) {
                        stopSelf()
                        return@launch
                    }
                }
            }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    public companion object {
        private const val IDLE_CHECK_MS = 30_000L

        /** Starts the service for a new job. */
        public fun start(context: android.content.Context) {
            val intent = Intent(context, DownloadService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
