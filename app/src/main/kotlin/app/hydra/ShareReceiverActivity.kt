package app.hydra

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import timber.log.Timber

/**
 * Entry point for `ACTION_SEND` text and `ACTION_VIEW` http(s) links (§17.1, FR-IN-03/04).
 *
 * It extracts the first URL and forwards it to [MainActivity], so the share sheet never opens a
 * second task with its own back stack.
 */
public class ShareReceiverActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = extractUrl(intent)
        if (url != null) {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_URL, url)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        } else {
            Timber.w("Share intent had no URL: %s", intent?.action)
        }
        finish()
    }

    private fun extractUrl(intent: Intent?): String? {
        if (intent == null) return null
        val text =
            when (intent.action) {
                Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
                Intent.ACTION_VIEW -> intent.dataString
                else -> null
            }
        return text?.let { URL_PATTERN.find(it)?.value }
    }

    private companion object {
        val URL_PATTERN = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
    }
}
