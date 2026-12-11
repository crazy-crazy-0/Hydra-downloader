package app.hydra.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.hydra.core.designsystem.theme.HydraRadius
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason

private data class ChipStyle(
    val label: String,
    val container: Color,
    val content: Color,
)

/** Colour-coded state label shared by the queue, history and the job sheet. */
@Composable
public fun JobStatusChip(
    state: JobState,
    pauseReason: PauseReason?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val style =
        when (state) {
            JobState.QUEUED -> {
                ChipStyle("Queued", colors.surfaceVariant, colors.onSurfaceVariant)
            }

            JobState.RESOLVING -> {
                ChipStyle("Resolving", colors.secondaryContainer, colors.onSecondaryContainer)
            }

            JobState.DOWNLOADING -> {
                ChipStyle("Downloading", colors.primaryContainer, colors.onPrimaryContainer)
            }

            JobState.POST_PROCESSING -> {
                ChipStyle("Processing", colors.tertiaryContainer, colors.onTertiaryContainer)
            }

            JobState.PAUSED -> {
                ChipStyle(
                    when (pauseReason) {
                        PauseReason.STORAGE -> "Paused · storage"
                        PauseReason.NETWORK -> "Paused · network"
                        PauseReason.RESUME_PENDING -> "Resume pending"
                        else -> "Paused"
                    },
                    colors.surfaceVariant,
                    colors.onSurfaceVariant,
                )
            }

            JobState.WAITING_FOR_NETWORK -> {
                ChipStyle("Waiting for network", colors.secondaryContainer, colors.onSecondaryContainer)
            }

            JobState.COMPLETED -> {
                ChipStyle("Done", colors.primaryContainer, colors.onPrimaryContainer)
            }

            JobState.FAILED -> {
                ChipStyle("Failed", colors.errorContainer, colors.onErrorContainer)
            }

            JobState.CANCELLED -> {
                ChipStyle("Cancelled", colors.surfaceVariant, colors.onSurfaceVariant)
            }
        }
    Text(
        text = style.label,
        style = MaterialTheme.typography.labelSmall,
        color = style.content,
        modifier =
            modifier
                .background(color = style.container, shape = RoundedCornerShape(HydraRadius.small))
                .padding(horizontal = HydraSpacing.sm, vertical = HydraSpacing.xs),
    )
}
