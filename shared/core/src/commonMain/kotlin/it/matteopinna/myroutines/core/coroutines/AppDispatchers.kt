package it.matteopinna.myroutines.core.coroutines

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Injected so tests can replace them with a test dispatcher. */
data class AppDispatchers(
    val io: CoroutineDispatcher,
    val default: CoroutineDispatcher,
    val main: CoroutineDispatcher,
) {
    companion object {
        fun platform(): AppDispatchers =
            AppDispatchers(
                io = ioDispatcher(),
                default = Dispatchers.Default,
                main = Dispatchers.Main,
            )
    }
}

internal expect fun ioDispatcher(): CoroutineDispatcher
