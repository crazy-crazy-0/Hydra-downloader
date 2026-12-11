package app.hydra.engine.python

import app.hydra.core.model.EngineVersions
import app.hydra.core.model.HydraResult
import app.hydra.core.model.SelfTestStep

/**
 * The only Kotlin-visible surface of the interpreter (§38).
 *
 * Payloads are JSON strings: the bridge is versioned by [BRIDGE_API] and Kotlin never imports
 * yt-dlp internals. Implementations must be safe to call from any dispatcher; they hop internally.
 */
public interface PythonBridge {
    /** Starts the interpreter if it is not running. Idempotent (§37). */
    public suspend fun ensureStarted(): HydraResult<Unit>

    /** `hydra_bridge.api.version()` (§38.1). */
    public suspend fun version(): HydraResult<EngineVersions>

    /** `resolve(request_json)`; returns the raw info JSON. */
    public suspend fun resolve(requestJson: String): HydraResult<String>

    /** `start_download(job_json)`; returns the job handle. */
    public suspend fun startDownload(
        jobJson: String,
        onEvent: (String) -> Unit,
    ): HydraResult<Long>

    /** `cancel(handle)`. */
    public suspend fun cancel(handle: Long): HydraResult<Unit>

    /** `pause(handle)`; keeps `.part` files. */
    public suspend fun pause(handle: Long): HydraResult<Unit>

    /** `list_extractors()`; used by Diagnostics. */
    public suspend fun listExtractors(): HydraResult<List<String>>

    /** `self_test()`. */
    public suspend fun selfTest(): HydraResult<List<SelfTestStep>>

    public companion object {
        /** Bridge contract version; an installed engine with a different value is incompatible. */
        public const val BRIDGE_API: Int = 1
    }
}
