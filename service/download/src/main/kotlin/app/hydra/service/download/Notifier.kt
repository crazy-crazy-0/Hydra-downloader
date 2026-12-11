package app.hydra.service.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.hydra.core.model.DownloadJob
import app.hydra.core.ui.format.Formatters
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notification channels and the ongoing download notification (§49).
 *
 * Updates are throttled to one per second per job; the summary is one grouped notification.
 */
@Singleton
public class Notifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        /** Creates all five channels. Safe to call repeatedly. */
        public fun createChannels() {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channels =
                listOf(
                    NotificationChannel(CHANNEL_ACTIVE, "Active downloads", NotificationManager.IMPORTANCE_LOW),
                    NotificationChannel(CHANNEL_DONE, "Completed", NotificationManager.IMPORTANCE_DEFAULT),
                    NotificationChannel(CHANNEL_FAILED, "Failed", NotificationManager.IMPORTANCE_HIGH),
                    NotificationChannel(CHANNEL_UPDATES, "Updates", NotificationManager.IMPORTANCE_LOW),
                    NotificationChannel(CHANNEL_MISC, "Background status", NotificationManager.IMPORTANCE_MIN),
                )
            channels.forEach { channel ->
                channel.description =
                    when (channel.id) {
                        CHANNEL_ACTIVE -> "Progress for running downloads"
                        CHANNEL_DONE -> "Finished downloads"
                        CHANNEL_FAILED -> "Downloads that need attention"
                        CHANNEL_UPDATES -> "Engine updates"
                        else -> "Service status"
                    }
                manager.createNotificationChannel(channel)
            }
        }

        /** The foreground notification. Must be posted within 5 s of `startForegroundService` (§17.3). */
        public fun buildOngoing(jobs: List<DownloadJob>): Notification {
            val active = jobs.filter { it.state.isActive }
            val first = active.firstOrNull()
            val text =
                when {
                    active.isEmpty() -> {
                        "Waiting for work"
                    }

                    active.size == 1 && first != null -> {
                        "${first.title.ifBlank { "Download" }} · " +
                            "${Formatters.percent(first.progressBytes, first.totalBytes)} · " +
                            Formatters.speed(first.speedBps)
                    }

                    else -> {
                        "${active.size} downloads running"
                    }
                }
            return NotificationCompat
                .Builder(context, CHANNEL_ACTIVE)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("Hydra")
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .addAction(0, "Pause all", action(ACTION_PAUSE_ALL))
                .addAction(0, "Cancel", action(ACTION_CANCEL_ALL))
                .build()
        }

        /** Per-job completion notification. */
        public fun notifyCompleted(
            job: DownloadJob,
            uri: String?,
        ) {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_DONE)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle(job.title.ifBlank { "Download complete" })
                    .setContentText(Formatters.bytes(job.totalBytes))
                    .setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .build()
            runCatching { NotificationManagerCompat.from(context).notify(job.id.toInt(), notification) }
                .onFailure { Timber.w(it, "Could not post completion for %d", job.id) }
            if (uri != null) Timber.i("Published %s", uri)
        }

        /** Per-job failure notification with a retry action. */
        public fun notifyFailed(
            job: DownloadJob,
            message: String,
        ) {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_FAILED)
                    .setSmallIcon(android.R.drawable.stat_notify_error)
                    .setContentTitle(job.title.ifBlank { "Download failed" })
                    .setContentText(message)
                    .setAutoCancel(true)
                    .addAction(0, "Retry", action(ACTION_RETRY, job.id))
                    .build()
            runCatching { NotificationManagerCompat.from(context).notify((job.id + 1000).toInt(), notification) }
                .onFailure { Timber.w(it, "Could not post failure for %d", job.id) }
        }

        /** Removes a job's notifications. */
        public fun cancel(jobId: Long) {
            NotificationManagerCompat.from(context).cancel(jobId.toInt())
            NotificationManagerCompat.from(context).cancel((jobId + 1000).toInt())
        }

        private fun action(
            action: String,
            jobId: Long = -1L,
        ): PendingIntent {
            val intent =
                Intent(context, NotificationActionReceiver::class.java).apply {
                    this.action = action
                    putExtra(EXTRA_JOB_ID, jobId)
                }
            return PendingIntent.getBroadcast(
                context,
                (action + jobId).hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        public companion object {
            public const val CHANNEL_ACTIVE: String = "downloads_active"
            public const val CHANNEL_DONE: String = "downloads_done"
            public const val CHANNEL_FAILED: String = "downloads_failed"
            public const val CHANNEL_UPDATES: String = "updates"
            public const val CHANNEL_MISC: String = "service_misc"

            public const val ACTION_PAUSE_ALL: String = "app.hydra.action.PAUSE_ALL"
            public const val ACTION_CANCEL_ALL: String = "app.hydra.action.CANCEL_ALL"
            public const val ACTION_RETRY: String = "app.hydra.action.RETRY"
            public const val EXTRA_JOB_ID: String = "job_id"

            public const val ONGOING_NOTIFICATION_ID: Int = 1
        }
    }
