package app.hydra.feature.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hydra.core.designsystem.component.DownloadItemCard
import app.hydra.core.designsystem.component.EmptyState
import app.hydra.core.designsystem.component.FormatChip
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.ui.component.JobStatusChip
import app.hydra.core.ui.format.Formatters

/** Queue monitoring and control (§24.3). */
@Composable
public fun QueueRoute(
    onOpenDetail: (Long) -> Unit,
    viewModel: QueueViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            if (effect is QueueEffect.Message) snackbar.showSnackbar(effect.text)
        }
    }
    QueueScreen(
        state = state,
        snackbarHostState = snackbar,
        onEvent = viewModel::onEvent,
        onOpenDetail = onOpenDetail,
    )
}

/** Stateless Queue. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun QueueScreen(
    state: QueueUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (QueueEvent) -> Unit,
    onOpenDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = {
            HydraTopBar(title = "Queue") {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Queue actions")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Pause all") },
                        onClick = {
                            menuOpen = false
                            onEvent(QueueEvent.PauseAll)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Resume all") },
                        onClick = {
                            menuOpen = false
                            onEvent(QueueEvent.ResumeAll)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Retry failed") },
                        onClick = {
                            menuOpen = false
                            onEvent(QueueEvent.ResumeAll)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Clear finished") },
                        onClick = {
                            menuOpen = false
                            onEvent(QueueEvent.ClearFinished)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Max parallel downloads") },
                        onClick = {
                            menuOpen = false
                            onEvent(QueueEvent.ShowParallelDialog)
                        },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.padding(horizontal = HydraSpacing.lg, vertical = HydraSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
            ) {
                QueueFilter.entries.forEach { filter ->
                    FormatChip(
                        label = filter.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = state.filter == filter,
                        onClick = { onEvent(QueueEvent.FilterChanged(filter)) },
                    )
                }
            }
            if (state.visible.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.PlaylistAdd,
                    title = "Nothing in the queue",
                    message = "Downloads you start appear here with live progress.",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(HydraSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
                ) {
                    items(state.visible, key = { it.id }) { job ->
                        DownloadItemCard(
                            job = job,
                            subtitle =
                                buildString {
                                    append(Formatters.percent(job.progressBytes, job.totalBytes))
                                    if (job.speedBps > 0) append(" · ").append(Formatters.speed(job.speedBps))
                                    job.etaSeconds?.let { append(" · ").append(Formatters.eta(it)) }
                                },
                            onClick = { onOpenDetail(job.id) },
                            onToggle = { onEvent(QueueEvent.Toggle(job)) },
                            selected = job.id in state.selectedIds,
                            onLongClick = { onEvent(QueueEvent.Select(job.id, job.id !in state.selectedIds)) },
                        )
                        JobStatusChip(state = job.state, pauseReason = job.pauseReason)
                    }
                }
            }
        }
    }

    if (state.showParallelDialog) {
        AlertDialog(
            onDismissRequest = { onEvent(QueueEvent.DismissParallelDialog) },
            title = { Text("Concurrent downloads") },
            text = { Text("Between 1 and 5. Currently ${state.maxParallel}.") },
            confirmButton = {
                TextButton(onClick = { onEvent(QueueEvent.DismissParallelDialog) }) { Text("Close") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(HydraSpacing.sm)) {
                    TextButton(onClick = { onEvent(QueueEvent.MaxParallelChanged(state.maxParallel - 1)) }) {
                        Text("−")
                    }
                    TextButton(onClick = { onEvent(QueueEvent.MaxParallelChanged(state.maxParallel + 1)) }) {
                        Text("+")
                    }
                }
            },
        )
    }
}
