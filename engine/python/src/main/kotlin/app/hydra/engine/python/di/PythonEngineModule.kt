package app.hydra.engine.python.di

import app.hydra.engine.python.PythonBridge
import app.hydra.engine.python.PythonBridgeImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds the interpreter bridge (§35). */
@Module
@InstallIn(SingletonComponent::class)
public abstract class PythonEngineModule {

    @Binds
    @Singleton
    public abstract fun bindPythonBridge(impl: PythonBridgeImpl): PythonBridge
}
