package it.matteopinna.myroutines.database.ledger

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND

class TaskDurationLearnerTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private val settings = MapSettings()
    private val learner = TaskDurationLearner(database, settings)
    private var counter = 0

    private fun entry(
        durationMs: Long,
        taskId: String = "t1",
        title: String = "Studio",
        outcome: String = "COMPLETED",
    ): String {
        val id = "a${++counter}"
        database.activityEntryQueries.insert(
            id,
            "TIMER",
            title,
            taskId,
            null,
            0,
            durationMs,
            durationMs,
            0,
            outcome,
            "",
            "device",
            0,
            0,
            0,
            null,
            null,
        )
        return id
    }

    @Test
    fun noDataOrASingleEntrySuggestsNothing() {
        assertNull(learner.suggestedEstimateMinutes("t1", "Studio"))
        entry(30 * MINUTE)
        assertNull(learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun twoEntriesGiveTheirMean() {
        entry(20 * MINUTE)
        entry(40 * MINUTE)
        assertEquals(30, learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun anOddNumberOfEntriesGivesTheMiddleOne() {
        listOf(90, 10, 25).forEach { entry(it * MINUTE) }
        assertEquals(25, learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun anEvenNumberOfEntriesGivesTheMeanOfTheMiddleTwo() {
        listOf(90, 10, 30, 20).forEach { entry(it * MINUTE) }
        assertEquals(25, learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun theSameTaskWinsOverTheSameTitle() {
        entry(10 * MINUTE, taskId = "t1")
        entry(10 * MINUTE, taskId = "t1")
        repeat(3) { entry(50 * MINUTE, taskId = "other") }
        assertEquals(10, learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun theTitleIsUsedWithoutCaseWhenTheTaskHasTooFewEntries() {
        entry(10 * MINUTE, taskId = "t1", title = "studio")
        entry(30 * MINUTE, taskId = "other", title = "STUDIO")
        entry(500 * MINUTE, taskId = "unrelated", title = "Palestra")
        assertEquals(20, learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun deletedAndUnfinishedEntriesDoNotCount() {
        entry(10 * MINUTE)
        val deleted = entry(100 * MINUTE)
        database.activityEntryQueries.setDeleted(deletedAt = 1, updatedAt = 1, id = deleted)
        entry(100 * MINUTE, outcome = "INTERRUPTED")
        assertNull(learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun aMedianUnderAMinuteIsOneMinute() {
        entry(10 * SECOND)
        entry(20 * SECOND)
        assertEquals(1, learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun theSuggestionFitsTheEstimateField() {
        entry(20_000 * MINUTE)
        entry(20_000 * MINUTE)
        assertEquals(9_999, learner.suggestedEstimateMinutes("t1", "Studio"))
    }

    @Test
    fun learningIsOnUnlessThePreferenceSaysNo() =
        runTest {
            assertTrue(learner.observeEnabled().first())
            settings.put("planner.duration_learning_enabled", "false")
            assertFalse(learner.observeEnabled().first())
            // A reset of the settings stores an empty value: back to the default.
            settings.put("planner.duration_learning_enabled", "")
            assertTrue(learner.observeEnabled().first())
        }
}

private class MapSettings : KeyValueStore {
    private val data = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = data.map { it[key] }

    override suspend fun put(key: String, value: String) {
        data.value = data.value + (key to value)
    }
}
