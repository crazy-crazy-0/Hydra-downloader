package app.hydra.core.model

/** A resolved media item, either a single video or a playlist entry. */
public data class MediaInfo(
    val id: String,
    val url: String,
    val title: String,
    val uploader: String,
    val durationMs: Long,
    val thumbnailUrl: String?,
    val uploadDate: String?,
    val viewCount: Long?,
    val site: String,
    val isPlaylist: Boolean = false,
    val entries: List<MediaEntry> = emptyList(),
    val formats: List<FormatInfo> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
)

/** One item inside a playlist or channel listing. */
public data class MediaEntry(
    val id: String,
    val url: String,
    val title: String,
    val durationMs: Long,
    val thumbnailUrl: String?,
)

/** One selectable format reported by the extractor. */
public data class FormatInfo(
    val formatId: String,
    val extension: String,
    val resolution: String?,
    val fps: Int?,
    val videoCodec: String?,
    val audioCodec: String?,
    val sizeBytes: Long?,
    val isAudioOnly: Boolean,
)

/** One subtitle track, manual or auto-generated. */
public data class SubtitleTrack(
    val language: String,
    val label: String,
    val isAutomatic: Boolean,
    val format: String = "srt",
)
