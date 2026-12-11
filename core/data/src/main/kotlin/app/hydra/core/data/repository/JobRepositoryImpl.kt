package app.hydra.core.data.repository

import app.hydra.core.common.HydraClock
import app.hydra.core.common.IoDispatcher
import app.hydra.core.data.mapper.JobMapper
import app.hydra.core.database.dao.JobDao
import app.hydra.core.database.dao.JobEventDao
import app.hydra.core.database.entity.JobEventEntity
import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Room-backed queue persistence. */
@Singleton
public class JobRepositoryImpl
    @Inject
    constructor(
        private val jobDao: JobDao,
        private val jobEventDao: JobEventDao,
        private val clock: HydraClock,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : JobRepository {
        override fun observeAll(): Flow<List<DownloadJob>> =
            jobDao
                .observeAll()
                .map { rows -> rows.map(JobMapper::toDomain) }
                .flowOn(ioDispatcher)

        override fun observeByState(states: Set<JobState>): Flow<List<DownloadJob>> =
            jobDao
                .observeByState(states.toList())
                .map { rows -> rows.map(JobMapper::toDomain) }
                .flowOn(ioDispatcher)

        override fun observeById(id: Long): Flow<DownloadJob?> =
            jobDao
                .observeById(id)
                .map { row -> row?.let(JobMapper::toDomain) }
                .flowOn(ioDispatcher)

        override suspend fun get(id: Long): DownloadJob? =
            withContext(ioDispatcher) {
                jobDao.getById(id)?.let(JobMapper::toDomain)
            }

        override suspend fun insert(job: DownloadJob): Long =
            withContext(ioDispatcher) {
                jobDao.insert(JobMapper.toEntity(job))
            }

        override suspend fun updateState(
            id: Long,
            state: JobState,
            reason: PauseReason?,
        ) {
            withContext(ioDispatcher) {
                jobDao.updateState(id, state, reason, clock.nowMillis())
                jobEventDao.append(
                    JobEventEntity(
                        jobId = id,
                        ts = clock.nowMillis(),
                        type = "state",
                        payload = reason?.let { "$state/$it" } ?: state.name,
                    ),
                )
            }
        }

        override suspend fun updateProgress(
            id: Long,
            bytes: Long,
            total: Long?,
            speedBps: Long,
            etaSeconds: Long?,
        ) {
            withContext(ioDispatcher) {
                jobDao.updateProgress(id, bytes, total, speedBps, etaSeconds, clock.nowMillis())
            }
        }

        override suspend fun updateTitle(
            id: Long,
            title: String,
            thumbnailUrl: String?,
        ) {
            withContext(ioDispatcher) { jobDao.updateTitle(id, title, thumbnailUrl) }
        }

        override suspend fun incrementRetry(id: Long) {
            withContext(ioDispatcher) { jobDao.incrementRetry(id) }
        }

        override suspend fun nextRunnable(limit: Int): List<DownloadJob> =
            withContext(ioDispatcher) {
                jobDao.nextRunnable(limit).map(JobMapper::toDomain)
            }

        override suspend fun reorder(orderedIds: List<Long>) {
            withContext(ioDispatcher) { jobDao.reorder(orderedIds) }
        }

        override suspend fun delete(ids: List<Long>) {
            withContext(ioDispatcher) { jobDao.delete(ids) }
        }

        override suspend fun activeCount(): Int = withContext(ioDispatcher) { jobDao.activeCount() }

        override suspend fun appendEvent(
            jobId: Long,
            type: String,
            payload: String,
        ) {
            withContext(ioDispatcher) {
                jobEventDao.append(
                    JobEventEntity(jobId = jobId, ts = clock.nowMillis(), type = type, payload = payload),
                )
            }
        }

        override suspend fun tailEvents(
            jobId: Long,
            limit: Int,
        ): List<String> = withContext(ioDispatcher) { jobEventDao.tail(jobId, limit) }
    }
