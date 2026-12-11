package app.hydra.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.domain.usecase.ObserveHistoryItemUseCase
import app.hydra.core.model.HistoryItem
import app.hydra.core.ui.format.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** One archived download (§24.4). */
@HiltViewModel
public class HistoryDetailViewModel
    @Inject
    constructor(
        observeHistoryItem: ObserveHistoryItemUseCase,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val id: Long = savedStateHandle.get<Long>("id") ?: 0L

        public val item: StateFlow<HistoryItem?> =
            observeHistoryItem(id).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null,
            )
    }

/** Detail for one archived download: original URL, format, engines and full options JSON. */
@Composable
public fun HistoryDetailRoute(
    onBack: () -> Unit,
    viewModel: HistoryDetailViewModel = hiltViewModel(),
) {
    val item by viewModel.item.collectAsStateWithLifecycle()
    Scaffold(topBar = { HydraTopBar(title = "Download details", onBack = onBack) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(HydraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
        ) {
            val current = item
            if (current == null) {
                Text("Loading…", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(current.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${current.uploader} · ${current.site}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DetailRow("Completed", Formatters.dateTime(current.completedAt))
                DetailRow("Status", current.status.name.lowercase())
                DetailRow("Size", Formatters.bytes(current.sizeBytes))
                DetailRow("Duration", Formatters.duration(current.durationMs))
                DetailRow("Source", current.url)
                DetailRow("File", current.primaryUri ?: "—")
                DetailRow("Engines", current.engineVersionsJson ?: "—")
                DetailRow("Options", current.optionsJson ?: "—")
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
