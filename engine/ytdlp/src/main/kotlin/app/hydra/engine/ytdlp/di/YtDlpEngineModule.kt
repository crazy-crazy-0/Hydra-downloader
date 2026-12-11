package app.hydra.engine.ytdlp.di

import app.hydra.core.domain.repository.MediaRepository
import app.hydra.engine.ytdlp.YtDlpMediaRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds metadata resolution (§35). */
@Module
@InstallIn(SingletonComponent::class)
public abstract class YtDlpEngineModule {

    @Binds
    @Singleton
    public abstract fun bindMediaRepository(impl: YtDlpMediaRepository): MediaRepository
}
