package app.hydra.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import app.hydra.core.designsystem.component.EmptyState
import app.hydra.core.designsystem.component.FormatChip
import app.hydra.core.designsystem.component.HydraThumbnail
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.HistorySort
import app.hydra.core.model.HistoryStatus
import app.hydra.core.ui.format.Formatters

/** Archived downloads (§24.4). */
@Composable
public fun HistoryRoute(
    onOpenDetail: (Long) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            if (effect is HistoryEffect.Message) snackbar.showSnackbar(effect.text)
        }
    }
    HistoryScreen(
        state = state,
        viewModel = viewModel,
        snackbarHostState = snackbar,
        onOpenDetail = onOpenDetail,
    )
}

/** Stateless History list. */
@Composable
public fun HistoryScreen(
    state: HistoryUiState,
    viewModel: HistoryViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paged = viewModel.items.collectAsLazyPagingItems()
    Scaffold(
        modifier = modifier,
        topBar = { HydraTopBar(title = "History") },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { viewModel.onEvent(HistoryEvent.QueryChanged(it)) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HydraSpacing.lg),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Search title, uploader or site") },
            )
            Row(
                modifier = Modifier.padding(horizontal = HydraSpacing.lg, vertical = HydraSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
            ) {
                HistoryStatus.entries.forEach { status ->
                    FormatChip(
                        label = status.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = state.status == status,
                        onClick = {
                            viewModel.onEvent(
                                HistoryEvent.StatusFilterChanged(if (state.status == status) null else status),
                            )
                        },
                    )
                }
                FormatChip(
                    label = "Newest",
                    selected = state.sort == HistorySort.NEWEST,
                    onClick = { viewModel.onEvent(HistoryEvent.SortChanged(HistorySort.NEWEST)) },
                )
            }
            if (paged.itemCount == 0) {
                EmptyState(
                    icon = Icons.Default.History,
                    title = "No history yet",
                    message = "Completed and failed downloads are archived here.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
                ) {
                    items(paged.itemCount) { index ->
                        val item = paged[index] ?: return@items
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HydraSpacing.lg, vertical = HydraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HydraSpacing.md),
                        ) {
                            HydraThumbnail(url = item.thumbPath)
                            Column(
                                modifier = Modifier.weight(1f).padding(vertical = HydraSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text =
                                        "${item.uploader} · ${item.site} · " +
                                            Formatters.dateTime(item.completedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(onClick = { onOpenDetail(item.id) }) { Text("Open") }
                        }
                    }
                }
            }
        }
    }
}
