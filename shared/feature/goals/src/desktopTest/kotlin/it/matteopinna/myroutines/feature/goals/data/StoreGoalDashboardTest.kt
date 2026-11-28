package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.goals.domain.GoalDashboard
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StoreGoalDashboardTest {
    private class FakeStore : KeyValueStore {
        val data = MutableStateFlow<Map<String, String>>(emptyMap())

        override fun observe(key: String): Flow<String?> = data.map { it[key] }

        override suspend fun put(key: String, value: String) {
            data.value = data.value + (key to value)
        }
    }

    @Test
    fun overrideFallsBackToSharedAndCanBeCleared() =
        runTest {
            val store = FakeStore()
            val repository = StoreGoalDashboard(store)

            // Shared default: EVENTS hidden for everyone.
            repository.save(GoalDashboard().toggled(GoalWidget.EVENTS))
            assertTrue(GoalWidget.EVENTS in repository.observeFor("g1").first().hidden)

            // A per-goal override hides TREND instead, only for g1.
            repository.saveFor("g1", GoalDashboard().toggled(GoalWidget.TREND))
            val g1 = repository.observeFor("g1").first()
            assertTrue(GoalWidget.TREND in g1.hidden)
            assertTrue(GoalWidget.EVENTS !in g1.hidden)
            assertTrue(repository.observeOverride("g1").first() != null)

            // Another goal still follows the shared layout.
            assertTrue(GoalWidget.EVENTS in repository.observeFor("g2").first().hidden)
            assertNull(repository.observeOverride("g2").first())

            // Clearing the override brings g1 back to the shared layout.
            repository.clearOverride("g1")
            assertNull(repository.observeOverride("g1").first())
            val back = repository.observeFor("g1").first()
            assertTrue(GoalWidget.EVENTS in back.hidden)
            assertEquals(GoalDashboard().toggled(GoalWidget.EVENTS), back)
        }
}
