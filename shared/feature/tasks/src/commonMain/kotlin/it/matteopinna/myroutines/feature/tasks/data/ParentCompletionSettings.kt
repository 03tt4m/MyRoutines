package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Shared by every device: what happens when a parent is completed is a habit of the person. */
class ParentCompletionSettings(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<ParentCompletion> = store.observe(KEY).map(ParentCompletion::fromStorage)

    suspend fun current(): ParentCompletion = observe().first()

    suspend fun set(value: ParentCompletion) = store.put(KEY, value.name)

    companion object {
        const val KEY = "tasks.parent_completion"
    }
}
