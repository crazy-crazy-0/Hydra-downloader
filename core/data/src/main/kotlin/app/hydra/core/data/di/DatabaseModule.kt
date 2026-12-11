package app.hydra.core.data.di

import android.content.Context
import androidx.room.Room
import app.hydra.core.database.HydraDatabase
import app.hydra.core.database.dao.CookieDomainDao
import app.hydra.core.database.dao.EngineInstallDao
import app.hydra.core.database.dao.HistoryDao
import app.hydra.core.database.dao.JobDao
import app.hydra.core.database.dao.JobEventDao
import app.hydra.core.database.dao.ResolveCacheDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Room setup (§35, §53). */
@Module
@InstallIn(SingletonComponent::class)
public object DatabaseModule {
    @Provides
    @Singleton
    public fun provideDatabase(
        @ApplicationContext context: Context,
    ): HydraDatabase =
        Room
            .databaseBuilder(context, HydraDatabase::class.java, "hydra.db")
            // §53: destructive fallback is forbidden; migrations are written by hand.
            .setJournalMode(androidx.room.RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()

    @Provides
    public fun provideJobDao(database: HydraDatabase): JobDao = database.jobDao()

    @Provides
    public fun provideJobEventDao(database: HydraDatabase): JobEventDao = database.jobEventDao()

    @Provides
    public fun provideHistoryDao(database: HydraDatabase): HistoryDao = database.historyDao()

    @Provides
    public fun provideResolveCacheDao(database: HydraDatabase): ResolveCacheDao = database.resolveCacheDao()

    @Provides
    public fun provideCookieDomainDao(database: HydraDatabase): CookieDomainDao = database.cookieDomainDao()

    @Provides
    public fun provideEngineInstallDao(database: HydraDatabase): EngineInstallDao = database.engineInstallDao()
}
