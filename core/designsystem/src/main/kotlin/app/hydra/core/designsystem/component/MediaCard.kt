package app.hydra.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import app.hydra.core.designsystem.theme.HydraRadius
import app.hydra.core.designsystem.theme.HydraSizes
import app.hydra.core.designsystem.theme.HydraSpacing
import coil3.compose.AsyncImage

/**
 * Thumbnail + title + meta card (§22.2).
 *
 * States: normal, selected, disabled. The thumbnail is sized explicitly so Coil never decodes a
 * full-resolution image into a list row.
 */
@Composable
public fun MediaCard(
    title: String,
    meta: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    trailing: @Composable (() -> Unit)? = null,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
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
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .width(HydraSizes.thumbnailWidth)
                        .height(HydraSizes.thumbnailHeight)
                        .clip(
                            androidx.compose.foundation.shape
                                .RoundedCornerShape(HydraRadius.small),
                        ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            trailing?.invoke()
        }
    }
}

/** Compact thumbnail used by queue and history rows. */
@Composable
public fun HydraThumbnail(
    url: String?,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp = HydraSizes.thumbnailWidth,
    height: androidx.compose.ui.unit.Dp = HydraSizes.thumbnailHeight,
) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
            modifier
                .size(width = width, height = height)
                .clip(
                    androidx.compose.foundation.shape
                        .RoundedCornerShape(HydraRadius.small),
                ),
    )
}
