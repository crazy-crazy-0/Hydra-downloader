package app.hydra.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.hydra.core.designsystem.theme.HydraSizes

/**
 * Overall job progress (§22.2).
 *
 * With several merged streams yt-dlp reports per-stream progress; the queue passes the aggregated
 * fraction, or null while the total is unknown (indeterminate).
 */
@Composable
public fun ProgressBarSegmented(
    fraction: Float?,
    modifier: Modifier = Modifier,
    contentDescription: String = "Download progress",
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { this.contentDescription = contentDescription },
    ) {
        if (fraction == null) {
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(HydraSizes.progressHeight),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        } else {
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(HydraSizes.progressHeight),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}
