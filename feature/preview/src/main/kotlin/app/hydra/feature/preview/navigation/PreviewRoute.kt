package app.hydra.feature.preview.navigation

import kotlinx.serialization.Serializable

/**
 * Preview is keyed by URL rather than by a persisted request id: the job row is created when the
 * user confirms on this screen (§24.2, §80.8). See docs/adr/0005-preview-route-key.md.
 */
@Serializable
public data class PreviewRoute(
    val url: String,
)
