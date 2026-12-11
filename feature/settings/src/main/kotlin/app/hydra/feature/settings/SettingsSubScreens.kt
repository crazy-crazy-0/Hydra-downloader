package app.hydra.feature.settings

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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hydra.core.designsystem.component.HydraTopBar
import app.hydra.core.designsystem.component.SettingLinkRow
import app.hydra.core.designsystem.component.SettingSliderRow
import app.hydra.core.designsystem.component.SettingSwitchRow
import app.hydra.core.designsystem.theme.HydraSpacing
import app.hydra.core.model.NetworkPolicy
import app.hydra.core.model.SettingsDefaults

/** Accounts: cookie import and login capture (§24.5). */
@Composable
public fun AccountsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { HydraTopBar(title = "Accounts", onBack = onBack) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text =
                    "Cookies are stored in the Android Keystore-encrypted vault and are only read by " +
                        "yt-dlp for the site you requested.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(HydraSpacing.lg),
            )
            SettingLinkRow(
                title = "Import Netscape cookie file",
                subtitle = "Pick a cookies.txt exported from your browser",
                onClick = { },
            )
            SettingLinkRow(
                title = "Sign in with the in-app browser",
                subtitle = "Captures cookies for age-restricted or private content",
                onClick = { },
            )
            SettingLinkRow(
                title = "Clear all cookies",
                subtitle = null,
                onClick = { },
            )
        }
    }
}

/** Storage: destinations and naming (§24.5). */
@Composable
public fun StorageSettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { HydraTopBar(title = "Storage", onBack = onBack) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingLinkRow(
                title = "Video folder",
                subtitle = state.settings.videoDestination ?: "Movies/Hydra",
                onClick = { },
            )
            SettingLinkRow(
                title = "Audio folder",
                subtitle = state.settings.audioDestination ?: "Music/Hydra",
                onClick = { },
            )
            SettingLinkRow(
                title = "Filename template",
                subtitle = state.settings.filenameTemplate,
                onClick = { },
            )
            SettingSwitchRow(
                title = "Ask before overwriting",
                subtitle = "Otherwise colliding files are auto-renamed",
                checked = state.settings.collisionPolicy.name == "OVERWRITE",
                onCheckedChange = { overwrite ->
                    viewModel.onEvent(
                        SettingsEvent.Update {
                            it.copy(
                                collisionPolicy =
                                    if (overwrite) {
                                        app.hydra.core.model.CollisionPolicy.OVERWRITE
                                    } else {
                                        app.hydra.core.model.CollisionPolicy.RENAME
                                    },
                            )
                        },
                    )
                },
            )
        }
    }
}

/** Slider bounds for the parallelism setting. */
private val PARALLEL_RANGE: ClosedFloatingPointRange<Float> =
    SettingsDefaults.MAX_PARALLEL_RANGE.first.toFloat()..SettingsDefaults.MAX_PARALLEL_RANGE.last.toFloat()

/** Download options: parallelism, retries, network policy (§24.5). */
@Composable
public fun DownloadOptionsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { HydraTopBar(title = "Download options", onBack = onBack) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingSliderRow(
                title = "Parallel downloads",
                valueLabel = state.settings.maxParallel.toString(),
                value = state.settings.maxParallel.toFloat(),
                range = PARALLEL_RANGE,
                steps = SettingsDefaults.MAX_PARALLEL_RANGE.last - SettingsDefaults.MAX_PARALLEL_RANGE.first - 1,
                onValueChange = { value ->
                    viewModel.onEvent(SettingsEvent.Update { it.copy(maxParallel = value.toInt()) })
                },
            )
            SettingSliderRow(
                title = "Retries",
                valueLabel = state.settings.retries.toString(),
                value = state.settings.retries.toFloat(),
                range = 0f..10f,
                steps = 9,
                onValueChange = { value ->
                    viewModel.onEvent(SettingsEvent.Update { it.copy(retries = value.toInt()) })
                },
            )
            SettingSwitchRow(
                title = "Download only on unmetered networks",
                subtitle = "Jobs wait for Wi-Fi instead of failing",
                checked = state.settings.networkPolicy == NetworkPolicy.WIFI_ONLY,
                onCheckedChange = { wifiOnly ->
                    viewModel.onEvent(
                        SettingsEvent.Update {
                            it.copy(networkPolicy = if (wifiOnly) NetworkPolicy.WIFI_ONLY else NetworkPolicy.ANY)
                        },
                    )
                },
            )
        }
    }
}

/** Advanced: proxy, extra args, reset (§24.5). */
@Composable
public fun AdvancedSettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { HydraTopBar(title = "Advanced", onBack = onBack) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingLinkRow(
                title = "Proxy",
                subtitle = state.settings.proxy ?: "Not set",
                onClick = { },
            )
            SettingSwitchRow(
                title = "Demo mode",
                subtitle = "Sample metadata and simulated progress, no engine calls",
                checked = state.settings.demoMode,
                onCheckedChange = { enabled ->
                    viewModel.onEvent(SettingsEvent.Update { it.copy(demoMode = enabled) })
                },
            )
            SettingSwitchRow(
                title = "Check for engine updates automatically",
                subtitle = null,
                checked = state.settings.autoUpdateCheck,
                onCheckedChange = { enabled ->
                    viewModel.onEvent(SettingsEvent.Update { it.copy(autoUpdateCheck = enabled) })
                },
            )
            SettingLinkRow(title = "Reset all settings", subtitle = null, onClick = { })
        }
    }
}

/** About, licences and the copyright notice required by BR-06. */
@Composable
public fun AboutRoute(onBack: () -> Unit) {
    Scaffold(topBar = { HydraTopBar(title = "About", onBack = onBack) }) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(HydraSpacing.lg),
        ) {
            Text(text = "Hydra Downloader", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Version 1.0.0 · No accounts, no telemetry, no server.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    "Bundled engines: yt-dlp (Unlicense), FFmpeg (LGPL build), aria2 (GPL-2.0, optional " +
                        "module), CPython (PSF licence).",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = HydraSpacing.md),
            )
            Text(
                text =
                    "You are responsible for complying with copyright law and with the terms of the " +
                        "sites you download from.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = HydraSpacing.md),
            )
        }
    }
}
