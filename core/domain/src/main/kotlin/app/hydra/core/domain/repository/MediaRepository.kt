package app.hydra.core.domain.repository

import app.hydra.core.model.HydraResult
import app.hydra.core.model.MediaInfo
import kotlinx.coroutines.flow.Flow

/** Metadata resolution. Implemented in `:engine:ytdlp`. */
public interface MediaRepository {
    /** Resolves [url] through the installed yt-dlp, honouring the 10-minute resolve cache. */
    public suspend fun resolve(
        url: String,
        forceRefresh: Boolean = false,
    ): HydraResult<MediaInfo>

    /** Emits cached metadata for [url] if it is still fresh, then null. */
    public fun cached(url: String): Flow<MediaInfo?>
}
