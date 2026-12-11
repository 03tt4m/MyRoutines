package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SeriesRestartTest : RecurrenceAndDependencyFixture() {
    private val tomorrow = MONDAY.plus(1, DateTimeUnit.DAY)
    private val rule = RecurrenceRule(RepeatFrequency.DAILY, until = MONDAY.plus(6, DateTimeUnit.DAY), horizonDays = 30)

    private suspend fun repeatingWithoutADay(): String {
        val id = create("Antibiotico", due = null)
        series.setRule(id, rule)
        return id
    }

    private fun dateIt(id: String) {
        driver.execute(
            null,
            "UPDATE task SET planned_date = '$tomorrow', planned_minute = 540, due_date = NULL WHERE id = '$id'",
            0,
        )
    }

    private fun live(id: String) =
        database.taskQueries
            .selectOccurrences(
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!,
            ).executeAsList()

    @Test
    fun aSeriesJustMadeStartsAgainFromTheDayTheTaskGetsAfterwards() =
        runTest {
            val id = repeatingWithoutADay()
            dateIt(id)

            assertTrue(series.isNewSeries(id))
            assertEquals(true, assertIs<Outcome.Success<Boolean>>(series.restartIfNew(id)).value)

            val own = live(id).filter { it.deleted_at == null }.sortedBy { it.occurrence_date }
            assertEquals((1..6).map { MONDAY.plus(it, DateTimeUnit.DAY).toString() }, own.map { it.occurrence_date })
            // Every time keeps the day and the hour, so each is on Calendar and none is on Tasks by itself.
            assertTrue(own.all { it.planned_date == it.occurrence_date && it.planned_minute == 540L })
            assertEquals(1, own.map { it.recurrence_id }.distinct().size)
        }

    @Test
    fun aSeriesWithHistoryIsNeitherNewNorRestarted() =
        runTest {
            val id = repeatingWithoutADay()
            dateIt(id)
            database.taskQueries.updateState(
                "COMPLETED",
                clock.now().toEpochMilliseconds(),
                clock.now().toEpochMilliseconds(),
                id,
            )

            assertFalse(series.isNewSeries(id))
            assertEquals(false, assertIs<Outcome.Success<Boolean>>(series.restartIfNew(id)).value)
        }

    @Test
    fun occurrencesMadeWithAnHourButOnlyADeadlineBecomePlannedByTheUpkeep() =
        runTest {
            val id = repeatingWithoutADay()
            val recurrence =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .recurrence_id!!
            driver.execute(null, "UPDATE task SET planned_minute = 540 WHERE recurrence_id = '$recurrence'", 0)

            recurrences.maintainAll(MONDAY)

            val own = live(id)
            assertTrue(own.size > 1)
            assertTrue(own.all { it.planned_date == it.occurrence_date && it.due_date == null })
        }
}
