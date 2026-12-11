package app.hydra.core.model

/** Theme selection (§29). */
public enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED,
}

/** When downloads may run (§56). */
public enum class NetworkPolicy {
    ANY,
    WIFI_ONLY,
}

/** Update channel for engine modules. */
public enum class UpdateChannel {
    STABLE,
    BETA,
}

/** All user settings (§56). Defaults live in [SettingsDefaults]. */
public data class HydraSettings(
    val maxParallel: Int = 2,
    val retries: Int = 3,
    val fragmentConcurrency: Int = 4,
    val useAria2: Boolean = false,
    val aria2Connections: Int = 8,
    val rateLimitBps: Long = 0L,
    val networkPolicy: NetworkPolicy = NetworkPolicy.ANY,
    val videoDestination: String? = null,
    val audioDestination: String? = null,
    val defaultPreset: Preset = Preset.BEST,
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val mp3Quality: String = "V2",
    val embedMetadata: Boolean = true,
    val embedThumbnail: Boolean = true,
    val embedSubs: Boolean = false,
    val subtitleLangs: List<String> = listOf("en"),
    val filenameTemplate: String = SettingsDefaults.VIDEO_TEMPLATE,
    val collisionPolicy: CollisionPolicy = CollisionPolicy.RENAME,
    val clipboardDetect: Boolean = true,
    val openSupportedLinks: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val amoled: Boolean = false,
    val reduceMotion: Boolean = false,
    val notifyOnComplete: Boolean = true,
    val lockScreenPrivate: Boolean = true,
    val autoUpdateCheck: Boolean = true,
    val updateChannel: UpdateChannel = UpdateChannel.STABLE,
    val legalAccepted: Boolean = false,
    val proxy: String? = null,
    /** Skeleton flag: serve sample metadata and simulated progress instead of calling engines. */
    val demoMode: Boolean = true,
)

/** Single source of truth for defaults (§56). */
public object SettingsDefaults {
    public const val VIDEO_TEMPLATE: String = "%(title).150B [%(id)s].%(ext)s"
    public const val AUDIO_TEMPLATE: String = "%(artist,uploader)s - %(title).120B.%(ext)s"
    public const val PLAYLIST_TEMPLATE: String = "%(playlist_index)03d - %(title).120B.%(ext)s"
    public const val MAX_PARALLEL_RANGE: IntRange = 1..5
}
