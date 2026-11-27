package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboardStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Keeps the goal page layout in the settings table; the keys are shared (see the app's SettingKeys). */
class StoreGoalDashboard(
    private val store: KeyValueStore,
) : GoalDashboardStore {
    override fun observe(): Flow<GoalDashboard> =
        combine(store.observe(ORDER), store.observe(HIDDEN)) { order, hidden -> GoalDashboard.decode(order, hidden) }

    override suspend fun save(dashboard: GoalDashboard) {
        store.put(ORDER, dashboard.layout.encodeOrder())
        store.put(HIDDEN, dashboard.layout.encodeHidden())
    }

    companion object {
        const val ORDER = "goals.dashboard.order"
        const val HIDDEN = "goals.dashboard.hidden"
    }
}
