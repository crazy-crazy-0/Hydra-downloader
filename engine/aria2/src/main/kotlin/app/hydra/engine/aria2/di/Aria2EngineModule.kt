package app.hydra.engine.aria2.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * aria2 has no bindings of its own: [app.hydra.engine.aria2.Aria2Runner] and
 * [app.hydra.engine.aria2.Aria2RpcClient] are constructor-injected, and the OkHttpClient they share
 * comes from `:core:data`'s NetworkModule.
 */
@Module
@InstallIn(SingletonComponent::class)
public object Aria2EngineModule
