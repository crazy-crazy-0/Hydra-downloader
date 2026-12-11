package app.hydra.core.data.mapper

import app.hydra.core.data.serialization.DownloadRequestCodec
import app.hydra.core.database.entity.JobEntity
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.JobState

/** Maps between the persisted row and the domain model. Entities never leave this layer (§34). */
public object JobMapper {
    public fun toDomain(entity: JobEntity): DownloadJob =
        DownloadJob(
            id = entity.id,
            batchId = entity.batchId,
            url = entity.url,
            title = entity.title.orEmpty(),
            thumbnailUrl = entity.thumbnailUrl,
            state = entity.state,
            pauseReason = entity.pauseReason,
            stage = entity.stage,
            priority = entity.priority,
            progressBytes = entity.progressBytes,
            totalBytes = entity.totalBytes,
            speedBps = entity.speedBps,
            etaSeconds = entity.etaSeconds,
            retryCount = entity.retryCount,
            errorCode = entity.errorCode,
            request = DownloadRequestCodec.decode(entity.requestJson, entity.url),
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            startAt = entity.startAt,
        )

    public fun toEntity(job: DownloadJob): JobEntity =
        JobEntity(
            id = job.id,
            batchId = job.batchId,
            url = job.url,
            title = job.title.ifBlank { null },
            thumbnailUrl = job.thumbnailUrl,
            state = job.state,
            pauseReason = job.pauseReason,
            stage = job.stage,
            priority = job.priority,
            requestJson = DownloadRequestCodec.encode(job.request),
            progressBytes = job.progressBytes,
            totalBytes = job.totalBytes,
            speedBps = job.speedBps,
            etaSeconds = job.etaSeconds,
            retryCount = job.retryCount,
            errorCode = job.errorCode,
            createdAt = job.createdAt,
            updatedAt = job.updatedAt,
            startAt = job.startAt,
        )

    /** States that mean "not runnable right now". */
    public val TERMINAL_STATES: Set<JobState> = setOf(JobState.COMPLETED, JobState.CANCELLED)
}
