package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CALENDAR = "calendar-owner@example.com"

class GoogleCopierTaskTest : GoogleCopierFixture() {
    @Test
    fun aTimedTaskAtAFixedTimeIsCopiedAcrossMidnightAndRemovedWhenItLosesTheTime() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 60, minute = 23 * 60 + 30)
            enable(CALENDAR)

            copier.run()

            val copy = google.events.getValue(CALENDAR to googleId)
            assertTrue(copy.time("start").startsWith("2026-11-30T23:30"))
            assertTrue(copy.time("end").startsWith("2026-12-01T00:30"))

            database.taskQueries.setPlannedDate(null, clock.millis, eventId)
            val report = copier.run()

            assertEquals(1, report.removed)
            assertTrue(
                database.googleCopyQueries
                    .selectLiveCopies()
                    .executeAsList()
                    .isEmpty(),
            )
        }

    @Test
    fun aTaskWithOnlyAPlannedDayIsCopiedAsAWholeDayEvent() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = null)
            enable(CALENDAR)

            copier.run()

            val copy = google.events.getValue(CALENDAR to googleId)
            assertEquals(
                "2026-11-30",
                copy
                    .getValue("start")
                    .jsonObject
                    .getValue("date")
                    .jsonPrimitive.content,
            )
            assertEquals(
                "2026-12-01",
                copy
                    .getValue("end")
                    .jsonObject
                    .getValue("date")
                    .jsonPrimitive.content,
            )
            assertTrue("dateTime" !in copy.getValue("start").jsonObject)
        }

    @Test
    fun aScheduledTaskUsesItsDedicatedCalendarAndMovesThereFromTheGeneralOne() =
        runTest {
            calendar(CALENDAR)
            calendar(TASKS)
            task(minutes = 10, minute = 540)
            enable(CALENDAR)
            assertEquals(1, copier.run().copied)
            assertTrue(google.events.containsKey(CALENDAR to googleId))

            settings.put(CopySettings.CALENDAR, "")
            settings.put(CopySettings.TASK_CALENDAR, TASKS)
            assertEquals(1, copier.run().copied)

            val copy = google.events.getValue(TASKS to googleId)
            assertEquals("Studio", copy.getValue("summary").jsonPrimitive.content)
            assertTrue(copy.time("end").startsWith("2026-11-30T09:10"))

            settings.put(CopySettings.CALENDAR, CALENDAR)
            settings.put(CopySettings.TASK_CALENDAR, "")
            assertEquals(1, copier.run().copied)
            assertTrue(google.events.containsKey(CALENDAR to googleId))
        }

    @Test
    fun aCompletedTaskShowsATickInGoogleAndLosesItWhenReopened() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 60, minute = 540)
            enable(CALENDAR)
            copier.run()

            fun summary() =
                google.events
                    .getValue(CALENDAR to googleId)
                    .getValue("summary")
                    .jsonPrimitive.content

            assertEquals("Studio", summary())

            database.taskQueries.updateState("COMPLETED", clock.millis, clock.millis, eventId)
            copier.run()
            assertEquals("✓ Studio", summary())
            // Running again does not stack the tick.
            copier.run()
            assertEquals("✓ Studio", summary())

            database.taskQueries.updateState("TODO", null, clock.millis, eventId)
            copier.run()
            assertEquals("Studio", summary())
        }

    @Test
    fun aDeletedTaskLosesItsCopy() =
        runTest {
            calendar(CALENDAR)
            task(minutes = 30, minute = 540)
            enable(CALENDAR)
            copier.run()

            database.taskQueries.setDeleted(clock.millis, clock.millis, eventId)

            assertEquals(1, copier.run().removed)
        }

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

    private fun task(minutes: Long, minute: Long?, category: String? = null) {
        database.taskQueries.insert(
            eventId,
            null,
            "Studio",
            "",
            "TODO",
            0,
            0,
            null,
            0,
            "2026-11-30",
            minutes,
            0,
            null,
            clock.millis,
            clock.millis,
            null,
            category,
            "TARGET",
            null,
            null,
        )
        database.taskQueries.setKind("TIMED", minute, null, 0, eventId)
    }

    private fun kotlinx.serialization.json.JsonObject.time(end: String): String =
        getValue(end)
            .jsonObject
            .getValue("dateTime")
            .jsonPrimitive.content
}

private const val TASKS = "tasks@group.calendar.google.com"
