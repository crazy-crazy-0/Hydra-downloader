package app.hydra.core.common

import javax.inject.Qualifier

/**
 * Qualifier for `Dispatchers.IO`-backed work.
 *
 * Every coroutine in Hydra takes its dispatcher from injection so tests can replace it.
 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
public annotation class IoDispatcher

/** Qualifier for CPU-bound work (parsing, planning, JSON mapping). */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
public annotation class DefaultDispatcher

/** Qualifier for the single-threaded dispatcher that owns interpreter calls (§37). */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
public annotation class PythonDispatcher

/** Qualifier for queue mutations, which must stay ordered (§46). */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
public annotation class QueueDispatcher
