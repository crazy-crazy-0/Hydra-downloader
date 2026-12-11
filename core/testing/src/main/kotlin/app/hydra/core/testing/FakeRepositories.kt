package app.hydra.core.testing

import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.domain.repository.MediaRepository
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.HydraSettings
import app.hydra.core.model.JobState
import app.hydra.core.model.MediaInfo
import app.hydra.core.model.PauseReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** In-memory [MediaRepository]. */
public class FakeMediaRepository(
    private val result: HydraResult<MediaInfo> = HydraResult.Success(TestData.media()),
) : MediaRepository {
    public var resolveCalls: Int = 0
        private set

    override suspend fun resolve(
        url: String,
        forceRefresh: Boolean,
    ): HydraResult<MediaInfo> {
        resolveCalls++
        return result
    }

    override fun cached(url: String): Flow<MediaInfo?> = flowOf(null)
}

/** In-memory [JobRepository] backed by a [MutableStateFlow]. */
public class FakeJobRepository(
    initial: List<DownloadJob> = emptyList(),
) : JobRepository {
    private val jobs = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<DownloadJob>> = jobs

    override fun observeByState(states: Set<JobState>): Flow<List<DownloadJob>> =
        jobs.map { list -> list.filter { it.state in states } }

    override fun observeById(id: Long): Flow<DownloadJob?> = jobs.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun get(id: Long): DownloadJob? = jobs.value.firstOrNull { it.id == id }

    override suspend fun insert(job: DownloadJob): Long {
        val id = if (job.id == 0L) (jobs.value.maxOfOrNull { it.id } ?: 0L) + 1 else job.id
        jobs.value = jobs.value + job.copy(id = id)
        return id
    }

    override suspend fun updateState(
        id: Long,
        state: JobState,
        reason: PauseReason?,
    ) {
        jobs.value =
            jobs.value.map {
                if (it.id == id) it.copy(state = state, pauseReason = reason) else it
            }
    }

    override suspend fun updateProgress(
        id: Long,
        bytes: Long,
        total: Long?,
        speedBps: Long,
        etaSeconds: Long?,
    ) {
        jobs.value =
            jobs.value.map {
                if (it.id == id) {
                    it.copy(progressBytes = bytes, totalBytes = total, speedBps = speedBps, etaSeconds = etaSeconds)
                } else {
                    it
                }
            }
    }

    override suspend fun updateTitle(
        id: Long,
        title: String,
        thumbnailUrl: String?,
    ) {
        jobs.value = jobs.value.map { if (it.id == id) it.copy(title = title) else it }
    }

    override suspend fun incrementRetry(id: Long) {
        jobs.value = jobs.value.map { if (it.id == id) it.copy(retryCount = it.retryCount + 1) else it }
    }

    override suspend fun nextRunnable(limit: Int): List<DownloadJob> =
        jobs.value.filter { it.state == JobState.QUEUED }.take(limit)

    override suspend fun reorder(orderedIds: List<Long>) {
        val byId = jobs.value.associateBy { it.id }
        jobs.value = orderedIds.mapNotNull { byId[it] } + jobs.value.filter { it.id !in orderedIds }
    }

    override suspend fun delete(ids: List<Long>) {
        jobs.value = jobs.value.filterNot { it.id in ids }
    }

    override suspend fun activeCount(): Int = jobs.value.count { it.state.isActive }

    override suspend fun appendEvent(
        jobId: Long,
        type: String,
        payload: String,
    ) = Unit

    override suspend fun tailEvents(
        jobId: Long,
        limit: Int,
    ): List<String> = emptyList()
}

/** In-memory [SettingsRepository]. */
public class FakeSettingsRepository(
    initial: HydraSettings = HydraSettings(demoMode = false),
) : SettingsRepository {
    private val state = MutableStateFlow(initial)

    override val settings: Flow<HydraSettings> = state

    override suspend fun current(): HydraSettings = state.value

    override suspend fun update(transform: (HydraSettings) -> HydraSettings) {
        state.value = transform(state.value)
    }
}

/** Convenience failure for tests that assert error surfacing. */
public fun failure(message: String = "boom"): HydraResult.Failure = HydraResult.Failure(HydraError.unknown(message))
