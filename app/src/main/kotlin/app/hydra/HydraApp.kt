package app.hydra

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import app.hydra.service.download.Notifier
import app.hydra.service.download.di.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import javax.inject.Inject

/**
 * Application entry point (§17.1).
 *
 * `onCreate` does DI-adjacent work only: logging, notification channels, worker scheduling and the
 * crash recorder. Nothing here touches the network or the interpreter (§65).
 */
@HiltAndroidApp
public class HydraApp :
    Application(),
    Configuration.Provider {
    @Inject
    public lateinit var workerFactory: HiltWorkerFactory

    @Inject
    public lateinit var notifier: Notifier

    @Inject
    public lateinit var workScheduler: WorkScheduler

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(workerFactory)
                .setMinimumLoggingLevel(if (BuildConfig.DEBUG) android.util.Log.DEBUG else android.util.Log.INFO)
                .build()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        installCrashRecorder()
        notifier.createChannels()
        workScheduler.schedule()
    }

    /** Writes a crash record so the next start can offer "Export crash report" (§64). */
    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val dir = File(filesDir, "crash").apply { mkdirs() }
                val file = File(dir, "crash-${System.currentTimeMillis()}.txt")
                PrintWriter(file).use { writer ->
                    writer.println("thread=${thread.name}")
                    writer.println("version=${BuildConfig.VERSION_NAME}")
                    throwable.printStackTrace(writer)
                }
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
