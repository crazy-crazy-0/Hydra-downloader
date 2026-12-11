package app.hydra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.model.HydraSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Supplies the theme settings to the single activity (§29). */
@HiltViewModel
public class MainViewModel
    @Inject
    constructor(
        settingsRepository: SettingsRepository,
    ) : ViewModel() {
        public val settings: StateFlow<HydraSettings> =
            settingsRepository.settings.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HydraSettings(),
            )
    }
