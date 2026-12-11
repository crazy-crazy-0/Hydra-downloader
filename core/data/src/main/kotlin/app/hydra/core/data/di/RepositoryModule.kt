package app.hydra.core.data.di

import app.hydra.core.data.repository.AuthRepositoryImpl
import app.hydra.core.data.repository.HistoryRepositoryImpl
import app.hydra.core.data.repository.JobRepositoryImpl
import app.hydra.core.data.repository.SettingsRepositoryImpl
import app.hydra.core.data.repository.StorageRepositoryImpl
import app.hydra.core.domain.repository.AuthRepository
import app.hydra.core.domain.repository.HistoryRepository
import app.hydra.core.domain.repository.JobRepository
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.domain.repository.StorageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds data-layer implementations (§35).
 *
 * `MediaRepository` and `EngineRepository` are bound in their engine modules, which own the
 * processes they talk to.
 */
@Module
@InstallIn(SingletonComponent::class)
public abstract class RepositoryModule {

    @Binds
    @Singleton
    public abstract fun bindJobRepository(impl: JobRepositoryImpl): JobRepository

    @Binds
    @Singleton
    public abstract fun bindHistoryRepository(impl: HistoryRepositoryImpl): HistoryRepository

    @Binds
    @Singleton
    public abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    public abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    public abstract fun bindStorageRepository(impl: StorageRepositoryImpl): StorageRepository
}
