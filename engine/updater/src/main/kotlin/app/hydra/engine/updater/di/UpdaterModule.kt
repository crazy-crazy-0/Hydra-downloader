package app.hydra.engine.updater.di

import app.hydra.core.domain.repository.EngineRepository
import app.hydra.engine.updater.UpdateManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds engine management (§35). The HTTP client comes from `:core:data`. */
@Module
@InstallIn(SingletonComponent::class)
public abstract class UpdaterModule {

    @Binds
    @Singleton
    public abstract fun bindEngineRepository(impl: UpdateManager): EngineRepository
}
