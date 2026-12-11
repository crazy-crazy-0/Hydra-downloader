package app.hydra.service.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import timber.log.Timber

/** Re-queues interrupted work after a reboot (§48, §64). */
public class BootReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        Timber.i("Boot completed; scheduling resume")
        ResumeDownloadsWorker.enqueue(context)
    }
}
