package it.matteopinna.myroutines.notifications.engine

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.data.NotificationPayloads
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.data.SqlQuietHoursRepository
import it.matteopinna.myroutines.notifications.data.SqlReminderRepository
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.OverdueTask
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private class FakeClock(
    var current: Instant,
) : Clock {
    override fun now(): Instant = current

    fun advance(by: Duration) {
        current += by
    }
}

private class MemoryStore : KeyValueStore {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** One event at 10:00 on the test day; completing it is not supported, as for real events. */
private class FakeEvents(
    private val zone: TimeZone,
    private val day: LocalDate,
) : ReminderSource {
    override val type = ReminderTargetType.EVENT
    var exists = true

    override fun observeChanges(): Flow<Unit> = MutableStateFlow(Unit)

    override suspend fun occurrences(ids: Set<String>, from: LocalDate, to: LocalDate): List<AnchorOccurrence> =
        if (exists && "e1" in ids && day in from..to) {
            listOf(AnchorOccurrence("e1", ReminderAnchor.START, day, LocalTime(10, 0), zone, "Dentista"))
        } else {
            emptyList()
        }
}

class ReminderEngineTest {
    private val zone = TimeZone.of("Europe/Rome")
    private val day = LocalDate(2026, 11, 27)
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val clock = FakeClock(at(8, 0))
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val payloads = NotificationPayloads(DeviceIdentityFactory.outbox(database, ids, clock))
    private val reminders = SqlReminderRepository(database, payloads, ids, clock, dispatchers)
    private val quiet = SqlQuietHoursRepository(database, payloads, ids, clock, dispatchers)
    private val center = NotificationCenter(database, ids, clock, dispatchers)
    private val settings = ReminderSettings(MemoryStore())
    private val events = FakeEvents(zone, day)
    private var late = listOf<OverdueTask>()
    private val engine =
        ReminderEngine(
            database,
            reminders,
            listOf(events),
            center,
            quiet,
            settings,
            clock,
            { zone },
            dispatchers,
            overdue = { late },
        )
    private val target = ReminderTarget(ReminderTargetType.EVENT, "e1")

    private fun at(hour: Int, minute: Int = 0): Instant = LocalDateTime(day, LocalTime(hour, minute)).toInstant(zone)

    @Test
    fun deliversOnceWhenDueAndPointsToTheNextOne() =
        runTest {
            reminders.replace(
                target,
                listOf(ReminderSpec(ReminderAnchor.START, 15), ReminderSpec(ReminderAnchor.START, 60)),
            )
            assertEquals(at(9, 0), engine.tick().nextAt)

            clock.current = at(9, 1)
            val first = engine.tick()
            assertEquals(listOf("Dentista"), first.delivered.map { it.title })
            assertEquals(LinkTarget.EVENT, first.delivered.single().link)
            assertFalse(first.delivered.single().silent)
            assertEquals(at(9, 45), first.nextAt)

            // A second wake-up at the same time (alarm and supervisor together) delivers nothing new.
            assertTrue(engine.tick().delivered.isEmpty())
            clock.current = at(9, 50)
            assertEquals(1, engine.tick().delivered.size)
            assertEquals(2, center.observeRecent().first().size)
        }

    @Test
    fun overdueSummaryArrivesOnceADayOnlyWithLateTasks() =
        runTest {
            settings.setOverdueMinute(9 * 60)
            assertEquals(at(9, 0), engine.tick().nextAt)

            clock.current = at(9, 5)
            assertTrue(engine.tick().delivered.isEmpty(), "nothing late, nothing to say")

            late =
                listOf("Bolletta", "Mail a Luca", "Spesa", "Tagliando", "Regalo").mapIndexed { index, title ->
                    OverdueTask("t${index + 1}", title, LocalDate(2026, 11, 20))
                }
            settings.setOverdueMinute(10 * 60)
            clock.current = at(10, 1)
            val summary = engine.tick().delivered.single()
            assertEquals("5 attività in ritardo", summary.title)
            assertEquals("Bolletta, Mail a Luca, Spesa e altre 2", summary.body)
            assertEquals(LinkTarget.TASK, summary.link)
            assertFalse(summary.canComplete)

            clock.current = at(10, 30)
            assertTrue(engine.tick().delivered.isEmpty())
        }

    @Test
    fun theFirstPassNeverRingsForThePast() =
        runTest {
            reminders.replace(target, listOf(ReminderSpec(ReminderAnchor.START, 15)))
            clock.current = at(9, 50)
            assertTrue(engine.tick().delivered.isEmpty())
        }

    @Test
    fun quietHoursSilenceAllButImportantReminders() =
        runTest {
            quiet.save(QuietPeriod("", startMinute = 9 * 60, endMinute = 10 * 60))
            reminders.replace(
                target,
                listOf(ReminderSpec(ReminderAnchor.START, 10), ReminderSpec(ReminderAnchor.START, 5, important = true)),
            )
            engine.tick()
            clock.current = at(9, 56)
            val delivered = engine.tick().delivered
            assertEquals(listOf(true, false), delivered.sortedBy { it.dueAt }.map { it.silent })
        }

    @Test
    fun lateRemindersArriveQuietly() =
        runTest {
            reminders.replace(target, listOf(ReminderSpec(ReminderAnchor.START, 60)))
            engine.tick()
            clock.current = at(9, 40) // the phone was off at 9:00
            assertTrue(
                engine
                    .tick()
                    .delivered
                    .single()
                    .silent,
            )
        }

    @Test
    fun snoozedNotificationsComeBackAtTheirTime() =
        runTest {
            reminders.replace(target, listOf(ReminderSpec(ReminderAnchor.START, 15)))
            engine.tick()
            clock.current = at(9, 45)
            val entry = engine.tick().delivered.single()
            assertEquals(Outcome.Success(Unit), center.snooze(entry.id, at(9, 55)))
            assertEquals(at(9, 55), engine.tick().nextAt)

            clock.advance(5.minutes)
            assertTrue(engine.tick().delivered.isEmpty())
            clock.advance(6.minutes)
            val again = engine.tick().delivered.single()
            assertEquals(entry.id, again.id)
            assertTrue(again.isUnread)
        }

    @Test
    fun deletedItemsAndDisabledRemindersStayQuiet() =
        runTest {
            reminders.replace(target, listOf(ReminderSpec(ReminderAnchor.START, 15)))
            engine.tick()
            events.exists = false
            clock.current = at(9, 46)
            assertTrue(engine.tick().delivered.isEmpty())

            events.exists = true
            settings.setEnabled(false)
            clock.current = at(9, 47)
            assertTrue(engine.tick().delivered.isEmpty())
        }

    @Test
    fun replaceKeepsUnchangedRowsAndRecordsChangesForSync() =
        runTest {
            val ten = ReminderSpec(ReminderAnchor.START, 10)
            reminders.replace(target, listOf(ten))
            val firstId =
                database.reminderQueries
                    .selectActive()
                    .executeAsOne()
                    .id
            reminders.replace(target, listOf(ten, ReminderSpec(ReminderAnchor.START, 30)))
            val rows = database.reminderQueries.selectActive().executeAsList()
            assertEquals(2, rows.size)
            assertTrue(rows.any { it.id == firstId })
            reminders.replace(target, emptyList())
            assertTrue(reminders.observe(target).first().isEmpty())
            // Insert, insert, two deletes: four changes waiting for the sync.
            assertEquals(4, database.syncOutboxQueries.countPending().executeAsOne())
        }
}
