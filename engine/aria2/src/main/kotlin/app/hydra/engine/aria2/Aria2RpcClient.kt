package app.hydra.engine.aria2

import app.hydra.core.common.IoDispatcher
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Minimal JSON-RPC client for the bundled aria2 process (§41).
 *
 * aria2 listens on loopback only; the token is generated per app start.
 */
@Singleton
public class Aria2RpcClient
    @Inject
    constructor(
        private val client: OkHttpClient,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) {
        private val json = Json { ignoreUnknownKeys = true }

        /** Adds one URI to aria2's queue. */
        public suspend fun addUri(
            secret: String,
            uri: String,
            targetDir: String,
            connections: Int,
        ): HydraResult<String> =
            call(
                secret = secret,
                method = "aria2.addUri",
                params =
                    buildJsonArray {
                        add(buildJsonArray { add(uri) })
                        add(
                            buildJsonObject {
                                put("dir", targetDir)
                                put("split", connections.toString())
                                put("max-connection-per-server", connections.toString())
                            },
                        )
                    },
            ) { result -> result.jsonPrimitive.content }

        /** Reads progress for a gid. */
        public suspend fun tellStatus(
            secret: String,
            gid: String,
        ): HydraResult<Aria2Status> =
            call(
                secret = secret,
                method = "aria2.tellStatus",
                params = buildJsonArray { add(gid) },
            ) { result ->
                val obj = result.jsonObject
                Aria2Status(
                    gid = obj.string("gid").orEmpty(),
                    status = obj.string("status") ?: "unknown",
                    completedBytes = obj.string("completedLength")?.toLongOrNull() ?: 0L,
                    totalBytes = obj.string("totalLength")?.toLongOrNull(),
                    downloadSpeed = obj.string("downloadSpeed")?.toLongOrNull() ?: 0L,
                )
            }

        /** Pauses a gid. */
        public suspend fun pause(
            secret: String,
            gid: String,
        ): HydraResult<Unit> =
            call(
                secret = secret,
                method = "aria2.forcePause",
                params = buildJsonArray { add(gid) },
            ) { }

        private suspend fun <T> call(
            secret: String,
            method: String,
            params: JsonArray,
            parse: (kotlinx.serialization.json.JsonElement) -> T,
        ): HydraResult<T> =
            withContext(ioDispatcher) {
                val body =
                    buildJsonObject {
                        put("jsonrpc", "2.0")
                        put("id", "hydra")
                        put("method", method)
                        put(
                            "params",
                            buildJsonArray {
                                add("token:$secret")
                                params.forEach { add(it) }
                            },
                        )
                    }
                val request =
                    Request
                        .Builder()
                        .url(ENDPOINT)
                        .post(json.encodeToString(JsonObject.serializer(), body).toRequestBody(JSON_MEDIA))
                        .build()
                runCatching {
                    client.newCall(request).execute().use { response ->
                        val text = response.body?.string().orEmpty()
                        if (!response.isSuccessful) error("aria2 HTTP ${response.code}")
                        val parsed = json.parseToJsonElement(text).jsonObject
                        parsed["error"]?.let { error(it.toString()) }
                        parse(parsed["result"] ?: error("aria2 returned no result"))
                    }
                }.fold(
                    onSuccess = { HydraResult.Success(it) },
                    onFailure = { throwable ->
                        Timber.w(throwable, "aria2 RPC %s failed", method)
                        HydraResult.Failure(
                            HydraError(
                                code = ErrorCode.NETWORK_UNAVAILABLE,
                                message = "The aria2 daemon is not responding.",
                                retryable = true,
                                action = ErrorAction.RETRY,
                                raw = throwable.message,
                            ),
                        )
                    },
                )
            }

        private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.content

        private companion object {
            const val ENDPOINT = "http://127.0.0.1:6800/jsonrpc"
            val JSON_MEDIA = "application/json".toMediaType()
        }
    }

/** Snapshot of one aria2 download. */
public data class Aria2Status(
    val gid: String,
    val status: String,
    val completedBytes: Long,
    val totalBytes: Long?,
    val downloadSpeed: Long,
)
