package app.hydra.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.hydra.core.domain.usecase.ObserveQueueUseCase
import app.hydra.core.domain.usecase.ObserveSettingsUseCase
import app.hydra.core.domain.usecase.ResolveUseCase
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.Preset
import app.hydra.core.ui.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/** State of the Home screen (§24.1). */
public data class HomeUiState(
    val input: String = "",
    val urlValid: Boolean = false,
    val isResolving: Boolean = false,
    val clipboardUrl: String? = null,
    val active: List<DownloadJob> = emptyList(),
    val recent: List<DownloadJob> = emptyList(),
    val selectedPreset: Preset = Preset.BEST,
    val error: HydraError? = null,
)

/** Intents from Home. */
public sealed interface HomeEvent {
    public data class InputChanged(
        val value: String,
    ) : HomeEvent

    public data object Analyze : HomeEvent

    public data class PresetSelected(
        val preset: Preset,
    ) : HomeEvent

    public data object PasteRequested : HomeEvent

    public data object ClipboardDismissed : HomeEvent

    public data object ErrorDismissed : HomeEvent
}

/** One-shot effects from Home. */
public sealed interface HomeEffect {
    public data class NavigateToPreview(
        val url: String,
    ) : HomeEffect

    public data class ShowError(
        val error: HydraError,
    ) : HomeEffect
}

/** Home: URL intake and a glance at active downloads. */
@HiltViewModel
public class HomeViewModel
    @Inject
    constructor(
        private val resolveUseCase: ResolveUseCase,
        observeQueue: ObserveQueueUseCase,
        observeSettings: ObserveSettingsUseCase,
        private val savedStateHandle: SavedStateHandle,
    ) : MviViewModel<HomeUiState, HomeEvent, HomeEffect>(
            HomeUiState(input = savedStateHandle[KEY_INPUT] ?: ""),
        ) {
        init {
            observeQueue()
                .onEach { jobs ->
                    reduce {
                        copy(
                            active = jobs.filter { it.state.isActive }.take(3),
                            recent = jobs.filter { it.state.isTerminal }.take(5),
                        )
                    }
                }.launchIn(viewModelScope)

            observeSettings()
                .onEach { settings -> reduce { copy(selectedPreset = settings.defaultPreset) } }
                .launchIn(viewModelScope)
        }

        override fun onEvent(event: HomeEvent) {
            when (event) {
                is HomeEvent.InputChanged -> {
                    savedStateHandle[KEY_INPUT] = event.value
                    reduce {
                        copy(
                            input = event.value,
                            urlValid = ResolveUseCase.URL_PATTERN.matches(event.value.trim()),
                            error = null,
                        )
                    }
                }

                HomeEvent.Analyze -> {
                    analyze()
                }

                is HomeEvent.PresetSelected -> {
                    reduce { copy(selectedPreset = event.preset) }
                }

                HomeEvent.PasteRequested -> {
                    Unit
                }

                HomeEvent.ClipboardDismissed -> {
                    reduce { copy(clipboardUrl = null) }
                }

                HomeEvent.ErrorDismissed -> {
                    reduce { copy(error = null) }
                }
            }
        }

        private fun analyze() {
            val url = state.value.input.trim()
            if (!ResolveUseCase.URL_PATTERN.matches(url)) {
                reduce {
                    copy(
                        error =
                            HydraError(
                                code = app.hydra.core.model.ErrorCode.UNSUPPORTED_URL,
                                message = "Enter a valid link that starts with http or https.",
                                retryable = false,
                            ),
                    )
                }
                return
            }
            reduce { copy(isResolving = true, error = null) }
            viewModelScope.launch {
                when (val result = resolveUseCase(url)) {
                    is HydraResult.Success -> {
                        reduce { copy(isResolving = false) }
                        emit(HomeEffect.NavigateToPreview(url))
                    }

                    is HydraResult.Failure -> {
                        reduce { copy(isResolving = false, error = result.error) }
                        emit(HomeEffect.ShowError(result.error))
                    }
                }
            }
        }

        private companion object {
            const val KEY_INPUT = "home_input"
        }
    }
