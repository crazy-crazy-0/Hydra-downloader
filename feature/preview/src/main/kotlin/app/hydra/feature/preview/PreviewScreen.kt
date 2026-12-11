package app.hydra.feature.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hydra.core.designsystem.component.ErrorCard
import app.hydra.core.designsystem.component.FormatChip
import app.hydra.core.designsystem.component.HydraThumbnail
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.component.SettingSwitchRow
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.MediaInfo
import app.hydra.core.model.Preset
import app.hydra.core.ui.format.Formatters

/** Metadata preview and download configuration (§24.2). */
@Composable
public fun PreviewRoute(
    onBack: () -> Unit,
    onEnqueued: () -> Unit,
    viewModel: PreviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            if (effect is PreviewEffect.Enqueued) onEnqueued()
        }
    }
    PreviewScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/** Stateless Preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun PreviewScreen(
    state: PreviewUiState,
    onEvent: (PreviewEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { HydraTopBar(title = "Preview", onBack = onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(HydraSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "≈ ${Formatters.bytes(state.estimatedBytes)}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Button(
                        onClick = { onEvent(PreviewEvent.Download) },
                        enabled = state.media != null && !state.isEnqueuing,
                    ) { Text("Download") }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                state.error != null -> {
                    ErrorCard(
                        error = state.error,
                        onAction = { onEvent(PreviewEvent.Retry) },
                        modifier = Modifier.padding(HydraSpacing.lg),
                    )
                }

                state.media != null -> {
                    PreviewContent(state = state, media = state.media, onEvent = onEvent)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreviewContent(
    state: PreviewUiState,
    media: MediaInfo,
    onEvent: (PreviewEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(HydraSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(HydraSpacing.md),
        ) {
            HydraThumbnail(url = media.thumbnailUrl, width = 120.dp, height = 68.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${media.uploader} · ${Formatters.duration(media.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider()
        TabRow(selectedTabIndex = state.tab.ordinal) {
            PreviewTab.entries.forEach { tab ->
                Tab(
                    selected = state.tab == tab,
                    onClick = { onEvent(PreviewEvent.TabSelected(tab)) },
                    text = { Text(tab.name.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            when (state.tab) {
                PreviewTab.FORMAT -> {
                    item {
                        Column(modifier = Modifier.padding(HydraSpacing.lg)) {
                            SingleChoiceSegmentedButtonRow {
                                SegmentedButton(
                                    selected = !state.audioOnly,
                                    onClick = { onEvent(PreviewEvent.AudioOnlyChanged(false)) },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                ) { Text("Video") }
                                SegmentedButton(
                                    selected = state.audioOnly,
                                    onClick = { onEvent(PreviewEvent.AudioOnlyChanged(true)) },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                ) { Text("Audio") }
                            }
                            Row(
                                modifier = Modifier.padding(top = HydraSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
                            ) {
                                Preset.entries.filter { it != Preset.CUSTOM }.forEach { preset ->
                                    FormatChip(
                                        label = preset.name,
                                        selected = state.preset == preset,
                                        onClick = { onEvent(PreviewEvent.PresetSelected(preset)) },
                                    )
                                }
                            }
                        }
                    }
                    items(media.formats, key = { it.formatId }) { format ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HydraSpacing.lg, vertical = HydraSpacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${format.formatId} · ${format.extension} · ${format.resolution ?: "audio"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = listOfNotNull(format.videoCodec, format.audioCodec).joinToString(" / "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(text = Formatters.bytes(format.sizeBytes), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                PreviewTab.SUBTITLES -> {
                    item {
                        SettingSwitchRow(
                            title = "Include auto-generated subtitles",
                            subtitle = null,
                            checked = state.writeAutoSubtitles,
                            onCheckedChange = { onEvent(PreviewEvent.AutoSubtitlesChanged(it)) },
                        )
                        SettingSwitchRow(
                            title = "Embed subtitles in the video",
                            subtitle = "Requires the selected container to support it",
                            checked = state.embedSubtitles,
                            onCheckedChange = { onEvent(PreviewEvent.EmbedSubtitlesChanged(it)) },
                        )
                    }
                    items(media.subtitles, key = { it.language + it.format }) { track ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HydraSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = track.language in state.selectedSubtitles,
                                onCheckedChange = { onEvent(PreviewEvent.SubtitleToggled(track.language)) },
                            )
                            Text(text = "${track.label} (${track.language})")
                        }
                    }
                }

                PreviewTab.TRIM -> {
                    item {
                        Column(modifier = Modifier.padding(HydraSpacing.lg)) {
                            Text(
                                text =
                                    "Trim ${Formatters.duration(state.trimStartMs)} – " +
                                        Formatters.duration(state.trimEndMs),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text =
                                    "Range selection lands with the FFmpeg milestone; the values below " +
                                        "are already persisted with the request.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SettingSwitchRow(
                                title = "Accurate trim (re-encode)",
                                subtitle = "Slower, frame-accurate",
                                checked = state.accurateTrim,
                                onCheckedChange = { onEvent(PreviewEvent.AccurateTrimChanged(it)) },
                            )
                        }
                    }
                }

                PreviewTab.OPTIONS -> {
                    item {
                        Column {
                            SettingSwitchRow(
                                title = "Embed metadata",
                                subtitle = null,
                                checked = state.embedMetadata,
                                onCheckedChange = { onEvent(PreviewEvent.EmbedMetadataChanged(it)) },
                            )
                            SettingSwitchRow(
                                title = "Embed thumbnail",
                                subtitle = null,
                                checked = state.embedThumbnail,
                                onCheckedChange = { onEvent(PreviewEvent.EmbedThumbnailChanged(it)) },
                            )
                        }
                    }
                }
            }
        }
    }
}
