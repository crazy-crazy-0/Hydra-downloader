package app.hydra.core.domain.usecase

import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.model.HydraSettings
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Streams settings for every screen that needs a preference. */
public class ObserveSettingsUseCase
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
    ) {
        public operator fun invoke(): Flow<HydraSettings> = settingsRepository.settings
    }

/** Applies one settings mutation. */
public class UpdateSettingUseCase
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
    ) {
        public suspend operator fun invoke(transform: (HydraSettings) -> HydraSettings) {
            settingsRepository.update(transform)
        }
    }
