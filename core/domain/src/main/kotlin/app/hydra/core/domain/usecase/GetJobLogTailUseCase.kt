package app.hydra.core.domain.usecase

import app.hydra.core.domain.repository.JobRepository
import javax.inject.Inject

/** Reads the last [limit] log lines for one job (§24.3 job detail sheet, §61). */
public class GetJobLogTailUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public suspend operator fun invoke(
            jobId: Long,
            limit: Int = 200,
        ): List<String> = jobRepository.tailEvents(jobId, limit)
    }
