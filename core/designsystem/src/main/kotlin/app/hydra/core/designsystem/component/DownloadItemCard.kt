package app.hydra.core.designsystem.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import app.hydra.core.designsystem.theme.HydraSizes
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.JobState

/**
 * One queue row (§24.3).
 *
 * The trailing action depends on the job state; progress is determinate only when the total size is
 * known, so a live HLS job does not show a fake percentage.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
public fun DownloadItemCard(
    job: DownloadJob,
    subtitle: String,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
            ),
    ) {
        Row(
            modifier = Modifier.padding(HydraSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HydraSpacing.md),
        ) {
            HydraThumbnail(url = job.thumbnailUrl)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.title.ifBlank { job.url },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val fraction = job.fraction
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                } else if (job.state == JobState.DOWNLOADING || job.state == JobState.POST_PROCESSING) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
            IconButton(onClick = onToggle) {
                val (icon, label) =
                    when (job.state) {
                        JobState.DOWNLOADING, JobState.RESOLVING, JobState.POST_PROCESSING -> {
                            Icons.Default.Pause to "Pause ${job.title}"
                        }

                        JobState.FAILED, JobState.CANCELLED -> {
                            Icons.Default.Refresh to "Retry ${job.title}"
                        }

                        else -> {
                            Icons.Default.PlayArrow to "Resume ${job.title}"
                        }
                    }
                Icon(icon, contentDescription = label, modifier = Modifier.size(HydraSizes.touchTarget / 2))
            }
        }
    }
}
