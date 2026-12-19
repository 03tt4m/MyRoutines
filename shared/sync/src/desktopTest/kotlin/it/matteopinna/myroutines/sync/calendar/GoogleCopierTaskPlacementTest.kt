package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CALENDAR = "calendar-owner@example.com"

class GoogleCopierTaskPlacementTest : GoogleCopierFixture() {
    @Test
    fun deletingTheCopyOnGoogleTakesTheTaskOffThePlanOnce() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = 540)
            enable(CALENDAR)
            copier.run()
            val gone =
                listOf(
                    buildJsonObject {
                        put("id", googleId)
                        put("status", "cancelled")
                    },
                )

            copier.deletions.apply("another", gone)
            assertEquals(
                540L,
                database.taskQueries
                    .selectById(eventId)
                    .executeAsOne()
                    .planned_minute,
            )

            copier.deletions.apply(CALENDAR, gone)
            copier.deletions.apply(CALENDAR, gone)

            val task = database.taskQueries.selectById(eventId).executeAsOne()
            assertEquals(null, task.planned_date)
            assertEquals(null, task.planned_minute)
            assertEquals(null, task.deleted_at)
            assertEquals(0, copier.run().copied)
        }

    @Test
    fun theDeviceThatWritesTheCopiesReadsTheirDeletionEvenWhenAnotherIsElected() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = 540)
            enable(CALENDAR)
            copier.run()
            // An older device, ready and seen now: the election picks it, not this one.
            database.googleCopyQueries.upsertDevice("an-older-device", "PC", "Windows", 1L, 0L)
            database.googleCopyQueries.upsertDevice("an-older-device", "PC", "Windows", 1L, clock.millis)
            val gone =
                listOf(
                    buildJsonObject {
                        put("id", googleId)
                        put("status", "cancelled")
                    },
                )

            copier.deletions.apply(CALENDAR, gone)
            assertEquals(
                540L,
                database.taskQueries
                    .selectById(eventId)
                    .executeAsOne()
                    .planned_minute,
            )

            copier.deletions.apply(CALENDAR, gone, distributedWriter = true)
            assertEquals(
                null,
                database.taskQueries
                    .selectById(eventId)
                    .executeAsOne()
                    .planned_minute,
            )
        }

    @Test
    fun aCategoryCalendarWinsOverTheDefaultWhileItCanBeWritten() =
        runTest {
            calendar(CALENDAR)
            calendar("casa@example.com")
            database.labelQueries.insertCategory("c1", "Casa", 0, 0, 0, 0)
            task(minutes = 30, minute = 540, category = "c1")
            enable(CALENDAR)
            settings.put(CopySettings.CATEGORY_CALENDARS, "c1=casa@example.com")

            copier.run()
            assertTrue(("casa@example.com" to googleId) in google.events)

            settings.put(CopySettings.CATEGORY_CALENDARS, "c1=gone@example.com")
            copier.run()
            assertEquals(
                CALENDAR,
                database.googleCopyQueries
                    .selectLiveCopies()
                    .executeAsOne()
                    .calendar_id,
            )
        }

    @Test
    fun aTaskOfAQuarterOfAnHourWithATimeIsAnEventLikeTheOthers() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 15, minute = 540)
            enable(CALENDAR)

            assertEquals(1, copier.run().copied)
            assertEquals(
                "Studio",
                google.events
                    .getValue(CALENDAR to googleId)
                    .getValue("summary")
                    .jsonPrimitive.content,
            )
        }

    @Test
    fun aCopyGoogleRefusesIsCountedWithItsKeyAndStatus() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = 540)
            enable(CALENDAR)
            google.refuseInserts = 400

            val report = copier.run()

            assertEquals(1, report.refused)
            assertEquals(listOf("task:$eventId: 400"), report.refusals)
        }
}
