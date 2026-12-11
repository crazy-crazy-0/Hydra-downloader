package app.hydra.engine.updater

import kotlinx.serialization.Serializable

/** One engine release in the signed manifest (§43). */
@Serializable
public data class ManifestEntry(
    val module: String,
    val version: String,
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
    val minBridgeApi: Int,
    val changelog: String? = null,
)

/** The whole manifest, fetched from a pinned host and verified before use. */
@Serializable
public data class EngineManifest(
    val channel: String,
    val generatedAt: String,
    val entries: List<ManifestEntry>,
    /** Base64 RSA signature over the canonical JSON of [entries]. */
    val signature: String? = null,
)
