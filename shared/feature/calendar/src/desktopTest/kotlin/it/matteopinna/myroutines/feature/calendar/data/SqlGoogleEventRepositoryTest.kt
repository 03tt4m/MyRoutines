package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.domain.withSeriesStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class SqlGoogleEventRepositoryTest {
    private val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(
                JdbcSqliteDriver.IN_MEMORY,
                Properties().apply { put("foreign_keys", "true") },
                MyRoutinesDatabase.Schema,
            ),
        )
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val rome = TimeZone.of("Europe/Rome")
    private val day = LocalDate(2026, 12, 1)
    private val clock =
        object : Clock {
            override fun now(): Instant = day.atStartOfDayIn(rome)
        }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val repository =
        SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers) {
            "Occupato" to
                "(senza titolo)"
        }
    private val queries = database.googleCalendarQueries

    private fun calendar(id: String, privacy: String = "FULL", writable: Long = 1, inPlanner: Long = 1) {
        queries.insertCalendar(id, "g-$id", "Calendario $id", 0xFF4285F4, "owner", 0, 1, writable, 0, 0)
        queries.setCalendarOptions(1, writable, inPlanner, privacy, 0, id)
    }

    private fun remote(
        id: String,
        calendar: String,
        title: String,
        startAt: Long,
        endAt: Long,
        dates: Pair<String, String>? = null,
        busy: Long = 1,
        recurringId: String? = null,
    ) = queries.insertEvent(
        id,
        calendar,
        "g-$id",
        "\"1\"",
        title,
        "note",
        "Via Roma",
        startAt,
        endAt,
        dates?.first,
        dates?.second,
        "Europe/Rome",
        busy,
        recurringId,
        0,
        1,
        null,
        null,
        0,
        0,
    )

    private fun at(hour: Int) =
        kotlinx.datetime.LocalDateTime(day, LocalTime(hour, 0)).let {
            it.date.atStartOfDayIn(rome).toEpochMilliseconds() + hour * 3_600_000L
        }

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

    @Test
    fun movingATimedSeriesPreservesItsWallClockAcrossDaylightSaving() =
        runTest {
            calendar("work")
            val firstDay = LocalDate(2026, 10, 24)
            val secondDay = LocalDate(2026, 10, 31)

            fun at(date: LocalDate) =
                kotlinx.datetime
                    .LocalDateTime(date, LocalTime(9, 0))
                    .toInstant(rome)
                    .toEpochMilliseconds()
            remote("a", "work", "Corso", at(firstDay), at(firstDay) + 3_600_000L, recurringId = "m")
            remote("b", "work", "Corso", at(secondDay), at(secondDay) + 3_600_000L, recurringId = "m")
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;BYDAY=SA", "work", "m")
            val selected = repository.observe("b").first()!!
            val movedDate = LocalDate(2026, 11, 1)

            repository.updateSeries("b", selected.event.withSeriesStart(movedDate, selected.event.startTime))

            val first = queries.selectGoogleEvent("a").executeAsOne()
            val moved = queries.selectGoogleEvent("b").executeAsOne()
            assertEquals(at(LocalDate(2026, 10, 25)), first.start_at)
            assertEquals(at(movedDate), moved.start_at)
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=SU", moved.pending_rule)
        }

    @Test
    fun importedGoogleEventsExposeStableProjectReferences() =
        runTest {
            calendar("work")
            remote("a", "work", "Riunione", at(9), at(10))

            val event = repository.observe("a").first()!!
            val item = repository.observeItems(day, day, rome).first().single()
            val reference = ProjectCalendarEventReference.google("g-work", "g-a")

            assertEquals(reference, event.projectReference)
            assertEquals(reference, item.projectReference)
        }

    @Test
    fun unchangedOrUnknownRulesStayWithGoogle() =
        runTest {
            calendar("work")
            remote("a", "work", "Corso", at(9), at(10), recurringId = "m")
            remote("c", "work", "Turno", at(11), at(12), recurringId = "n")
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;BYDAY=TU", "work", "m")
            queries.setSeriesRule("RRULE:FREQ=WEEKLY;COUNT=5", "work", "n")

            val known = repository.observe("a").first()!!
            repository.updateSeries("a", known.event.copy(title = "Corso di inglese"))
            assertNull(queries.selectGoogleEvent("a").executeAsOne().pending_rule)

            val counted = repository.observe("c").first()!!
            assertEquals(
                Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.TUESDAY), count = 5),
                counted.seriesRecurrence,
            )
            repository.updateSeries("c", counted.event.copy(title = "Turno lungo"))
            assertNull(queries.selectGoogleEvent("c").executeAsOne().pending_rule)

            // A change for this occurrence alone drops a rule chosen for the series.
            queries.setPendingRule("RRULE:FREQ=DAILY", "a")
            repository.update("a", known.event)
            assertNull(queries.selectGoogleEvent("a").executeAsOne().pending_rule)
        }

    private companion object {
        const val WEEK = 7 * 24 * 3_600_000L
    }
}
