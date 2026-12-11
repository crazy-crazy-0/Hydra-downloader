package app.hydra.engine.ytdlp

import app.hydra.core.model.FormatInfo
import app.hydra.core.model.MediaEntry
import app.hydra.core.model.MediaInfo
import app.hydra.core.model.SubtitleTrack

/**
 * Sample metadata used while `demoMode` is on (the default for a fresh install).
 *
 * It exists so the UI can be exercised without an installed yt-dlp package; it never touches the
 * network.
 */
public object DemoCatalog {
    /** Deterministic sample for any URL: the last path segment becomes the title. */
    public fun mediaFor(url: String): MediaInfo {
        val slug = url.trimEnd('/').substringAfterLast('/').ifBlank { "sample-media" }
        val isPlaylist = url.contains("list=")
        return MediaInfo(
            id = slug,
            url = url,
            title =
                if (isPlaylist) {
                    "Demo playlist · $slug"
                } else {
                    slug.replace('-', ' ').replaceFirstChar { it.uppercase() } + " (demo)"
                },
            uploader = "Hydra Demo Channel",
            durationMs = 12 * 60 * 1000L + 34_000L,
            thumbnailUrl = null,
            uploadDate = "2026-11-02",
            viewCount = 1_284_000L,
            site = "demo",
            isPlaylist = isPlaylist,
            entries = if (isPlaylist) demoEntries(slug) else emptyList(),
            formats = formats(),
            subtitles =
                listOf(
                    SubtitleTrack(language = "en", label = "English", isAutomatic = false),
                    SubtitleTrack(language = "hi", label = "Hindi", isAutomatic = true),
                    SubtitleTrack(language = "ta", label = "Tamil", isAutomatic = true),
                ),
        )
    }

    private fun demoEntries(slug: String): List<MediaEntry> =
        (1..3).map { index ->
            MediaEntry(
                id = "$slug-$index",
                url = "https://example.invalid/watch?v=$slug-$index",
                title = "Demo item $index",
                durationMs = index * 90_000L,
                thumbnailUrl = null,
            )
        }

    private fun formats(): List<FormatInfo> =
        listOf(
            FormatInfo("137", "mp4", "1080p", 30, "avc1", null, 48_000_000L, false),
            FormatInfo("136", "mp4", "720p", 30, "avc1", null, 24_000_000L, false),
            FormatInfo("135", "mp4", "480p", 30, "avc1", null, 12_000_000L, false),
            FormatInfo("251", "webm", null, null, null, "opus", 3_200_000L, true),
            FormatInfo("140", "m4a", null, null, null, "aac", 3_800_000L, true),
        )
}
