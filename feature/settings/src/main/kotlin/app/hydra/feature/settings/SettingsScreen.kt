package app.hydra.feature.settings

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.component.SettingLinkRow
import app.hydra.core.designsystem.component.SettingSwitchRow
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.ThemeMode

/** Grouped settings list (§24.5). */
@Composable
public fun SettingsRoute(
    onOpenAccounts: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenAccounts = onOpenAccounts,
        onOpenStorage = onOpenStorage,
        onOpenDownloads = onOpenDownloads,
        onOpenAdvanced = onOpenAdvanced,
        onOpenUpdates = onOpenUpdates,
        onOpenDiagnostics = onOpenDiagnostics,
        onOpenAbout = onOpenAbout,
    )
}

/** Stateless settings list. */
@Composable
public fun SettingsScreen(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { HydraTopBar(title = "Settings") },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SectionLabel("Downloads")
            SettingLinkRow(
                title = "Download options",
                subtitle = "${state.settings.maxParallel} parallel · ${state.settings.retries} retries",
                onClick = onOpenDownloads,
            )
            SettingSwitchRow(
                title = "Use aria2",
                subtitle = "External downloader for direct HTTP transfers",
                checked = state.settings.useAria2,
                onCheckedChange = { enabled -> onEvent(SettingsEvent.Update { it.copy(useAria2 = enabled) }) },
            )

            HorizontalDivider()
            SectionLabel("Storage")
            SettingLinkRow(
                title = "Folders and naming",
                subtitle = state.settings.filenameTemplate,
                onClick = onOpenStorage,
            )

            HorizontalDivider()
            SectionLabel("Media")
            SettingSwitchRow(
                title = "Embed metadata",
                subtitle = null,
                checked = state.settings.embedMetadata,
                onCheckedChange = { enabled -> onEvent(SettingsEvent.Update { it.copy(embedMetadata = enabled) }) },
            )
            SettingSwitchRow(
                title = "Embed thumbnail",
                subtitle = null,
                checked = state.settings.embedThumbnail,
                onCheckedChange = { enabled -> onEvent(SettingsEvent.Update { it.copy(embedThumbnail = enabled) }) },
            )

            HorizontalDivider()
            SectionLabel("Accounts")
            SettingLinkRow(
                title = "Cookies and logins",
                subtitle = "Encrypted at rest, never uploaded",
                onClick = onOpenAccounts,
            )

            HorizontalDivider()
            SectionLabel("Appearance")
            SettingLinkRow(
                title = "Theme",
                subtitle =
                    state.settings.theme.name
                        .lowercase()
                        .replaceFirstChar { it.uppercase() },
                onClick = { onEvent(SettingsEvent.SetTheme(nextTheme(state.settings.theme))) },
            )
            SettingSwitchRow(
                title = "Dynamic colour",
                subtitle = "Use the system wallpaper palette on Android 12+",
                checked = state.settings.dynamicColor,
                onCheckedChange = { enabled -> onEvent(SettingsEvent.Update { it.copy(dynamicColor = enabled) }) },
            )

            HorizontalDivider()
            SectionLabel("Privacy")
            SettingSwitchRow(
                title = "Detect links in the clipboard",
                subtitle = "Shows a prompt when a link is copied",
                checked = state.settings.clipboardDetect,
                onCheckedChange = { onEvent(SettingsEvent.ToggleClipboardDetection) },
            )

            HorizontalDivider()
            SectionLabel("Maintenance")
            SettingLinkRow(title = "Update Center", subtitle = null, onClick = onOpenUpdates)
            SettingLinkRow(title = "Diagnostics", subtitle = null, onClick = onOpenDiagnostics)
            SettingLinkRow(title = "Advanced", subtitle = null, onClick = onOpenAdvanced)
            SettingLinkRow(title = "About and licences", subtitle = null, onClick = onOpenAbout)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = HydraSpacing.lg, top = HydraSpacing.lg, bottom = HydraSpacing.xs),
    )
}

private fun nextTheme(current: ThemeMode): ThemeMode =
    when (current) {
        ThemeMode.SYSTEM -> ThemeMode.LIGHT
        ThemeMode.LIGHT -> ThemeMode.DARK
        ThemeMode.DARK -> ThemeMode.AMOLED
        ThemeMode.AMOLED -> ThemeMode.SYSTEM
    }
