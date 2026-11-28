package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Shared across synced devices; an absent or unknown value preserves the existing serious-only behavior. */
class ConflictConfirmationSettings(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<ConflictConfirmationPolicy> =
        store.observe(KEY).map(ConflictConfirmationPolicy::fromStorage)

    suspend fun set(policy: ConflictConfirmationPolicy) = store.put(KEY, policy.name)

    companion object {
        const val KEY = "calendar.conflict_confirmation"
    }
}
