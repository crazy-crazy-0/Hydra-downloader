package app.hydra.engine.ytdlp

import app.hydra.core.common.FileNameSanitizer
import app.hydra.core.model.AudioFormat
import app.hydra.core.model.DownloadRequest
import app.hydra.core.model.Preset
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Maps a [DownloadRequest] to yt-dlp options (§39.1).
 *
 * This is the only place that knows yt-dlp's option names, so an engine update only has to keep
 * this table honest.
 */
public object YtDlpJobBuilder {
    private val json = Json { encodeDefaults = true }

    /** Full job payload for `start_download`. */
    public fun jobJson(
        request: DownloadRequest,
        workDir: String,
    ): String {
        val payload =
            buildJsonObject {
                put("url", request.url)
                put("options", options(request, workDir))
            }
        return json.encodeToString(JsonObject.serializer(), payload)
    }

    /** Resolve payload for `resolve`. */
    public fun resolveJson(
        url: String,
        cookiesPath: String?,
        proxy: String?,
    ): String {
        val payload =
            buildJsonObject {
                put("url", url)
                put("flat", false)
                if (cookiesPath != null) put("cookiesPath", cookiesPath)
                if (proxy != null) put("proxy", proxy)
            }
        return json.encodeToString(JsonObject.serializer(), payload)
    }

    /** Output template with the §51 rules applied to the literal parts. */
    public fun sanitisedTemplate(template: String): String = FileNameSanitizer.sanitize(template, DEFAULT_TEMPLATE)

    private fun options(
        request: DownloadRequest,
        workDir: String,
    ): JsonObject =
        buildJsonObject {
            put("format", request.effectiveFormatSelector)
            put("outtmpl", "$workDir/${request.filenameTemplate ?: DEFAULT_TEMPLATE}")
            put("merge_output_format", request.mergeContainer)
            put("retries", 3)
            put("fragment_retries", 3)
            put("extractor_retries", 2)
            put("concurrent_fragment_downloads", 4)
            put("socket_timeout", 20)
            put("noprogress", true)
            if (request.rateLimitBps > 0) put("ratelimit", request.rateLimitBps)
            if (request.proxy != null) put("proxy", request.proxy)
            if (request.subtitleLanguages.isNotEmpty()) {
                put("writesubtitles", true)
                put("subtitleslangs", buildJsonArray { request.subtitleLanguages.forEach { add(it) } })
                put("subtitlesformat", "srt/best")
            }
            if (request.writeAutoSubtitles) put("writeautomaticsub", true)
            if (request.embedSubtitles) put("embedsubtitles", true)
            if (request.embedMetadata) put("addmetadata", true)
            if (request.embedThumbnail) put("writethumbnail", true)
            if (request.embedChapters) put("embedchapters", true)
            if (request.splitByChapters) put("split_chapters", true)
            if (request.useAria2) put("external_downloader", "aria2c")
            if (request.preset == Preset.MP3 || request.preset == Preset.AUDIO_BEST) {
                put("extractaudio", true)
                put("audioformat", audioFormat(request.audioFormat))
                put("keepvideo", false)
            }
        }

    private fun audioFormat(format: AudioFormat): String =
        when (format) {
            AudioFormat.MP3 -> "mp3"
            AudioFormat.M4A -> "m4a"
            AudioFormat.OPUS -> "opus"
            AudioFormat.FLAC -> "flac"
            AudioFormat.WAV -> "wav"
        }

    private const val DEFAULT_TEMPLATE = "%(title).150B [%(id)s].%(ext)s"
}
