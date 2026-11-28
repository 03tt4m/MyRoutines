package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboardStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Keeps the goal page layout in the settings table; the shared keys are synced (see the app's SettingKeys). */
class StoreGoalDashboard(
    private val store: KeyValueStore,
) : GoalDashboardStore {
    override fun observe(): Flow<GoalDashboard> =
        combine(store.observe(ORDER), store.observe(HIDDEN)) { order, hidden -> GoalDashboard.decode(order, hidden) }

    override fun observeFor(goalId: String): Flow<GoalDashboard> =
        combine(observe(), observeOverride(goalId)) { shared, override -> override ?: shared }

    override fun observeOverride(goalId: String): Flow<GoalDashboard?> =
        combine(store.observe(orderKey(goalId)), store.observe(hiddenKey(goalId))) { order, hidden ->
            if (order.isNullOrBlank()) null else GoalDashboard.decode(order, hidden)
        }

    override suspend fun save(dashboard: GoalDashboard) {
        store.put(ORDER, dashboard.layout.encodeOrder())
        store.put(HIDDEN, dashboard.layout.encodeHidden())
    }

    override suspend fun saveFor(goalId: String, dashboard: GoalDashboard) {
        store.put(orderKey(goalId), dashboard.layout.encodeOrder())
        store.put(hiddenKey(goalId), dashboard.layout.encodeHidden())
    }

    override suspend fun clearOverride(goalId: String) {
        store.put(orderKey(goalId), "")
        store.put(hiddenKey(goalId), "")
    }

    private fun orderKey(goalId: String) = "goals.dashboard.$goalId.order"

    private fun hiddenKey(goalId: String) = "goals.dashboard.$goalId.hidden"

    companion object {
        const val ORDER = "goals.dashboard.order"
        const val HIDDEN = "goals.dashboard.hidden"
    }
}
