package app.hydra.feature.updates

import androidx.lifecycle.viewModelScope
import app.hydra.core.domain.usecase.CheckUpdatesUseCase
import app.hydra.core.domain.usecase.InstallUpdateUseCase
import app.hydra.core.domain.usecase.ObserveEngineInstallsUseCase
import app.hydra.core.domain.usecase.RollbackEngineUseCase
import app.hydra.core.model.EngineInstall
import app.hydra.core.model.EngineModule
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.UpdateInfo
import app.hydra.core.ui.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Update Center state. */
public data class UpdatesUiState(
    val updates: List<UpdateInfo> = emptyList(),
    val installs: List<EngineInstall> = emptyList(),
    val isChecking: Boolean = false,
    val busyModule: EngineModule? = null,
    val error: HydraError? = null,
    val message: String? = null,
)

/** Update Center intents. */
public sealed interface UpdatesEvent {
    public data object Check : UpdatesEvent

    public data class Install(
        val module: EngineModule,
        val version: String,
    ) : UpdatesEvent

    public data class Rollback(
        val module: EngineModule,
    ) : UpdatesEvent

    public data object ErrorDismissed : UpdatesEvent
}

/** Update Center effects. */
public sealed interface UpdatesEffect {
    public data class Message(
        val text: String,
    ) : UpdatesEffect
}

/** Engine updates, installs and rollback (§43, §60). */
@HiltViewModel
public class UpdatesViewModel
    @Inject
    constructor(
        private val checkUpdates: CheckUpdatesUseCase,
        private val installUpdate: InstallUpdateUseCase,
        private val rollbackEngine: RollbackEngineUseCase,
        observeEngineInstalls: ObserveEngineInstallsUseCase,
    ) : MviViewModel<UpdatesUiState, UpdatesEvent, UpdatesEffect>(UpdatesUiState()) {
        init {
            observeEngineInstalls()
                .onEach { installs -> reduce { copy(installs = installs) } }
                .launchIn(viewModelScope)
            onEvent(UpdatesEvent.Check)
        }

        override fun onEvent(event: UpdatesEvent) {
            when (event) {
                UpdatesEvent.Check -> check()
                is UpdatesEvent.Install -> install(event.module, event.version)
                is UpdatesEvent.Rollback -> rollback(event.module)
                UpdatesEvent.ErrorDismissed -> reduce { copy(error = null) }
            }
        }

        private fun check() {
            reduce { copy(isChecking = true, error = null) }
            viewModelScope.launch {
                when (val result = checkUpdates()) {
                    is HydraResult.Success -> reduce { copy(isChecking = false, updates = result.value) }
                    is HydraResult.Failure -> reduce { copy(isChecking = false, error = result.error) }
                }
            }
        }

        private fun install(
            module: EngineModule,
            version: String,
        ) {
            reduce { copy(busyModule = module) }
            viewModelScope.launch {
                val result = installUpdate(module, version)
                reduce { copy(busyModule = null) }
                when (result) {
                    is HydraResult.Success -> emit(UpdatesEffect.Message("$module $version installed"))
                    is HydraResult.Failure -> reduce { copy(error = result.error) }
                }
                check()
            }
        }

        private fun rollback(module: EngineModule) {
            reduce { copy(busyModule = module) }
            viewModelScope.launch {
                val result = rollbackEngine(module)
                reduce { copy(busyModule = null) }
                when (result) {
                    is HydraResult.Success -> emit(UpdatesEffect.Message("$module rolled back"))
                    is HydraResult.Failure -> reduce { copy(error = result.error) }
                }
            }
        }
    }
