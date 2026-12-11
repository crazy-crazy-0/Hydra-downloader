package app.hydra.engine.python

import app.hydra.core.common.PythonDispatcher
import app.hydra.core.model.EngineVersions
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.SelfTestStep
import com.chaquo.python.PyObject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Chaquopy-backed bridge (§38.1).
 *
 * Every call hops to the single-threaded Python dispatcher. Python never raises across the
 * boundary: each function returns `{ok, ...}` or `{ok:false, code, message, retryable}`.
 */
@Singleton
public class PythonBridgeImpl
    @Inject
    constructor(
        private val host: PythonHost,
        @PythonDispatcher private val pythonDispatcher: CoroutineDispatcher,
    ) : PythonBridge {
        private val json = Json { ignoreUnknownKeys = true }

        override suspend fun ensureStarted(): HydraResult<Unit> = host.ensureStarted()

        override suspend fun version(): HydraResult<EngineVersions> =
            call("version", null) { payload ->
                val obj = json.parseToJsonElement(payload).jsonObject
                HydraResult.Success(
                    EngineVersions(
                        bridgeApi = obj["bridge"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                        python = obj["python"]?.jsonPrimitive?.content.orEmpty(),
                        ytDlp = obj["ytdlp"]?.jsonPrimitive?.content.orEmpty(),
                        extractors = obj["extractors"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                    ),
                )
            }

        override suspend fun resolve(requestJson: String): HydraResult<String> =
            call("resolve", requestJson) { payload ->
                val obj = json.parseToJsonElement(payload).jsonObject
                val ok = obj["ok"]?.jsonPrimitive?.content?.toBoolean() ?: false
                if (ok) {
                    HydraResult.Success(obj["info"]?.toString().orEmpty())
                } else {
                    HydraResult.Failure(mapError(obj))
                }
            }

        override suspend fun startDownload(
            jobJson: String,
            onEvent: (String) -> Unit,
        ): HydraResult<Long> =
            withContext(pythonDispatcher) {
                val start = host.ensureStarted()
                if (start is HydraResult.Failure) return@withContext start
                runCatching {
                    val callback =
                        object : BridgeCallback {
                            override fun onEvent(json: String) = onEvent(json)
                        }
                    val result =
                        api()
                            .callAttr("start_download", jobJson, PyObject.fromJava(callback))
                            .toString()
                    val obj = json.parseToJsonElement(result).jsonObject
                    val ok = obj["ok"]?.jsonPrimitive?.content?.toBoolean() ?: false
                    if (ok) {
                        HydraResult.Success(obj["handle"]?.jsonPrimitive?.content?.toLongOrNull() ?: -1L)
                    } else {
                        HydraResult.Failure(mapError(obj))
                    }
                }.getOrElse { throwable ->
                    Timber.e(throwable, "start_download failed")
                    HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.PYTHON_ERROR,
                            message = throwable.message ?: "The download could not start.",
                            retryable = true,
                            action = ErrorAction.REPORT,
                            raw = throwable.stackTraceToString(),
                        ),
                    )
                }
            }

        override suspend fun cancel(handle: Long): HydraResult<Unit> =
            call("cancel", handle.toString()) {
                HydraResult.Success(Unit)
            }

        override suspend fun pause(handle: Long): HydraResult<Unit> =
            call("pause", handle.toString()) {
                HydraResult.Success(Unit)
            }

        override suspend fun listExtractors(): HydraResult<List<String>> =
            call("list_extractors", null) { payload ->
                val array = json.parseToJsonElement(payload).jsonArray
                HydraResult.Success(
                    array.map {
                        it.jsonObject["name"]
                            ?.jsonPrimitive
                            ?.content
                            .orEmpty()
                    },
                )
            }

        override suspend fun selfTest(): HydraResult<List<SelfTestStep>> =
            call("self_test", null) { payload ->
                val obj = json.parseToJsonElement(payload).jsonObject
                val steps =
                    obj["steps"]?.jsonArray.orEmpty().map { element ->
                        val step = element.jsonObject
                        SelfTestStep(
                            name = step["name"]?.jsonPrimitive?.content.orEmpty(),
                            passed = step["ok"]?.jsonPrimitive?.content?.toBoolean() ?: false,
                            detail = step["detail"]?.jsonPrimitive?.content.orEmpty(),
                        )
                    }
                HydraResult.Success(steps)
            }

        private suspend fun <T> call(
            function: String,
            argument: String?,
            parse: (String) -> HydraResult<T>,
        ): HydraResult<T> =
            withContext(pythonDispatcher) {
                val start = host.ensureStarted()
                if (start is HydraResult.Failure) return@withContext start
                runCatching {
                    val api = api()
                    val result =
                        if (argument == null) {
                            api.callAttr(function).toString()
                        } else {
                            api.callAttr(function, argument).toString()
                        }
                    parse(result)
                }.getOrElse { throwable ->
                    Timber.e(throwable, "Bridge call %s failed", function)
                    HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.PYTHON_ERROR,
                            message = throwable.message ?: "The engine call failed.",
                            retryable = true,
                            action = ErrorAction.REPORT,
                            raw = throwable.stackTraceToString(),
                        ),
                    )
                }
            }

        private fun api(): PyObject = host.python().getModule("hydra_bridge.api")

        private fun mapError(obj: JsonObject): HydraError {
            val code = obj["code"]?.jsonPrimitive?.content.orEmpty()
            return HydraError(
                code = ErrorCode.entries.firstOrNull { it.name == code } ?: ErrorCode.UNKNOWN,
                message = obj["message"]?.jsonPrimitive?.content ?: "The engine reported an error.",
                retryable = obj["retryable"]?.jsonPrimitive?.content?.toBoolean() ?: true,
                action = ErrorAction.RETRY,
                raw = obj["raw"]?.jsonPrimitive?.content,
            )
        }
    }
