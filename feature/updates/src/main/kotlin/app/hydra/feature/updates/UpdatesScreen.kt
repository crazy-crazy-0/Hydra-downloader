package app.hydra.feature.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import app.hydra.core.designsystem.component.ErrorCard
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.ui.format.Formatters

/** Update Center (§60). */
@Composable
public fun UpdatesRoute(
    onBack: () -> Unit,
    viewModel: UpdatesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            if (effect is UpdatesEffect.Message) snackbar.showSnackbar(effect.text)
        }
    }
    UpdatesScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, snackbarHostState = snackbar)
}

/** Stateless Update Center. */
@Composable
public fun UpdatesScreen(
    state: UpdatesUiState,
    onEvent: (UpdatesEvent) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            HydraTopBar(title = "Update Center", onBack = onBack) {
                TextButton(onClick = { onEvent(UpdatesEvent.Check) }, enabled = !state.isChecking) {
                    Text("Check")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(HydraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HydraSpacing.sm),
        ) {
            if (state.isChecking) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HydraSpacing.md),
                    ) {
                        CircularProgressIndicator()
                        Text("Checking pinned release sources…")
                    }
                }
            }
            if (state.error != null) {
                item {
                    ErrorCard(
                        error = state.error,
                        onAction = { onEvent(UpdatesEvent.ErrorDismissed) },
                        onDismiss = { onEvent(UpdatesEvent.ErrorDismissed) },
                    )
                }
            }
            items(state.updates, key = { it.module.name + it.version }) { update ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(HydraSpacing.md)) {
                        Text(
                            text = "${update.module.name} ${update.version}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Bridge API ${update.minBridgeApi}+ · ${Formatters.bytes(update.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        update.changelog?.let {
                            Text(text = it, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(HydraSpacing.sm)) {
                            Button(
                                onClick = { onEvent(UpdatesEvent.Install(update.module, update.version)) },
                                enabled = state.busyModule == null,
                            ) { Text("Install") }
                            TextButton(
                                onClick = { onEvent(UpdatesEvent.Rollback(update.module)) },
                                enabled = state.busyModule == null,
                            ) { Text("Roll back") }
                        }
                    }
                }
            }
            item {
                Text(
                    text = "Installed modules",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = HydraSpacing.lg),
                )
            }
            items(state.installs, key = { it.id }) { install ->
                Text(
                    text =
                        "${install.module.name} ${install.version} · ${install.status.name.lowercase()} · " +
                            Formatters.dateTime(install.installedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
