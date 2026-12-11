package app.hydra.feature.queue

import androidx.lifecycle.viewModelScope
import app.hydra.core.domain.usecase.CancelJobUseCase
import app.hydra.core.domain.usecase.DeleteJobsUseCase
import app.hydra.core.domain.usecase.ObserveQueueUseCase
import app.hydra.core.domain.usecase.ObserveSettingsUseCase
import app.hydra.core.domain.usecase.PauseJobUseCase
import app.hydra.core.domain.usecase.ResumeJobUseCase
import app.hydra.core.domain.usecase.RetryJobUseCase
import app.hydra.core.domain.usecase.UpdateSettingUseCase
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.JobState
import app.hydra.core.model.SettingsDefaults
import app.hydra.core.ui.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Queue filter chips (§24.3). */
public enum class QueueFilter {
    ALL,
    ACTIVE,
    QUEUED,
    PAUSED,
    FAILED,
}

/** Queue state. */
public data class QueueUiState(
    val jobs: List<DownloadJob> = emptyList(),
    val filter: QueueFilter = QueueFilter.ALL,
    val maxParallel: Int = 2,
    val selectedIds: Set<Long> = emptySet(),
    val showParallelDialog: Boolean = false,
) {
    /** Jobs matching the active filter. */
    public val visible: List<DownloadJob>
        get() =
            when (filter) {
                QueueFilter.ALL -> {
                    jobs
                }

                QueueFilter.ACTIVE -> {
                    jobs.filter { it.state.isActive }
                }

                QueueFilter.QUEUED -> {
                    jobs.filter { it.state == JobState.QUEUED }
                }

                QueueFilter.PAUSED -> {
                    jobs.filter {
                        it.state == JobState.PAUSED || it.state == JobState.WAITING_FOR_NETWORK
                    }
                }

                QueueFilter.FAILED -> {
                    jobs.filter { it.state == JobState.FAILED }
                }
            }
}

/** Queue intents. */
public sealed interface QueueEvent {
    public data class FilterChanged(
        val filter: QueueFilter,
    ) : QueueEvent

    public data class Toggle(
        val job: DownloadJob,
    ) : QueueEvent

    public data class Cancel(
        val id: Long,
    ) : QueueEvent

    public data class Retry(
        val id: Long,
    ) : QueueEvent

    public data class Select(
        val id: Long,
        val selected: Boolean,
    ) : QueueEvent

    public data object PauseAll : QueueEvent

    public data object ResumeAll : QueueEvent

    public data object ClearFinished : QueueEvent

    public data object ShowParallelDialog : QueueEvent

    public data object DismissParallelDialog : QueueEvent

    public data class MaxParallelChanged(
        val value: Int,
    ) : QueueEvent
}

/** Queue effects. */
public sealed interface QueueEffect {
    public data class Message(
        val text: String,
    ) : QueueEffect
}

/** Queue control (§24.3). */
@HiltViewModel
public class QueueViewModel
    @Inject
    constructor(
        observeQueue: ObserveQueueUseCase,
        observeSettings: ObserveSettingsUseCase,
        private val pauseJob: PauseJobUseCase,
        private val resumeJob: ResumeJobUseCase,
        private val cancelJob: CancelJobUseCase,
        private val retryJob: RetryJobUseCase,
        private val deleteJobs: DeleteJobsUseCase,
        private val updateSetting: UpdateSettingUseCase,
    ) : MviViewModel<QueueUiState, QueueEvent, QueueEffect>(QueueUiState()) {
        init {
            observeQueue()
                .onEach { jobs -> reduce { copy(jobs = jobs) } }
                .launchIn(viewModelScope)
            observeSettings()
                .onEach { settings -> reduce { copy(maxParallel = settings.maxParallel) } }
                .launchIn(viewModelScope)
        }

        override fun onEvent(event: QueueEvent) {
            when (event) {
                is QueueEvent.FilterChanged -> {
                    reduce { copy(filter = event.filter) }
                }

                is QueueEvent.Toggle -> {
                    toggle(event.job)
                }

                is QueueEvent.Cancel -> {
                    viewModelScope.launch { cancelJob(event.id) }
                }

                is QueueEvent.Retry -> {
                    viewModelScope.launch { retryJob(event.id) }
                }

                is QueueEvent.Select -> {
                    reduce {
                        val next = selectedIds.toMutableSet()
                        if (event.selected) next.add(event.id) else next.remove(event.id)
                        copy(selectedIds = next)
                    }
                }

                QueueEvent.PauseAll -> {
                    viewModelScope.launch {
                        state.value.jobs
                            .filter { it.state.isActive || it.state == JobState.QUEUED }
                            .forEach { pauseJob(it.id) }
                        emit(QueueEffect.Message("Queue paused"))
                    }
                }

                QueueEvent.ResumeAll -> {
                    viewModelScope.launch {
                        state.value.jobs
                            .filter { it.state == JobState.PAUSED || it.state == JobState.FAILED }
                            .forEach { resumeJob(it.id) }
                        emit(QueueEffect.Message("Queue resumed"))
                    }
                }

                QueueEvent.ClearFinished -> {
                    viewModelScope.launch {
                        val finished =
                            state.value.jobs
                                .filter { it.state.isTerminal }
                                .map { it.id }
                        deleteJobs(finished)
                        emit(QueueEffect.Message("${finished.size} finished jobs cleared"))
                    }
                }

                QueueEvent.ShowParallelDialog -> {
                    reduce { copy(showParallelDialog = true) }
                }

                QueueEvent.DismissParallelDialog -> {
                    reduce { copy(showParallelDialog = false) }
                }

                is QueueEvent.MaxParallelChanged -> {
                    val value = event.value.coerceIn(SettingsDefaults.MAX_PARALLEL_RANGE)
                    viewModelScope.launch {
                        updateSetting { it.copy(maxParallel = value) }
                        reduce { copy(showParallelDialog = false) }
                    }
                }
            }
        }

        private fun toggle(job: DownloadJob) {
            viewModelScope.launch {
                when {
                    job.state.isActive || job.state == JobState.QUEUED -> pauseJob(job.id)
                    job.state == JobState.FAILED || job.state == JobState.CANCELLED -> retryJob(job.id)
                    else -> resumeJob(job.id)
                }
            }
        }
    }
