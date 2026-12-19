package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.OverdueTask
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class ReminderEngineTest : ReminderEngineFixture() {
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
    fun aReminderOnScreenGoesAwayWhenTheItemChangesOrIsOver() =
        runTest {
            reminders.replace(target, listOf(ReminderSpec(ReminderAnchor.START, 15)))
            engine.tick()
            clock.current = at(9, 46)
            val ringing = engine.tick().delivered.single()
            // Still valid while the event goes on, and the next pass is the event's end.
            val during = engine.tick()
            assertTrue(during.withdrawn.isEmpty())
            assertEquals(at(11, 0), during.nextAt)

            clock.current = at(11, 1)
            assertEquals(listOf(ringing.id), engine.tick().withdrawn)
            assertTrue(center.observeRecent().first().isEmpty())
        }

    @Test
    fun aReminderOnScreenGoesAwayWhenTheEventIsDeleted() =
        runTest {
            reminders.replace(target, listOf(ReminderSpec(ReminderAnchor.START, 15)))
            engine.tick()
            clock.current = at(9, 46)
            val ringing = engine.tick().delivered.single()
            events.exists = false
            assertEquals(listOf(ringing.id), engine.tick().withdrawn)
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
            val pass = engine.tick()
            val summary = pass.delivered.single()
            // It stays in the notification centre: it is not a reminder of an item that changed (E-A8-1).
            assertTrue(summary.id !in pass.withdrawn)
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
