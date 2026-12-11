package app.hydra.core.domain.repository

import app.hydra.core.model.HydraSettings
import kotlinx.coroutines.flow.Flow

/** User settings backed by DataStore (§56). */
public interface SettingsRepository {
    public val settings: Flow<HydraSettings>

    public suspend fun current(): HydraSettings

    public suspend fun update(transform: (HydraSettings) -> HydraSettings)
}
