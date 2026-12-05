package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlGoogleEventRepositoryTest : SqlGoogleEventRepositoryFixture() {
    @Test
    fun itemsFollowPrivacyFreeTimeAndAllDayEnds() =
        runTest {
            calendar("work")
            calendar("private", privacy = "BUSY")
            calendar("shared", inPlanner = 0)
            remote("a", "work", "Riunione", at(9), at(10))
            remote("b", "private", "Medico", at(11), at(12))
            remote("c", "shared", "Cena", at(20), at(22))
            remote(
                "d",
                "work",
                "Ferie",
                day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                LocalDate(2026, 12, 3).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                "2026-12-01" to "2026-12-03",
                busy = 0,
            )

            val items = repository.observeItems(day, day, rome).first().associateBy { it.key }

            val meeting = items.getValue("google-a")
            assertEquals(ItemType.GOOGLE, meeting.type)
            assertEquals("Via Roma", meeting.location)
            assertEquals(LocalTime(9, 0), meeting.start.time)
            val doctor = items.getValue("google-b")
            assertEquals("Occupato", doctor.title)
            assertEquals("", doctor.location)
            assertEquals(ItemType.GOOGLE_FREE, items.getValue("google-c").type)
            val holiday = items.getValue("google-d")
            assertTrue(holiday.allDay)
            assertEquals(LocalDate(2026, 12, 2), holiday.end.date)
            assertEquals(ItemType.GOOGLE_FREE, holiday.type)
        }

    @Test
    fun createIsPendingAndUpdateOfASentEventBecomesAnUpdate() =
        runTest {
            calendar("work")
            val draft =
                CalendarEvent(
                    id = "",
                    title = "Esame",
                    startDate = day,
                    startTime = LocalTime(14, 0),
                    endTime = LocalTime(16, 0),
                    timeZone = rome,
                )

            val id = assertIs<Outcome.Success<String>>(repository.create("work", draft)).value

            val created = queries.selectGoogleEvent(id).executeAsOne()
            assertEquals("CREATE", created.pending)
            assertEquals(at(14), created.start_at)
            remote("sent", "work", "Lezione", at(9), at(10))
            repository.update("sent", draft.copy(title = "Lezione spostata"))
            assertEquals("UPDATE", queries.selectGoogleEvent("sent").executeAsOne().pending)
        }

    @Test
    fun deleteHidesAtOnceAndUndoBringsItBack() =
        runTest {
            calendar("work")
            remote("a", "work", "Riunione", at(9), at(10))

            repository.delete("a")
            assertTrue(repository.observeItems(day, day, rome).first().isEmpty())
            assertNull(repository.observe("a").first())

            repository.undoDelete("a")
            assertEquals(1, repository.observeItems(day, day, rome).first().size)
        }

    @Test
    fun maskedOrReadOnlyEventsAreNotEditable() =
        runTest {
            calendar("private", privacy = "TITLE")
            calendar("readonly", writable = 0)
            remote("a", "private", "Medico", at(9), at(10))
            remote("b", "readonly", "Turno", at(11), at(12))

            val masked = repository.observe("a").first()!!
            assertFalse(masked.editable)
            assertEquals("", masked.event.notes)
            assertFalse(repository.observe("b").first()!!.editable)
            assertTrue(repository.observeWritableCalendars().first().none { it.id == "readonly" })
        }

    @Test
    fun seriesRuleIsShownAndANewOneTravelsWithTheOccurrence() =
        runTest {
            calendar("work")
            remote("a", "work", "Corso", at(9), at(10), recurringId = "m")
            remote("b", "work", "Corso", at(9) + WEEK, at(10) + WEEK, recurringId = "m")
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;BYDAY=TU", "work", "m")

            val stored = repository.observe("a").first()!!
            val weekly = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.TUESDAY))
            assertEquals(weekly, stored.seriesRecurrence)
            assertEquals(weekly, stored.event.recurrence)

            val wanted =
                weekly.copy(
                    days = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
                    until = LocalDate(2026, 12, 31),
                )
            repository.updateSeries("a", stored.event.copy(recurrence = wanted))

            val row = queries.selectGoogleEvent("a").executeAsOne()
            // The last second of the 31st in Rome, in UTC.
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=TU,TH;UNTIL=20261231T225959Z", row.pending_rule)
            assertEquals("UPDATE", row.pending)
            assertEquals(1L, row.series)
            val other = queries.selectGoogleEvent("b").executeAsOne()
            assertNull(other.pending)
            assertNull(other.pending_rule)
            assertEquals(wanted, repository.observe("b").first()!!.seriesRecurrence)
            assertEquals(wanted, repository.observe("a").first()!!.seriesRecurrence)
        }

    @Test
    fun movingASeriesDateUpdatesTheOccurrenceCacheAndWeeklyRule() =
        runTest {
            calendar("work")
            val nextWeek = day.plus(7, kotlinx.datetime.DateTimeUnit.DAY)
            remote(
                "a",
                "work",
                "Corso",
                day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                day.plus(1, kotlinx.datetime.DateTimeUnit.DAY).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                dates = day.toString() to day.plus(1, kotlinx.datetime.DateTimeUnit.DAY).toString(),
                recurringId = "m",
            )
            remote(
                "b",
                "work",
                "Corso",
                nextWeek.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                nextWeek.plus(1, kotlinx.datetime.DateTimeUnit.DAY).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                dates = nextWeek.toString() to nextWeek.plus(1, kotlinx.datetime.DateTimeUnit.DAY).toString(),
                recurringId = "m",
            )
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;BYDAY=TU", "work", "m")
            val stored = repository.observe("a").first()!!

            repository.updateSeries(
                "a",
                stored.event.copy(
                    startDate = day.plus(1, kotlinx.datetime.DateTimeUnit.DAY),
                    endDate = day.plus(1, kotlinx.datetime.DateTimeUnit.DAY),
                    recurrence = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.WEDNESDAY)),
                ),
            )

            val moved = queries.selectGoogleEvent("a").executeAsOne()
            assertEquals("2026-12-02", moved.start_date)
            assertEquals("2026-12-03", moved.end_date)
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=WE", moved.pending_rule)
            assertEquals("2026-12-09", queries.selectGoogleEvent("b").executeAsOne().start_date)
        }
}
