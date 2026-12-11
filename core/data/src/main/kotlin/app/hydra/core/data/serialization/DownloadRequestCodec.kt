package app.hydra.core.data.serialization

import app.hydra.core.model.DownloadRequest
import app.hydra.core.model.Preset
import kotlinx.serialization.json.Json

/**
 * Encodes [DownloadRequest] into the `jobs.requestJson` column.
 *
 * The domain model is plain Kotlin; this codec is the only place that knows the JSON shape, so the
 * persisted format can evolve behind a migration.
 */
public object DownloadRequestCodec {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    public fun encode(request: DownloadRequest): String = json.encodeToString(Record.serializer(), Record.from(request))

    public fun decode(
        raw: String,
        url: String,
    ): DownloadRequest =
        runCatching {
            Record.toDomain(json.decodeFromString(Record.serializer(), raw))
        }.getOrElse { DownloadRequest(url = url, preset = Preset.BEST) }

    @kotlinx.serialization.Serializable
    public data class Record(
        val url: String,
        val preset: String,
        val formatSelector: String? = null,
        val mergeContainer: String = "mp4",
        val audioFormat: String = "MP3",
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
        val rateLimitBps: Long = 0,
        val useAria2: Boolean = false,
        val proxy: String? = null,
    ) {
        public fun toDomain(): DownloadRequest =
            DownloadRequest(
                url = url,
                preset = Preset.entries.firstOrNull { it.name == preset } ?: Preset.BEST,
                formatSelector = formatSelector,
                mergeContainer = mergeContainer,
                audioFormat =
                    app.hydra.core.model.AudioFormat.entries
                        .firstOrNull { it.name == audioFormat } ?: app.hydra.core.model.AudioFormat.MP3,
                audioBitrateKbps = audioBitrateKbps,
                subtitleLanguages = subtitleLanguages,
                writeAutoSubtitles = writeAutoSubtitles,
                embedSubtitles = embedSubtitles,
                embedMetadata = embedMetadata,
                embedThumbnail = embedThumbnail,
                embedChapters = embedChapters,
                splitByChapters = splitByChapters,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs,
                accurateTrim = accurateTrim,
                filenameTemplate = filenameTemplate,
                destinationUri = destinationUri,
                rateLimitBps = rateLimitBps,
                useAria2 = useAria2,
                proxy = proxy,
            )

        public companion object {
            public fun from(request: DownloadRequest): Record =
                Record(
                    url = request.url,
                    preset = request.preset.name,
                    formatSelector = request.formatSelector,
                    mergeContainer = request.mergeContainer,
                    audioFormat = request.audioFormat.name,
                    audioBitrateKbps = request.audioBitrateKbps,
                    subtitleLanguages = request.subtitleLanguages,
                    writeAutoSubtitles = request.writeAutoSubtitles,
                    embedSubtitles = request.embedSubtitles,
                    embedMetadata = request.embedMetadata,
                    embedThumbnail = request.embedThumbnail,
                    embedChapters = request.embedChapters,
                    splitByChapters = request.splitByChapters,
                    trimStartMs = request.trimStartMs,
                    trimEndMs = request.trimEndMs,
                    accurateTrim = request.accurateTrim,
                    filenameTemplate = request.filenameTemplate,
                    destinationUri = request.destinationUri,
                    rateLimitBps = request.rateLimitBps,
                    useAria2 = request.useAria2,
                    proxy = request.proxy,
                )
        }
    }
}
