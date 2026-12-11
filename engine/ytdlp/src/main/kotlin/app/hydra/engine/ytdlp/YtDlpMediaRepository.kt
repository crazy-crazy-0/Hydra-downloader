package app.hydra.engine.ytdlp

import app.hydra.core.common.IoDispatcher
import app.hydra.core.domain.repository.MediaRepository
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.model.FormatInfo
import app.hydra.core.model.HydraResult
import app.hydra.core.model.MediaEntry
import app.hydra.core.model.MediaInfo
import app.hydra.core.model.SubtitleTrack
import app.hydra.engine.python.PythonBridge
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves metadata through the bridge, or serves the demo catalogue while `demoMode` is on.
 *
 * The resolve cache is in memory for now; the Room `resolve_cache` table exists and is wired in the
 * engine milestone (docs/adr/0006-demo-mode.md).
 */
@Singleton
public class YtDlpMediaRepository
    @Inject
    constructor(
        private val bridge: PythonBridge,
        private val settingsRepository: SettingsRepository,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : MediaRepository {
        private val json = Json { ignoreUnknownKeys = true }

        private val cache =
            object : LinkedHashMap<String, CacheEntry>(16, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry>?): Boolean =
                    size > MAX_ENTRIES
            }

        override suspend fun resolve(
            url: String,
            forceRefresh: Boolean,
        ): HydraResult<MediaInfo> =
            withContext(ioDispatcher) {
                val settings = settingsRepository.settings.first()
                if (settings.demoMode) {
                    val media = DemoCatalog.mediaFor(url)
                    cache[url] = CacheEntry(media, System.currentTimeMillis())
                    return@withContext HydraResult.Success(media)
                }
                if (!forceRefresh) {
                    cache[url]
                        ?.takeIf { System.currentTimeMillis() - it.cachedAt < CACHE_TTL_MS }
                        ?.let { return@withContext HydraResult.Success(it.media) }
                }
                val payload = YtDlpJobBuilder.resolveJson(url, cookiesPath = null, proxy = settings.proxy)
                when (val result = bridge.resolve(payload)) {
                    is HydraResult.Failure -> {
                        result
                    }

                    is HydraResult.Success -> {
                        runCatching { parse(result.value, url) }
                            .fold(
                                onSuccess = { media ->
                                    cache[url] = CacheEntry(media, System.currentTimeMillis())
                                    HydraResult.Success(media)
                                },
                                onFailure = { throwable ->
                                    Timber.e(throwable, "Could not parse resolve payload")
                                    HydraResult.Failure(ErrorClassifier.classify(null, throwable.message))
                                },
                            )
                    }
                }
            }

        override fun cached(url: String): Flow<MediaInfo?> =
            flowOf(
                cache[url]?.takeIf { System.currentTimeMillis() - it.cachedAt < CACHE_TTL_MS }?.media,
            ).flowOn(ioDispatcher)

        private fun parse(
            raw: String,
            url: String,
        ): MediaInfo {
            val root = json.parseToJsonElement(raw).jsonObject
            val entries = root["entries"] as? JsonArray
            return MediaInfo(
                id = root.string("id").orEmpty(),
                url = url,
                title = root.string("title").orEmpty(),
                uploader = root.string("uploader") ?: root.string("channel") ?: "",
                durationMs = (root["duration"]?.jsonPrimitive?.longOrNull ?: 0L) * 1000L,
                thumbnailUrl = root.string("thumbnail"),
                uploadDate = root.string("upload_date"),
                viewCount = root["view_count"]?.jsonPrimitive?.longOrNull,
                site = root.string("extractor_key") ?: root.string("extractor") ?: "",
                isPlaylist = entries != null,
                entries =
                    entries.orEmpty().map { element ->
                        val entry = element.jsonObject
                        MediaEntry(
                            id = entry.string("id").orEmpty(),
                            url = entry.string("url") ?: entry.string("webpage_url").orEmpty(),
                            title = entry.string("title").orEmpty(),
                            durationMs = (entry["duration"]?.jsonPrimitive?.longOrNull ?: 0L) * 1000L,
                            thumbnailUrl = entry.string("thumbnail"),
                        )
                    },
                formats =
                    (root["formats"] as? JsonArray).orEmpty().map { element ->
                        parseFormat(element.jsonObject)
                    },
                subtitles =
                    (root["subtitles"] as? JsonObject).orEmpty().keys.map { language ->
                        SubtitleTrack(language = language, label = language.uppercase(), isAutomatic = false)
                    },
            )
        }

        private fun parseFormat(obj: JsonObject): FormatInfo =
            FormatInfo(
                formatId = obj.string("format_id").orEmpty(),
                extension = obj.string("ext") ?: "bin",
                resolution = obj.string("resolution") ?: obj.string("format_note"),
                fps = obj["fps"]?.jsonPrimitive?.intOrNull,
                videoCodec = obj.string("vcodec"),
                audioCodec = obj.string("acodec"),
                sizeBytes = obj["filesize"]?.jsonPrimitive?.longOrNull,
                isAudioOnly = obj.string("vcodec") == "none",
            )

        private fun JsonObject.string(key: String): String? =
            this[key]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() && it != "null" }

        private fun <T> List<T>?.orEmpty(): List<T> = this ?: emptyList()

        private fun JsonObject?.orEmpty(): JsonObject = this ?: JsonObject(emptyMap())

        private data class CacheEntry(
            val media: MediaInfo,
            val cachedAt: Long,
        )

        private companion object {
            const val CACHE_TTL_MS = 10 * 60 * 1000L
            const val MAX_ENTRIES = 32
        }
    }
