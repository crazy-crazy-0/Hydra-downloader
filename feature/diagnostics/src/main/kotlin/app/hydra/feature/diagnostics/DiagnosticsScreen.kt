package app.hydra.feature.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.theme.HydraSpacing

/** Engine versions and the offline self-test (§59). */
@Composable
public fun DiagnosticsRoute(
    onBack: () -> Unit,
    viewModel: DiagnosticsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            if (effect is DiagnosticsEffect.Message) snackbar.showSnackbar(effect.text)
        }
    }
    DiagnosticsScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, snackbarHostState = snackbar)
}

/** Stateless Diagnostics. */
@Composable
public fun DiagnosticsScreen(
    state: DiagnosticsUiState,
    onEvent: (DiagnosticsEvent) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            HydraTopBar(title = "Diagnostics", onBack = onBack) {
                TextButton(onClick = { onEvent(DiagnosticsEvent.ExportLogs) }) { Text("Export logs") }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(HydraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
        ) {
            item {
                Card {
                    Column(modifier = Modifier.padding(HydraSpacing.md)) {
                        Text("Engines", style = MaterialTheme.typography.titleSmall)
                        val versions = state.versions
                        if (versions == null) {
                            Text(
                                text =
                                    if (state.demoMode) {
                                        "Demo mode: the Python bridge is not started."
                                    } else {
                                        "Bridge not initialised."
                                    },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        } else {
                            Text("Bridge API ${versions.bridgeApi}", style = MaterialTheme.typography.bodySmall)
                            Text("Python ${versions.python}", style = MaterialTheme.typography.bodySmall)
                            Text("yt-dlp ${versions.ytDlp}", style = MaterialTheme.typography.bodySmall)
                            Text("${versions.extractors} extractors", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Button(onClick = { onEvent(DiagnosticsEvent.RunSelfTest) }, enabled = !state.isRunning) {
                    Text(if (state.isRunning) "Running…" else "Run self-test")
                }
            }
            items(state.steps, key = { it.name }) { step ->
                Row(
                    modifier = Modifier.padding(vertical = HydraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
                ) {
                    Icon(
                        imageVector = if (step.passed) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = if (step.passed) "Passed" else "Failed",
                        tint =
                            if (step.passed) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                    )
                    Column {
                        Text(text = step.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
