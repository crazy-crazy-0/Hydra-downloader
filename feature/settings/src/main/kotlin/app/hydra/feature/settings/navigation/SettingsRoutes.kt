package app.hydra.feature.settings.navigation

import kotlinx.serialization.Serializable

/** Settings tab (§21). */
@Serializable
public object SettingsRoute

/** Cookie and login management. */
@Serializable
public object AccountsRoute

/** Storage destinations and free-space guard. */
@Serializable
public object StorageSettingsRoute

/** Download defaults: parallelism, retries, network policy. */
@Serializable
public object DownloadOptionsRoute

/** Advanced: extra args, proxy, user agent, reset. */
@Serializable
public object AdvancedSettingsRoute

/** About, licences and legal notice. */
@Serializable
public object AboutRoute
