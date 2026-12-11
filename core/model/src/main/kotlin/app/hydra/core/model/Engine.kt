package app.hydra.core.model

/** Independently versioned engine modules (§42). */
public enum class EngineModule {
    PYTHON,
    YTDLP,
    FFMPEG,
    ARIA2,
}

/** Install lifecycle of an engine module (§43). */
public enum class EngineInstallStatus {
    INSTALLED,
    PENDING,
    FAILED,
    ROLLED_BACK,
}

/** One row of the install log used for rollback. */
public data class EngineInstall(
    val id: Long,
    val module: EngineModule,
    val version: String,
    val path: String,
    val sha256: String,
    val installedAt: Long,
    val status: EngineInstallStatus,
)

/** Runtime versions reported by the bridge (§38.1). */
public data class EngineVersions(
    val bridgeApi: Int,
    val python: String,
    val ytDlp: String,
    val extractors: Int,
)

/** One available engine update. */
public data class UpdateInfo(
    val module: EngineModule,
    val version: String,
    val sizeBytes: Long,
    val changelog: String?,
    val minBridgeApi: Int,
    val isInstalled: Boolean,
)

/** One step of the diagnostics self-test (§59). */
public data class SelfTestStep(
    val name: String,
    val passed: Boolean,
    val detail: String,
)

/** A place files can be written to. */
public data class Destination(
    val uri: String?,
    val label: String,
    val kind: DestinationKind,
)

/** Kind of storage destination (§50). */
public enum class DestinationKind {
    MEDIA_STORE_VIDEO,
    MEDIA_STORE_AUDIO,
    SAF_TREE,
    APP_PRIVATE,
}

/** A cookie set held in the vault, indexed in Room. */
public data class CookieDomain(
    val domain: String,
    val count: Int,
    val expiresAt: Long?,
    val updatedAt: Long,
)
