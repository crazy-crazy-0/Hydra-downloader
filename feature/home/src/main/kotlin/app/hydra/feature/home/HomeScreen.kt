package app.hydra.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hydra.core.designsystem.component.DownloadItemCard
import app.hydra.core.designsystem.component.EmptyState
import app.hydra.core.designsystem.component.ErrorCard
import app.hydra.core.designsystem.component.FormatChip
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.component.UrlInputField
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.Preset
import app.hydra.core.ui.component.SectionHeader
import app.hydra.core.ui.format.Formatters

/** Entry point for new downloads (§24.1). */
@Composable
public fun HomeRoute(
    onNavigateToPreview: (String) -> Unit,
    onNavigateToQueue: () -> Unit,
    prefillUrl: String? = null,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(prefillUrl) {
        if (!prefillUrl.isNullOrBlank()) {
            viewModel.onEvent(HomeEvent.InputChanged(prefillUrl))
            viewModel.onEvent(HomeEvent.Analyze)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.NavigateToPreview -> onNavigateToPreview(effect.url)
                is HomeEffect.ShowError -> snackbarHostState.showSnackbar(effect.error.message)
            }
        }
    }

    HomeScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onEvent = viewModel::onEvent,
        onOpenQueue = onNavigateToQueue,
    )
}

/** Stateless Home. Previews and screenshot tests drive this directly. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun HomeScreen(
    state: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (HomeEvent) -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { HydraTopBar(title = "Hydra") },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            contentPadding = PaddingValues(bottom = HydraSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = HydraSpacing.lg)) {
                    UrlInputField(
                        value = state.input,
                        onValueChange = { onEvent(HomeEvent.InputChanged(it)) },
                        onPaste = { onEvent(HomeEvent.PasteRequested) },
                        isError = state.error != null,
                        isLoading = state.isResolving,
                        errorMessage = state.error?.message,
                        onGo = { onEvent(HomeEvent.Analyze) },
                    )
                    Row(
                        modifier = Modifier.padding(top = HydraSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
                    ) {
                        Preset.entries.filter { it != Preset.CUSTOM }.forEach { preset ->
                            FormatChip(
                                label = preset.label(),
                                selected = state.selectedPreset == preset,
                                onClick = { onEvent(HomeEvent.PresetSelected(preset)) },
                            )
                        }
                    }
                    Button(
                        onClick = { onEvent(HomeEvent.Analyze) },
                        enabled = state.urlValid && !state.isResolving,
                        modifier = Modifier.padding(top = HydraSpacing.md),
                    ) {
                        if (state.isResolving) {
                            CircularProgressIndicator(
                                modifier =
                                    Modifier
                                        .padding(end = HydraSpacing.sm)
                                        .size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                        Text("Analyze")
                    }
                }
            }

            if (state.error != null) {
                item {
                    ErrorCard(
                        error = state.error,
                        onAction = { onEvent(HomeEvent.ErrorDismissed) },
                        onDismiss = { onEvent(HomeEvent.ErrorDismissed) },
                        modifier = Modifier.padding(horizontal = HydraSpacing.lg),
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Active downloads",
                    actionLabel = if (state.active.isNotEmpty()) "See all" else null,
                    onAction = onOpenQueue,
                )
            }

            if (state.active.isEmpty() && state.recent.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.Download,
                        title = "Nothing downloading",
                        message = "Paste a link to get started.",
                    )
                }
            }

            items(state.active, key = { it.id }) { job ->
                DownloadItemCard(
                    job = job,
                    subtitle =
                        "${Formatters.percent(job.progressBytes, job.totalBytes)} · " +
                            Formatters.speed(job.speedBps),
                    onClick = onOpenQueue,
                    onToggle = onOpenQueue,
                    modifier = Modifier.padding(horizontal = HydraSpacing.lg),
                )
            }

            if (state.recent.isNotEmpty()) {
                item { SectionHeader(title = "Recent") }
                items(state.recent, key = { it.id }) { job ->
                    DownloadItemCard(
                        job = job,
                        subtitle = Formatters.dateTime(job.updatedAt),
                        onClick = onOpenQueue,
                        onToggle = onOpenQueue,
                        modifier = Modifier.padding(horizontal = HydraSpacing.lg),
                    )
                }
            }
        }
    }
}

private fun Preset.label(): String =
    when (this) {
        Preset.BEST -> "Best"
        Preset.P1080 -> "1080p"
        Preset.P720 -> "720p"
        Preset.MP3 -> "MP3"
        Preset.AUDIO_BEST -> "Audio best"
        Preset.CUSTOM -> "Custom"
    }
