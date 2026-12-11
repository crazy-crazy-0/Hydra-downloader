package app.hydra.feature.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import app.hydra.core.domain.usecase.GetJobLogTailUseCase
import app.hydra.core.domain.usecase.ObserveJobUseCase
import app.hydra.core.model.DownloadJob
import app.hydra.core.ui.format.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Detail for one job: state, format plan, output path and the log tail (§24.3). */
@HiltViewModel
public class JobDetailViewModel
    @Inject
    constructor(
        observeJob: ObserveJobUseCase,
        private val getJobLogTail: GetJobLogTailUseCase,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val jobId: Long = savedStateHandle.get<Long>("id") ?: 0L

        public val job: StateFlow<DownloadJob?> =
            observeJob(jobId).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null,
            )

        private val _log = MutableStateFlow<List<String>>(emptyList())

        /** Last 200 log lines, newest first. */
        public val log: StateFlow<List<String>> = _log

        init {
            viewModelScope.launch { _log.value = getJobLogTail(jobId) }
        }
    }

/** Stateless job detail. */
@Composable
public fun JobDetailRoute(
    onBack: () -> Unit,
    viewModel: JobDetailViewModel = hiltViewModel(),
) {
    val job by viewModel.job.collectAsStateWithLifecycle()
    val log by viewModel.log.collectAsStateWithLifecycle()
    Scaffold(topBar = { HydraTopBar(title = "Job", onBack = onBack) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(HydraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
        ) {
            val current = job
            if (current == null) {
                Text("This job is no longer in the queue.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(current.title.ifBlank { current.url }, style = MaterialTheme.typography.titleLarge)
                Text(
                    text =
                        "${current.state.name.lowercase()} · " +
                            Formatters.percent(current.progressBytes, current.totalBytes) + " · " +
                            Formatters.bytes(current.progressBytes) + " / " + Formatters.bytes(current.totalBytes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Format: ${current.request.effectiveFormatSelector}", style = MaterialTheme.typography.bodySmall)
                Text("Preset: ${current.request.preset.name}", style = MaterialTheme.typography.bodySmall)
                Text("Retries: ${current.retryCount}", style = MaterialTheme.typography.bodySmall)
                current.errorCode?.let { code ->
                    Text("Error: ${code.name}", style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                Text("Log", style = MaterialTheme.typography.titleSmall)
                if (log.isEmpty()) {
                    Text("No events recorded yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    log.forEach { line ->
                        Text(text = line, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
