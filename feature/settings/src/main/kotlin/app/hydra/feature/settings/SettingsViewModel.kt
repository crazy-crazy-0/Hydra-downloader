package app.hydra.feature.settings

import androidx.lifecycle.viewModelScope
import app.hydra.core.domain.usecase.ObserveSettingsUseCase
import app.hydra.core.domain.usecase.UpdateSettingUseCase
import app.hydra.core.model.HydraSettings
import app.hydra.core.model.ThemeMode
import app.hydra.core.ui.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Settings state. */
public data class SettingsUiState(
    val settings: HydraSettings = HydraSettings(),
    val isLoading: Boolean = true,
)

/** Settings intents. */
public sealed interface SettingsEvent {
    public data class Update(
        val transform: (HydraSettings) -> HydraSettings,
    ) : SettingsEvent

    public data class SetTheme(
        val mode: ThemeMode,
    ) : SettingsEvent

    public data object ToggleClipboardDetection : SettingsEvent

    public data object ClearClipboardDetection : SettingsEvent
}

/** Settings effects. */
public sealed interface SettingsEffect {
    public data class Message(
        val text: String,
    ) : SettingsEffect
}

/** Settings backed by DataStore (§24.5, §56). */
@HiltViewModel
public class SettingsViewModel
    @Inject
    constructor(
        observeSettings: ObserveSettingsUseCase,
        private val updateSetting: UpdateSettingUseCase,
    ) : MviViewModel<SettingsUiState, SettingsEvent, SettingsEffect>(SettingsUiState()) {
        init {
            observeSettings()
                .onEach { settings -> reduce { copy(settings = settings, isLoading = false) } }
                .launchIn(viewModelScope)
        }

        override fun onEvent(event: SettingsEvent) {
            when (event) {
                is SettingsEvent.Update -> {
                    viewModelScope.launch { updateSetting(event.transform) }
                }

                is SettingsEvent.SetTheme -> {
                    viewModelScope.launch {
                        updateSetting { it.copy(theme = event.mode, amoled = event.mode == ThemeMode.AMOLED) }
                    }
                }

                SettingsEvent.ToggleClipboardDetection -> {
                    viewModelScope.launch {
                        updateSetting { it.copy(clipboardDetect = !it.clipboardDetect) }
                    }
                }

                SettingsEvent.ClearClipboardDetection -> {
                    Unit
                }
            }
        }
    }
