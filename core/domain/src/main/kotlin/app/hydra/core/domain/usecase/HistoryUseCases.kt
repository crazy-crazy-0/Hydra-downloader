package app.hydra.core.domain.usecase

import androidx.paging.PagingData
import app.hydra.core.domain.repository.HistoryRepository
import app.hydra.core.model.HistoryFilter
import app.hydra.core.model.HistoryItem
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Paged, filtered history (§24.4). */
public class ObserveHistoryUseCase
    @Inject
    constructor(
        private val historyRepository: HistoryRepository,
    ) {
        public operator fun invoke(filter: HistoryFilter): Flow<PagingData<HistoryItem>> =
            historyRepository.paged(filter)
    }

/** Observes one archive row for the detail screen. */
public class ObserveHistoryItemUseCase
    @Inject
    constructor(
        private val historyRepository: HistoryRepository,
    ) {
        public operator fun invoke(id: Long): Flow<HistoryItem?> = historyRepository.observeById(id)
    }

/** Deletes archive rows, optionally with their files. */
public class DeleteHistoryUseCase
    @Inject
    constructor(
        private val historyRepository: HistoryRepository,
    ) {
        public suspend operator fun invoke(
            ids: List<Long>,
            deleteFiles: Boolean,
        ) {
            historyRepository.delete(ids, deleteFiles)
        }
    }
