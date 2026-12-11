package app.hydra.core.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

/** DataStore file name and key names for §56 settings. */
public object SettingsKeys {
    public const val FILE_NAME: String = "hydra_settings"

    public const val MAX_PARALLEL: String = "max_parallel"
    public const val RETRIES: String = "retries"
    public const val FRAGMENT_CONCURRENCY: String = "fragment_concurrency"
    public const val USE_ARIA2: String = "use_aria2"
    public const val ARIA2_CONNECTIONS: String = "aria2_connections"
    public const val RATE_LIMIT_BPS: String = "rate_limit_bps"
    public const val NETWORK_POLICY: String = "network_policy"
    public const val VIDEO_DESTINATION: String = "video_destination"
    public const val AUDIO_DESTINATION: String = "audio_destination"
    public const val DEFAULT_PRESET: String = "default_preset"
    public const val AUDIO_FORMAT: String = "audio_format"
    public const val MP3_QUALITY: String = "mp3_quality"
    public const val EMBED_METADATA: String = "embed_metadata"
    public const val EMBED_THUMBNAIL: String = "embed_thumbnail"
    public const val EMBED_SUBS: String = "embed_subs"
    public const val SUBTITLE_LANGS: String = "subtitle_langs"
    public const val FILENAME_TEMPLATE: String = "filename_template"
    public const val COLLISION_POLICY: String = "collision_policy"
    public const val CLIPBOARD_DETECT: String = "clipboard_detect"
    public const val OPEN_SUPPORTED_LINKS: String = "open_supported_links"
    public const val THEME: String = "theme"
    public const val DYNAMIC_COLOR: String = "dynamic_color"
    public const val AMOLED: String = "amoled"
    public const val REDUCE_MOTION: String = "reduce_motion"
    public const val NOTIFY_ON_COMPLETE: String = "notify_on_complete"
    public const val LOCK_SCREEN_PRIVATE: String = "lock_screen_private"
    public const val AUTO_UPDATE_CHECK: String = "auto_update_check"
    public const val UPDATE_CHANNEL: String = "update_channel"
    public const val LEGAL_ACCEPTED: String = "legal_accepted"
    public const val PROXY: String = "proxy"
    public const val DEMO_MODE: String = "demo_mode"
}

/** Type alias so call sites read naturally. */
public typealias SettingsDataStore = DataStore<Preferences>
