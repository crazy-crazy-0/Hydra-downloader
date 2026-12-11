package app.hydra.service.download

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.hydra.core.database.dao.JobEventDao
import app.hydra.core.database.dao.ResolveCacheDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File

/** Periodic housekeeping: expired cache rows, old events, orphan work directories (§63). */
@HiltWorker
public class CleanupWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val resolveCacheDao: ResolveCacheDao,
        private val jobEventDao: JobEventDao,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val now = System.currentTimeMillis()
            resolveCacheDao.purgeExpired(now)
            jobEventDao.purgeOlderThan(now - EVENT_RETENTION_MS)
            val downloads = File(applicationContext.filesDir, "downloads")
            downloads.listFiles()?.forEach { dir ->
                val hasFiles = dir.listFiles()?.isNotEmpty() == true
                if (!hasFiles) dir.delete()
            }
            return Result.success()
        }

        private companion object {
            const val EVENT_RETENTION_MS = 14L * 24 * 60 * 60 * 1000
        }
    }
