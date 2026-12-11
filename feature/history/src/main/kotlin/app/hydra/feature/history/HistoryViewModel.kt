package app.hydra.feature.history

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import app.hydra.core.domain.usecase.DeleteHistoryUseCase
import app.hydra.core.domain.usecase.ObserveHistoryUseCase
import app.hydra.core.model.HistoryFilter
import app.hydra.core.model.HistoryItem
import app.hydra.core.model.HistorySort
import app.hydra.core.model.HistoryStatus
import app.hydra.core.ui.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/** History state (the paged list is exposed separately). */
public data class HistoryUiState(
    val query: String = "",
    val status: HistoryStatus? = null,
    val sort: HistorySort = HistorySort.NEWEST,
    val selectedIds: Set<Long> = emptySet(),
)

/** History intents. */
public sealed interface HistoryEvent {
    public data class QueryChanged(
        val query: String,
    ) : HistoryEvent

    public data class StatusFilterChanged(
        val status: HistoryStatus?,
    ) : HistoryEvent

    public data class SortChanged(
        val sort: HistorySort,
    ) : HistoryEvent

    public data class Select(
        val id: Long,
        val selected: Boolean,
    ) : HistoryEvent

    public data class Delete(
        val ids: List<Long>,
        val deleteFiles: Boolean,
    ) : HistoryEvent

    public data object ClearSelection : HistoryEvent
}

/** History effects. */
public sealed interface HistoryEffect {
    public data class Message(
        val text: String,
    ) : HistoryEffect
}

/** Archived downloads with search, filter, sort and paging (§24.4). */
@HiltViewModel
public class HistoryViewModel
    @Inject
    constructor(
        private val observeHistory: ObserveHistoryUseCase,
        private val deleteHistory: DeleteHistoryUseCase,
    ) : MviViewModel<HistoryUiState, HistoryEvent, HistoryEffect>(HistoryUiState()) {
        private val filter = MutableStateFlow(HistoryFilter())

        /** Paged rows. Cached in the ViewModel so a configuration change does not refetch. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val items: Flow<PagingData<HistoryItem>> =
            filter
                .flatMapLatest { observeHistory(it) }
                .cachedIn(viewModelScope)

        override fun onEvent(event: HistoryEvent) {
            when (event) {
                is HistoryEvent.QueryChanged -> {
                    reduce { copy(query = event.query) }
                    publishFilter()
                }

                is HistoryEvent.StatusFilterChanged -> {
                    reduce { copy(status = event.status) }
                    publishFilter()
                }

                is HistoryEvent.SortChanged -> {
                    reduce { copy(sort = event.sort) }
                    publishFilter()
                }

                is HistoryEvent.Select -> {
                    reduce {
                        val next = selectedIds.toMutableSet()
                        if (event.selected) next.add(event.id) else next.remove(event.id)
                        copy(selectedIds = next)
                    }
                }

                is HistoryEvent.Delete -> {
                    viewModelScope.launch {
                        deleteHistory(event.ids, event.deleteFiles)
                        reduce { copy(selectedIds = emptySet()) }
                        emit(HistoryEffect.Message("${event.ids.size} removed"))
                    }
                }

                HistoryEvent.ClearSelection -> {
                    reduce { copy(selectedIds = emptySet()) }
                }
            }
        }

        private fun publishFilter() {
            val current = state.value
            filter.value = HistoryFilter(query = current.query, status = current.status, sort = current.sort)
        }
    }
