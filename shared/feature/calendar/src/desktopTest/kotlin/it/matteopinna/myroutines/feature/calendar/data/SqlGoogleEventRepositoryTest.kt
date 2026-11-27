package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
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
        SqlGoogleEventRepository(database, ids, clock, dispatchers) {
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
        null,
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
}
