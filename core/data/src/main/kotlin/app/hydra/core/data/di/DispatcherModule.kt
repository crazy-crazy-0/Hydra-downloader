package app.hydra.core.data.di

import app.hydra.core.common.DefaultDispatcher
import app.hydra.core.common.IoDispatcher
import app.hydra.core.common.PythonDispatcher
import app.hydra.core.common.QueueDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors
import javax.inject.Singleton

/** Injected dispatchers (§35). No `Dispatchers.*` literal outside this module. */
@Module
@InstallIn(SingletonComponent::class)
public object DispatcherModule {
    @Provides
    @IoDispatcher
    public fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    public fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    /** Single thread: the interpreter is not thread-safe for host-level calls (§37). */
    @Provides
    @Singleton
    @PythonDispatcher
    public fun providePythonDispatcher(): CoroutineDispatcher =
        Executors
            .newSingleThreadExecutor { runnable ->
                Thread(runnable, "hydra-python").apply { isDaemon = true }
            }.asCoroutineDispatcher()

    /** Serialises queue mutations so the ordering never interleaves (§46). */
    @Provides
    @Singleton
    @QueueDispatcher
    public fun provideQueueDispatcher(): CoroutineDispatcher =
        Executors
            .newSingleThreadExecutor { runnable ->
                Thread(runnable, "hydra-queue").apply { isDaemon = true }
            }.asCoroutineDispatcher()
}
