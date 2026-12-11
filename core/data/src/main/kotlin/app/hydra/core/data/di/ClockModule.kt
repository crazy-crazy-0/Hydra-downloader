package app.hydra.core.data.di

import app.hydra.core.common.HydraClock
import app.hydra.core.common.SystemHydraClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Wall clock injection (§35). */
@Module
@InstallIn(SingletonComponent::class)
public object ClockModule {

    @Provides
    @Singleton
    public fun provideClock(): HydraClock = SystemHydraClock()
}
