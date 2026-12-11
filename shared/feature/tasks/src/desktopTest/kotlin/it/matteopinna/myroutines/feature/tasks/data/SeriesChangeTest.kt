package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class SeriesChangeTest : RecurrenceAndDependencyFixture() {
    private fun weekly(vararg days: DayOfWeek) =
        RecurrenceRule(RepeatFrequency.WEEKLY, days = days.toSet(), horizonDays = 13)

    private suspend fun days() = open().mapNotNull { it.dueDate }.sorted()

    private fun november(day: Int) = LocalDate(2026, 11, day)

    @Test
    fun newWeekdaysReplaceTheOccurrencesNotArrivedYet() =
        runTest {
            val first = create("Aspirapolvere", due = november(24))
            series.setRule(first, weekly(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))
            val thursday = open().single { it.dueDate == november(26) }

            series.setRule(thursday.id, weekly(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))

            assertEquals(listOf(november(24), november(26), november(30), LocalDate(2026, 12, 2)), days().take(4))
        }

    @Test
    fun aDayNeverGetsTwoOccurrences() =
        runTest {
            val first = create("Aspirapolvere", due = november(24))
            series.setRule(first, weekly(DayOfWeek.TUESDAY))

            series.setRule(first, weekly(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))

            assertEquals(days().distinct(), days())
        }

    @Test
    fun aChangeForOneOccurrenceIsNotPassedOn() =
        runTest {
            val first = create("Aspirapolvere")
            series.setRule(first, RecurrenceRule(RepeatFrequency.WEEKLY))
            val before = series.snapshot(first)!!
            tasks.updateDetails(first, TaskDetails(title = "Solo oggi anche il balcone", dueDate = MONDAY))
            series.applyEdit(first, before, SeriesReach.THIS)

            tasks.setState(first, TaskState.COMPLETED)

            assertEquals("Aspirapolvere", open().single().title)
        }

    @Test
    fun aChangeForTheFollowingReachesTheOpenOnes() =
        runTest {
            val first = create("Aspirapolvere", due = november(24))
            series.setRule(first, weekly(DayOfWeek.TUESDAY))
            val before = series.snapshot(first)!!
            tasks.updateDetails(first, TaskDetails(title = "Lavapavimenti", dueDate = november(24)))

            series.applyEdit(first, before, SeriesReach.FOLLOWING)

            assertEquals(setOf("Lavapavimenti"), open().map { it.title }.toSet())
        }

    @Test
    fun aChangeForAllReachesTheEarlierOpenOnesToo() =
        runTest {
            val first = create("Aspirapolvere", due = november(24))
            series.setRule(first, weekly(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))
            val thursday = open().single { it.dueDate == november(26) }
            val before = series.snapshot(thursday.id)!!
            tasks.updateDetails(thursday.id, TaskDetails(title = "Lavapavimenti", dueDate = november(26)))

            series.applyEdit(thursday.id, before, SeriesReach.ALL)

            assertEquals(setOf("Lavapavimenti"), open().map { it.title }.toSet())
        }

    @Test
    fun aChangeForAllCanBeTakenBack() =
        runTest {
            val first = create("Aspirapolvere", due = november(24))
            series.setRule(first, weekly(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))
            val before = series.snapshot(first)!!
            val captured = series.capture(first)!!
            tasks.updateDetails(first, TaskDetails(title = "Lavapavimenti", dueDate = november(24)))
            series.applyEdit(first, before, SeriesReach.ALL)

            series.restore(captured)

            assertEquals(setOf("Aspirapolvere"), open().map { it.title }.toSet())
        }
}
