package app.hydra.feature.history.navigation

import kotlinx.serialization.Serializable

/** History tab (§21). */
@Serializable
public object HistoryRoute

/** One archived item. */
@Serializable
public data class HistoryDetailRoute(
    val id: Long,
)
