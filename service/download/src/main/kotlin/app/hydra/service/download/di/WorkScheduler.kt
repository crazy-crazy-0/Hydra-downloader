package app.hydra.service.download.di

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.hydra.service.download.CleanupWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Schedules the periodic cleanup worker at app start (§48). */
@Singleton
public class WorkScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        /** Idempotent: KEEP means a second start does not reset the schedule. */
        public fun schedule() {
            val request =
                PeriodicWorkRequestBuilder<CleanupWorker>(12, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
                    .build()
            runCatching {
                WorkManager
                    .getInstance(context)
                    .enqueueUniquePeriodicWork("hydra-cleanup", ExistingPeriodicWorkPolicy.KEEP, request)
            }.onFailure { Timber.w(it, "Could not schedule cleanup") }
        }
    }
