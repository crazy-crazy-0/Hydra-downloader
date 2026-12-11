package app.hydra.core.domain.usecase

import app.hydra.core.common.HydraClock
import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.domain.repository.MediaRepository
import app.hydra.core.model.DownloadJob
import app.hydra.core.model.DownloadRequest
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.JobState
import app.hydra.core.model.MediaInfo
import app.hydra.core.model.Preset
import javax.inject.Inject

/** Resolves a URL to metadata (§24.2). */
public class ResolveUseCase
    @Inject
    constructor(
        private val mediaRepository: MediaRepository,
    ) {
        public suspend operator fun invoke(
            url: String,
            forceRefresh: Boolean = false,
        ): HydraResult<MediaInfo> {
            if (!URL_PATTERN.matches(url)) {
                return HydraResult.Failure(
                    HydraError(
                        code = app.hydra.core.model.ErrorCode.UNSUPPORTED_URL,
                        message = "That does not look like a web link.",
                        retryable = false,
                        action = app.hydra.core.model.ErrorAction.NONE,
                    ),
                )
            }
            return mediaRepository.resolve(url.trim(), forceRefresh)
        }

        public companion object {
            public val URL_PATTERN: Regex = Regex("^https?://\\S+\\.\\S+$", RegexOption.IGNORE_CASE)
        }
    }

/** Turns a preview selection into a request and persists the job before any side effect (§80.8). */
public class EnqueueUseCase
    @Inject
    constructor(
        private val jobRepository: JobRepository,
        private val clock: HydraClock,
    ) {
        public suspend operator fun invoke(
            url: String,
            title: String,
            thumbnailUrl: String?,
            request: DownloadRequest,
        ): Long {
            val now = clock.nowMillis()
            return jobRepository.insert(
                DownloadJob(
                    id = 0,
                    batchId = null,
                    url = url,
                    title = title,
                    thumbnailUrl = thumbnailUrl,
                    state = JobState.QUEUED,
                    pauseReason = null,
                    stage = null,
                    priority = 0,
                    progressBytes = 0,
                    totalBytes = null,
                    speedBps = 0,
                    etaSeconds = null,
                    retryCount = 0,
                    errorCode = null,
                    request = request,
                    createdAt = now,
                    updatedAt = now,
                    startAt = null,
                ),
            )
        }
    }

/** Builds the download request from a preset plus per-screen options (§24.2). */
public class BuildDownloadPlanUseCase
    @Inject
    constructor() {
        public operator fun invoke(
            media: MediaInfo,
            preset: Preset,
            options: DownloadRequest,
        ): DownloadRequest =
            options.copy(
                url = media.url,
                preset = preset,
                formatSelector = if (preset == Preset.CUSTOM) options.formatSelector else null,
            )
    }
