package app.hydra.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.hydra.core.data.prefs.SettingsKeys
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.model.HydraSettings
import app.hydra.core.model.SettingsDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore-backed settings.
 *
 * Invalid stored values are coerced to defaults, never surfaced (§56).
 */
@Singleton
public class SettingsRepositoryImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SettingsRepository {
        override val settings: Flow<HydraSettings> = dataStore.data.map(::toSettings)

        override suspend fun current(): HydraSettings = settings.first()

        override suspend fun update(transform: (HydraSettings) -> HydraSettings) {
            val next = transform(current())
            dataStore.edit { prefs ->
                prefs[intPreferencesKey(SettingsKeys.MAX_PARALLEL)] =
                    next.maxParallel.coerceIn(SettingsDefaults.MAX_PARALLEL_RANGE)
                prefs[intPreferencesKey(SettingsKeys.RETRIES)] = next.retries.coerceIn(0, 10)
                prefs[intPreferencesKey(SettingsKeys.FRAGMENT_CONCURRENCY)] = next.fragmentConcurrency.coerceIn(1, 16)
                prefs[booleanPreferencesKey(SettingsKeys.USE_ARIA2)] = next.useAria2
                prefs[intPreferencesKey(SettingsKeys.ARIA2_CONNECTIONS)] = next.aria2Connections.coerceIn(1, 16)
                prefs[longPreferencesKey(SettingsKeys.RATE_LIMIT_BPS)] = next.rateLimitBps.coerceAtLeast(0)
                prefs[stringPreferencesKey(SettingsKeys.NETWORK_POLICY)] = next.networkPolicy.name
                next.videoDestination?.let { prefs[stringPreferencesKey(SettingsKeys.VIDEO_DESTINATION)] = it }
                next.audioDestination?.let { prefs[stringPreferencesKey(SettingsKeys.AUDIO_DESTINATION)] = it }
                prefs[stringPreferencesKey(SettingsKeys.DEFAULT_PRESET)] = next.defaultPreset.name
                prefs[stringPreferencesKey(SettingsKeys.AUDIO_FORMAT)] = next.audioFormat.name
                prefs[stringPreferencesKey(SettingsKeys.MP3_QUALITY)] = next.mp3Quality
                prefs[booleanPreferencesKey(SettingsKeys.EMBED_METADATA)] = next.embedMetadata
                prefs[booleanPreferencesKey(SettingsKeys.EMBED_THUMBNAIL)] = next.embedThumbnail
                prefs[booleanPreferencesKey(SettingsKeys.EMBED_SUBS)] = next.embedSubs
                prefs[stringPreferencesKey(SettingsKeys.SUBTITLE_LANGS)] = next.subtitleLangs.joinToString(",")
                prefs[stringPreferencesKey(SettingsKeys.FILENAME_TEMPLATE)] = next.filenameTemplate
                prefs[stringPreferencesKey(SettingsKeys.COLLISION_POLICY)] = next.collisionPolicy.name
                prefs[booleanPreferencesKey(SettingsKeys.CLIPBOARD_DETECT)] = next.clipboardDetect
                prefs[booleanPreferencesKey(SettingsKeys.OPEN_SUPPORTED_LINKS)] = next.openSupportedLinks
                prefs[stringPreferencesKey(SettingsKeys.THEME)] = next.theme.name
                prefs[booleanPreferencesKey(SettingsKeys.DYNAMIC_COLOR)] = next.dynamicColor
                prefs[booleanPreferencesKey(SettingsKeys.AMOLED)] = next.amoled
                prefs[booleanPreferencesKey(SettingsKeys.REDUCE_MOTION)] = next.reduceMotion
                prefs[booleanPreferencesKey(SettingsKeys.NOTIFY_ON_COMPLETE)] = next.notifyOnComplete
                prefs[booleanPreferencesKey(SettingsKeys.LOCK_SCREEN_PRIVATE)] = next.lockScreenPrivate
                prefs[booleanPreferencesKey(SettingsKeys.AUTO_UPDATE_CHECK)] = next.autoUpdateCheck
                prefs[stringPreferencesKey(SettingsKeys.UPDATE_CHANNEL)] = next.updateChannel.name
                prefs[booleanPreferencesKey(SettingsKeys.LEGAL_ACCEPTED)] = next.legalAccepted
                next.proxy?.let { prefs[stringPreferencesKey(SettingsKeys.PROXY)] = it }
                prefs[booleanPreferencesKey(SettingsKeys.DEMO_MODE)] = next.demoMode
            }
        }

        private fun toSettings(prefs: Preferences): HydraSettings {
            val defaults = HydraSettings()
            return HydraSettings(
                maxParallel =
                    (prefs[intPreferencesKey(SettingsKeys.MAX_PARALLEL)] ?: defaults.maxParallel)
                        .coerceIn(SettingsDefaults.MAX_PARALLEL_RANGE),
                retries = prefs[intPreferencesKey(SettingsKeys.RETRIES)] ?: defaults.retries,
                fragmentConcurrency =
                    prefs[intPreferencesKey(SettingsKeys.FRAGMENT_CONCURRENCY)]
                        ?: defaults.fragmentConcurrency,
                useAria2 = prefs[booleanPreferencesKey(SettingsKeys.USE_ARIA2)] ?: defaults.useAria2,
                aria2Connections =
                    prefs[
                        intPreferencesKey(
                            SettingsKeys.ARIA2_CONNECTIONS,
                        ),
                    ] ?: defaults.aria2Connections,
                rateLimitBps = prefs[longPreferencesKey(SettingsKeys.RATE_LIMIT_BPS)] ?: defaults.rateLimitBps,
                networkPolicy =
                    enumOrDefault(
                        prefs[stringPreferencesKey(SettingsKeys.NETWORK_POLICY)],
                        defaults.networkPolicy,
                    ),
                videoDestination = prefs[stringPreferencesKey(SettingsKeys.VIDEO_DESTINATION)],
                audioDestination = prefs[stringPreferencesKey(SettingsKeys.AUDIO_DESTINATION)],
                defaultPreset =
                    enumOrDefault(
                        prefs[stringPreferencesKey(SettingsKeys.DEFAULT_PRESET)],
                        defaults.defaultPreset,
                    ),
                audioFormat =
                    enumOrDefault(
                        prefs[stringPreferencesKey(SettingsKeys.AUDIO_FORMAT)],
                        defaults.audioFormat,
                    ),
                mp3Quality = prefs[stringPreferencesKey(SettingsKeys.MP3_QUALITY)] ?: defaults.mp3Quality,
                embedMetadata = prefs[booleanPreferencesKey(SettingsKeys.EMBED_METADATA)] ?: defaults.embedMetadata,
                embedThumbnail = prefs[booleanPreferencesKey(SettingsKeys.EMBED_THUMBNAIL)] ?: defaults.embedThumbnail,
                embedSubs = prefs[booleanPreferencesKey(SettingsKeys.EMBED_SUBS)] ?: defaults.embedSubs,
                subtitleLangs =
                    prefs[stringPreferencesKey(SettingsKeys.SUBTITLE_LANGS)]
                        ?.split(",")
                        ?.filter { it.isNotBlank() } ?: defaults.subtitleLangs,
                filenameTemplate =
                    prefs[stringPreferencesKey(SettingsKeys.FILENAME_TEMPLATE)]
                        ?: defaults.filenameTemplate,
                collisionPolicy =
                    enumOrDefault(
                        prefs[stringPreferencesKey(SettingsKeys.COLLISION_POLICY)],
                        defaults.collisionPolicy,
                    ),
                clipboardDetect =
                    prefs[
                        booleanPreferencesKey(
                            SettingsKeys.CLIPBOARD_DETECT,
                        ),
                    ] ?: defaults.clipboardDetect,
                openSupportedLinks =
                    prefs[booleanPreferencesKey(SettingsKeys.OPEN_SUPPORTED_LINKS)]
                        ?: defaults.openSupportedLinks,
                theme = enumOrDefault(prefs[stringPreferencesKey(SettingsKeys.THEME)], defaults.theme),
                dynamicColor = prefs[booleanPreferencesKey(SettingsKeys.DYNAMIC_COLOR)] ?: defaults.dynamicColor,
                amoled = prefs[booleanPreferencesKey(SettingsKeys.AMOLED)] ?: defaults.amoled,
                reduceMotion = prefs[booleanPreferencesKey(SettingsKeys.REDUCE_MOTION)] ?: defaults.reduceMotion,
                notifyOnComplete =
                    prefs[booleanPreferencesKey(SettingsKeys.NOTIFY_ON_COMPLETE)]
                        ?: defaults.notifyOnComplete,
                lockScreenPrivate =
                    prefs[booleanPreferencesKey(SettingsKeys.LOCK_SCREEN_PRIVATE)]
                        ?: defaults.lockScreenPrivate,
                autoUpdateCheck =
                    prefs[booleanPreferencesKey(SettingsKeys.AUTO_UPDATE_CHECK)]
                        ?: defaults.autoUpdateCheck,
                updateChannel =
                    enumOrDefault(
                        prefs[stringPreferencesKey(SettingsKeys.UPDATE_CHANNEL)],
                        defaults.updateChannel,
                    ),
                legalAccepted =
                    prefs[
                        booleanPreferencesKey(
                            SettingsKeys.LEGAL_ACCEPTED,
                        ),
                    ] ?: defaults.legalAccepted,
                proxy = prefs[stringPreferencesKey(SettingsKeys.PROXY)],
                demoMode = prefs[booleanPreferencesKey(SettingsKeys.DEMO_MODE)] ?: defaults.demoMode,
            )
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(
            raw: String?,
            fallback: T,
        ): T = raw?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: fallback
    }
