package app.hydra.core.domain.usecase

import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Streams the whole queue (§24.3). */
public class ObserveQueueUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public operator fun invoke(): Flow<List<DownloadJob>> = jobRepository.observeAll()
    }

/** Streams jobs that are currently running, for the Home screen cards. */
public class ObserveActiveJobsUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public operator fun invoke(): Flow<List<DownloadJob>> =
            jobRepository.observeByState(JobState.entries.filter { it.isActive }.toSet())
    }

/** Streams a single job for the detail sheet. */
public class ObserveJobUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public operator fun invoke(id: Long): Flow<DownloadJob?> = jobRepository.observeById(id)
    }

/** Pauses a job, keeping its `.part` files (§38.3). */
public class PauseJobUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public suspend operator fun invoke(id: Long) {
            jobRepository.updateState(id, JobState.PAUSED, PauseReason.USER)
        }
    }

/** Re-queues a paused or failed job. */
public class ResumeJobUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public suspend operator fun invoke(id: Long) {
            jobRepository.updateState(id, JobState.QUEUED, null)
        }
    }

/** Cancels a job; the caller decides whether the partial files are deleted. */
public class CancelJobUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public suspend operator fun invoke(id: Long) {
            jobRepository.updateState(id, JobState.CANCELLED, null)
        }
    }

/** Persists a new queue order (§46). */
public class ReorderJobsUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public suspend operator fun invoke(orderedIds: List<Long>) {
            jobRepository.reorder(orderedIds)
        }
    }

/** Retries a failed job, incrementing the retry counter. */
public class RetryJobUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public suspend operator fun invoke(id: Long) {
            jobRepository.incrementRetry(id)
            jobRepository.updateState(id, JobState.QUEUED, null)
        }
    }
