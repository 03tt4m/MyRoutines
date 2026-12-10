package it.matteopinna.myroutines.core.work

import kotlinx.coroutines.flow.Flow

/** The tasks that, as things stand, will end after their hard deadline. Implemented by the Planner. */
fun interface LateTaskSource {
    fun observe(): Flow<Set<String>>
}
