package app.hydra.feature.queue.navigation

import kotlinx.serialization.Serializable

/** One job, opened from the queue row (§21, §24.3). */
@Serializable
public data class JobDetailRoute(
    val id: Long,
)
