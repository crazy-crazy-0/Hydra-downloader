package app.hydra.core.domain.usecase

import app.hydra.core.domain.repository.JobRepository
import javax.inject.Inject

/** Removes finished rows from the queue (§24.3 "Clear completed"). */
public class DeleteJobsUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
    ) {
        public suspend operator fun invoke(ids: List<Long>) {
            if (ids.isNotEmpty()) jobRepository.delete(ids)
        }
    }
