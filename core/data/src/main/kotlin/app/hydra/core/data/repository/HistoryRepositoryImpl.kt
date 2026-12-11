package app.hydra.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import app.hydra.core.common.IoDispatcher
import app.hydra.core.data.mapper.HistoryMapper
import app.hydra.core.database.dao.HistoryDao
import app.hydra.core.domain.repository.HistoryRepository
import app.hydra.core.model.HistoryFilter
import app.hydra.core.model.HistoryItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Paging 3 over the Room archive. */
@Singleton
public class HistoryRepositoryImpl
    @Inject
    constructor(
        private val historyDao: HistoryDao,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : HistoryRepository {
        override fun paged(filter: HistoryFilter): Flow<PagingData<HistoryItem>> =
            Pager(
                config = PagingConfig(pageSize = 30, prefetchDistance = 10, enablePlaceholders = false),
                pagingSourceFactory = {
                    historyDao.pagingSource(
                        query = filter.query.trim(),
                        status = filter.status,
                        site = filter.site,
                        sort = filter.sort.name,
                    )
                },
            ).flow
                .map { data -> data.map(HistoryMapper::toDomain) }
                .flowOn(ioDispatcher)

        override fun observeById(id: Long): Flow<HistoryItem?> =
            historyDao
                .observeById(id)
                .map { row -> row?.let(HistoryMapper::toDomain) }
                .flowOn(ioDispatcher)

        override suspend fun archive(item: HistoryItem): Long =
            withContext(ioDispatcher) { historyDao.insert(HistoryMapper.toEntity(item)) }

        override suspend fun delete(
            ids: List<Long>,
            deleteFiles: Boolean,
        ) {
            withContext(ioDispatcher) {
                // File deletion is delegated to StorageRepository by the caller: the archive row is the
                // source of truth, and a failed file delete must not resurrect the row.
                historyDao.deleteByIds(ids)
            }
        }

        override suspend fun count(): Int = withContext(ioDispatcher) { historyDao.count() }
    }
