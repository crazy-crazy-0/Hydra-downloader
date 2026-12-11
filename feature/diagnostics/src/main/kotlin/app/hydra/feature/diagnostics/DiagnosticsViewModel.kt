package app.hydra.feature.diagnostics

import androidx.lifecycle.viewModelScope
import app.hydra.core.domain.usecase.GetEngineVersionsUseCase
import app.hydra.core.domain.usecase.ObserveSettingsUseCase
import app.hydra.core.domain.usecase.RunSelfTestUseCase
import app.hydra.core.model.EngineVersions
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.SelfTestStep
import app.hydra.core.ui.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Diagnostics state. */
public data class DiagnosticsUiState(
    val versions: EngineVersions? = null,
    val steps: List<SelfTestStep> = emptyList(),
    val isRunning: Boolean = false,
    val error: HydraError? = null,
    val demoMode: Boolean = false,
)

/** Diagnostics intents. */
public sealed interface DiagnosticsEvent {
    public data object RunSelfTest : DiagnosticsEvent

    public data object Refresh : DiagnosticsEvent

    public data object ExportLogs : DiagnosticsEvent
}

/** Diagnostics effects. */
public sealed interface DiagnosticsEffect {
    public data class Message(
        val text: String,
    ) : DiagnosticsEffect
}

/** Engine versions, self-test and log export (§59). */
@HiltViewModel
public class DiagnosticsViewModel
    @Inject
    constructor(
        private val getEngineVersions: GetEngineVersionsUseCase,
        private val runSelfTest: RunSelfTestUseCase,
        observeSettings: ObserveSettingsUseCase,
    ) : MviViewModel<DiagnosticsUiState, DiagnosticsEvent, DiagnosticsEffect>(DiagnosticsUiState()) {
        init {
            viewModelScope.launch {
                val settings = observeSettings().first()
                reduce { copy(demoMode = settings.demoMode) }
            }
            refresh()
        }

        override fun onEvent(event: DiagnosticsEvent) {
            when (event) {
                DiagnosticsEvent.RunSelfTest -> {
                    selfTest()
                }

                DiagnosticsEvent.Refresh -> {
                    refresh()
                }

                DiagnosticsEvent.ExportLogs -> {
                    emit(
                        DiagnosticsEffect.Message("Log export is wired in the hardening milestone (§61)."),
                    )
                }
            }
        }

        private fun refresh() {
            viewModelScope.launch {
                when (val result = getEngineVersions()) {
                    is HydraResult.Success -> reduce { copy(versions = result.value, error = null) }
                    is HydraResult.Failure -> reduce { copy(error = result.error) }
                }
            }
        }

        private fun selfTest() {
            reduce { copy(isRunning = true) }
            viewModelScope.launch {
                when (val result = runSelfTest()) {
                    is HydraResult.Success -> reduce { copy(isRunning = false, steps = result.value) }
                    is HydraResult.Failure -> reduce { copy(isRunning = false, error = result.error) }
                }
            }
        }
    }
