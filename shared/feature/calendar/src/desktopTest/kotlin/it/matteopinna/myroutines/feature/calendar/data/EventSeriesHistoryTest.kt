package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Taking the repetition off all of a series that already had days keeps those days (today is 2 November). */
class EventSeriesHistoryTest : SqlCalendarRepositoriesFixture() {
    private val october19 = LocalDate(2026, 10, 19)
    private val started = weekly.copy(startDate = october19, endDate = october19)

    @Test
    fun stoppingAllFromAComingOccurrenceKeepsThePastDays() =
        runTest {
            val id = save(started)
            val ninth = LocalDate(2026, 11, 9)
            events.saveOccurrence(
                id,
                ninth,
                started.copy(startDate = ninth, endDate = ninth, recurrence = Recurrence.NONE),
                EditScope.ALL,
            )

            assertEquals(
                listOf(october19, LocalDate(2026, 10, 26), ninth),
                starts(october19, LocalDate(2026, 11, 23)).map { it.second },
            )
        }

    @Test
    fun stoppingAllFromAPastOccurrenceLeavesItsDayToTheSingleEvent() =
        runTest {
            val id = save(started)
            val twentySixth = LocalDate(2026, 10, 26)
            events.saveOccurrence(
                id,
                twentySixth,
                started.copy(
                    title = "Ultima",
                    startDate = twentySixth,
                    endDate = twentySixth,
                    recurrence = Recurrence.NONE,
                ),
                EditScope.ALL,
            )

            assertEquals(
                listOf("Lezione" to october19, "Ultima" to twentySixth),
                starts(october19, LocalDate(2026, 11, 23)),
            )
        }

    @Test
    fun stoppingASeriesThatStartsTodayStaysOneEvent() =
        runTest {
            val id = save(weekly)
            events.saveOccurrence(id, monday, weekly.copy(recurrence = Recurrence.NONE), EditScope.ALL)

            assertEquals(listOf(monday), starts(monday, LocalDate(2026, 11, 23)).map { it.second })
        }
}
