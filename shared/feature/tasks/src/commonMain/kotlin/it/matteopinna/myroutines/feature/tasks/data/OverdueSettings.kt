package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Shared by every device: how late tasks are handled is a habit of the person, not of the phone. */
class OverdueSettings(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<OverduePolicy> = store.observe(KEY_POLICY).map(OverduePolicy::fromStorage)

    suspend fun current(): OverduePolicy = observe().first()

    suspend fun set(policy: OverduePolicy) = store.put(KEY_POLICY, policy.name)

    private companion object {
        const val KEY_POLICY = "tasks.overdue_policy"
    }
}
