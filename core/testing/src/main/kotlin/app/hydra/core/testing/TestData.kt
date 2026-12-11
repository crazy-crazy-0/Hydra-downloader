package app.hydra.core.testing

import app.hydra.core.model.DownloadJob
import app.hydra.core.model.DownloadRequest
import app.hydra.core.model.JobState
import app.hydra.core.model.MediaInfo

/** Fixtures shared by unit tests. */
public object TestData {
    public const val URL: String = "https://example.com/watch?v=abc123"

    public fun media(url: String = URL): MediaInfo =
        MediaInfo(
            id = "abc123",
            url = url,
            title = "Test video",
            uploader = "Test uploader",
            durationMs = 90_000L,
            thumbnailUrl = null,
            uploadDate = "2026-01-01",
            viewCount = 1_000L,
            site = "test",
        )

    public fun job(
        id: Long = 1L,
        state: JobState = JobState.QUEUED,
        url: String = URL,
    ): DownloadJob =
        DownloadJob(
            id = id,
            batchId = null,
            url = url,
            title = "Test video",
            thumbnailUrl = null,
            state = state,
            pauseReason = null,
            stage = null,
            priority = 0,
            progressBytes = 0,
            totalBytes = 10_000L,
            speedBps = 0,
            etaSeconds = null,
            retryCount = 0,
            errorCode = null,
            request = DownloadRequest(url = url),
            createdAt = 1_000L,
            updatedAt = 1_000L,
            startAt = null,
        )
}
