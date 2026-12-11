package app.hydra.core.domain.repository

import androidx.paging.PagingData
import app.hydra.core.model.HistoryFilter
import app.hydra.core.model.HistoryItem
import kotlinx.coroutines.flow.Flow

/** Archived downloads, paged over Room (§24.4, §34). */
public interface HistoryRepository {
    public fun paged(filter: HistoryFilter): Flow<PagingData<HistoryItem>>

    public fun observeById(id: Long): Flow<HistoryItem?>

    public suspend fun archive(item: HistoryItem): Long

    public suspend fun delete(
        ids: List<Long>,
        deleteFiles: Boolean,
    )

    public suspend fun count(): Int
}
