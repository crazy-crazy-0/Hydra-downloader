package app.hydra.engine.ffmpeg.di

import app.hydra.engine.ffmpeg.FfmpegRunner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** FFmpeg process runner (§35). */
@Module
@InstallIn(SingletonComponent::class)
public object FfmpegEngineModule {

    @Provides
    @Singleton
    public fun provideFfmpegRunner(runner: FfmpegRunner): FfmpegRunner = runner
}
