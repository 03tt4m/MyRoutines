@file:Suppress("ktlint:standard:max-line-length")

package it.matteopinna.myroutines.feature.analytics.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.analytics.domain.GoalEventType
import it.matteopinna.myroutines.feature.analytics.domain.InsightType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqlAnalyticsHistoryTest : SqlAnalyticsSourceFixture() {
    @Test
    fun goalHistoryAndTickedMilestonesAreReadForThePeriod() =
        runTest {
            sql(
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, created_at, updated_at) VALUES ('g1', 'Studiare', 'TIME', '2026-11-01', 600, 600, 0, 0)",
            )
            sql(
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, state, created_at, updated_at, deleted_at) VALUES ('g2', 'Cancellato', 'TIME', '2026-11-01', 600, 600, 'ACTIVE', 0, 0, 1)",
            )
            sql(
                "INSERT INTO goal_event(id, goal_id, kind, happened_at) VALUES ('e1', 'g1', 'COMPLETED', ${at(
                    24,
                    10,
                )})",
            )
            sql("INSERT INTO goal_event(id, goal_id, kind, happened_at) VALUES ('e2', 'g1', 'RESIZED', ${at(10, 10)})")
            sql(
                "INSERT INTO goal_event(id, goal_id, kind, happened_at) VALUES ('e3', 'g2', 'COMPLETED', ${at(
                    24,
                    10,
                )})",
            )
            sql(
                "INSERT INTO goal_milestone(id, goal_id, title, reached_at, created_at, updated_at) VALUES ('m1', 'g1', 'Prima parte', ${at(
                    25,
                    9,
                )}, 0, 0)",
            )
            val data = data()
            assertEquals(1, data.goalEvents.size)
            assertEquals(GoalEventType.COMPLETED, data.goalEvents.single().type)
            assertEquals("Studiare", data.goalEvents.single().title)
            assertEquals("Prima parte", data.milestones.single().title)
            assertEquals(1, data.activeGoals)
        }

    @Test
    fun insightPreferencesSurviveInTheStore() =
        runTest {
            val store =
                object : KeyValueStore {
                    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

                    override fun observe(key: String): Flow<String?> = values.map { it[key] }

                    override suspend fun put(key: String, value: String) {
                        values.value = values.value + (key to value)
                    }
                }
            val preferences = StoreInsightPreferences(store)
            assertTrue(preferences.observe().first().enabled)

            preferences.setEnabled(false)
            preferences.setMuted(InsightType.BEST_HOURS, true)
            preferences.setMuted(InsightType.TIME_UP, true)
            preferences.setMuted(InsightType.TIME_UP, false)
            preferences.dismiss("k1")
            preferences.dismiss("k2")
            preferences.dismiss("k1")

            val settings = preferences.observe().first()
            assertEquals(false, settings.enabled)
            assertEquals(setOf(InsightType.BEST_HOURS), settings.mutedTypes)
            assertEquals(setOf("k1", "k2"), settings.dismissed)
        }
}
