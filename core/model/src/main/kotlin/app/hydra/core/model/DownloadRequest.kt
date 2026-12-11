package app.hydra.core.model

/** Presets offered on Home and Preview (§6.3 PR-03). */
public enum class Preset {
    BEST,
    P1080,
    P720,
    MP3,
    AUDIO_BEST,
    CUSTOM,
}

/** Audio container/bitrate choice for audio presets. */
public enum class AudioFormat {
    MP3,
    M4A,
    OPUS,
    FLAC,
    WAV,
}

/** Collision policy applied at publish time (§50). */
public enum class CollisionPolicy {
    RENAME,
    SKIP,
    OVERWRITE,
}

/** Everything needed to run one download. Persisted as JSON in `jobs.requestJson`. */
public data class DownloadRequest(
    val url: String,
    val preset: Preset = Preset.BEST,
    val formatSelector: String? = null,
    val mergeContainer: String = "mp4",
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val audioBitrateKbps: Int? = null,
    val subtitleLanguages: List<String> = emptyList(),
    val writeAutoSubtitles: Boolean = false,
    val embedSubtitles: Boolean = false,
    val embedMetadata: Boolean = true,
    val embedThumbnail: Boolean = true,
    val embedChapters: Boolean = false,
    val splitByChapters: Boolean = false,
    val trimStartMs: Long? = null,
    val trimEndMs: Long? = null,
    val accurateTrim: Boolean = false,
    val filenameTemplate: String? = null,
    val destinationUri: String? = null,
    val rateLimitBps: Long = 0L,
    val useAria2: Boolean = false,
    val proxy: String? = null,
) {
    /** yt-dlp `format` string implied by the preset, unless an explicit selector is set. */
    public val effectiveFormatSelector: String
        get() =
            formatSelector ?: when (preset) {
                Preset.BEST -> "bv*+ba/b"
                Preset.P1080 -> "bv*[height<=1080]+ba/b[height<=1080]"
                Preset.P720 -> "bv*[height<=720]+ba/b[height<=720]"
                Preset.MP3, Preset.AUDIO_BEST -> "ba/b"
                Preset.CUSTOM -> "bv*+ba/b"
            }
}
