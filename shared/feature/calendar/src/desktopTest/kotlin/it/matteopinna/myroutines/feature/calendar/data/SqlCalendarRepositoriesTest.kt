package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlCalendarRepositoriesTest : SqlCalendarRepositoriesFixture() {
    @Test
    fun savedEventComesBackAsItWasAndIsQueuedForSync() =
        runTest {
            val id = save(weekly.copy(location = " Aula 3 ", excludedDates = setOf(LocalDate(2026, 11, 9))))
            val stored = events.observe(id).first()!!
            assertEquals("Aula 3", stored.location)
            assertEquals(setOf(LocalDate(2026, 11, 9)), stored.excludedDates)
            assertEquals(setOf(DayOfWeek.MONDAY), stored.recurrence.days)
            assertEquals("Europe/Rome", stored.timeZone.id)
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun trackedGoogleImportCreatesOneIndependentOccurrenceAndKeepsItsSourceLocal() =
        runTest {
            val source = ProjectCalendarEventReference.google("me@example.com", "google-occurrence")

            val id = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value
            val repeatedId =
                assertIs<Outcome.Success<String>>(events.importAndTrack(weekly.copy(title = "Altro"), source)).value

            assertEquals(id, repeatedId)
            assertEquals(Recurrence.NONE, events.observe(id).first()!!.recurrence)
            assertTrue(events.observeTracked(source).first())
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
            assertNotNull(
                database.googleCalendarQueries
                    .selectGoogleEventImportBySource("me@example.com", source.eventId)
                    .executeAsOneOrNull(),
            )
            assertFalse(
                "google_event_import" in
                    DeviceIdentityFactory.syncRows(database, driver, ids, clock, dispatchers).syncedTables(),
            )
        }

    @Test
    fun deletingAnImportedEventAlsoRemovesItsLocalGoogleLink() =
        runTest {
            val source = ProjectCalendarEventReference.google("me@example.com", "google-occurrence")
            val id = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value

            assertIs<Outcome.Success<Unit>>(events.delete(id, null, EditScope.ALL))

            assertFalse(events.observeTracked(source).first())
            assertNull(events.observe(id).first())
        }

    @Test
    fun reimportAfterTheInternalEventWasDeletedOnAnotherDeviceCreatesANewCopy() =
        runTest {
            val source = ProjectCalendarEventReference.google("me@example.com", "google-occurrence")
            val oldId = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value
            database.calendarEventQueries.setDeleted(
                clock.now().toEpochMilliseconds(),
                clock.now().toEpochMilliseconds(),
                oldId,
            )

            assertFalse(events.observeTracked(source).first())
            val newId = assertIs<Outcome.Success<String>>(events.importAndTrack(weekly, source)).value

            assertNotEquals(oldId, newId)
            assertTrue(events.observeTracked(source).first())
        }

    @Test
    fun projectEventSourceExpandsInternalSeriesWithStableReference() =
        runTest {
            val id = save(weekly)
            val googleQueries = database.googleCalendarQueries
            googleQueries.insertCalendar("work", "g-work", "Work", 0xFF4285F4, "owner", 0, 1, 1, 0, 0)
            googleQueries.setCalendarOptions(1, 1, 1, "FULL", 0, "work")
            val startAt = monday.atStartOfDayIn(rome).toEpochMilliseconds() + 12 * 60 * 60_000L
            googleQueries.insertEvent(
                "local-google",
                "work",
                "google-occurrence",
                "\"1\"",
                "Esame Google",
                "",
                "",
                startAt,
                startAt + 60 * 60_000L,
                null,
                null,
                "Europe/Rome",
                1,
                null,
                0,
                1,
                null,
                null,
                0,
                0,
            )
            val source = SqlProjectCalendarEventSource(events, google)

            val items =
                source
                    .observeBetween(monday, LocalDate(2026, 11, 16), rome)
                    .first()

            assertEquals(4, items.size)
            assertEquals(
                3,
                items.count { it.reference == ProjectCalendarEventReference.internal(id) },
            )
            assertTrue(
                items.any {
                    it.reference == ProjectCalendarEventReference.google("g-work", "google-occurrence") &&
                        it.title == "Esame Google"
                },
            )
            assertEquals(
                listOf(
                    monday,
                    LocalDate(2026, 11, 9),
                    LocalDate(2026, 11, 16),
                ),
                items
                    .filter { it.reference == ProjectCalendarEventReference.internal(id) }
                    .map { it.start.date },
            )
        }

    @Test
    fun editingOnlyOneOccurrenceDetachesIt() =
        runTest {
            val id = save(weekly)
            val ninth = LocalDate(2026, 11, 9)
            val moved =
                weekly.copy(
                    title = "Recupero",
                    startDate = LocalDate(2026, 11, 10),
                    endDate = LocalDate(2026, 11, 10),
                )
            events.saveOccurrence(id, ninth, moved, EditScope.THIS)

            assertEquals(
                listOf(
                    "Lezione" to monday,
                    "Recupero" to LocalDate(2026, 11, 10),
                    "Lezione" to LocalDate(2026, 11, 16),
                ),
                starts(monday, LocalDate(2026, 11, 16)),
            )
        }
}
