package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoogleCopierRulesTest : GoogleCopierFixture() {
    @Test
    fun aReadOnlyDestinationMakesTheDeviceNotReady() =
        runTest {
            calendar("shared@group.calendar.google.com", role = "reader")
            event()
            enable("shared@group.calendar.google.com")

            assertEquals(0, copier.run().copied)
            assertEquals(
                0L,
                database.googleCopyQueries
                    .selectDevice(outbox.deviceId())
                    .executeAsOne()
                    .ready,
            )
        }

    @Test
    fun projectRulesOverrideCategoryRulesAndExcludedCopiesAreRemoved() =
        runTest {
            calendar("calendar-owner@example.com")
            val taskCategory = "task-category"
            val projectCategory = "project-category"
            val projectId = "project-id"
            val taskId = "task-id"
            database.labelQueries.insertCategory(
                taskCategory,
                "Studio",
                0,
                0,
                clock.millis,
                clock.millis + 1,
            )
            database.labelQueries.insertCategory(
                projectCategory,
                "Università",
                1,
                1,
                clock.millis,
                clock.millis + 2,
            )
            assertEquals(clock.millis + 2, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            database.projectQueries.insert(
                projectId,
                "Esame",
                "",
                "",
                "ACTIVE",
                0,
                null,
                null,
                projectCategory,
                0,
                0,
                clock.millis,
                clock.millis + 3,
            )
            assertEquals(clock.millis + 3, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            database.taskQueries.insert(
                taskId,
                null,
                "Preparare esame",
                "",
                "TODO",
                0,
                0,
                null,
                0,
                null,
                null,
                0,
                null,
                clock.millis,
                clock.millis + 4,
                null,
                taskCategory,
                "TARGET",
                null,
                null,
            )
            assertEquals(clock.millis + 4, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            event(taskId = taskId)
            database.projectLinkQueries.insert(
                "project-link",
                projectId,
                "CALENDAR_EVENT",
                "Lezione",
                null,
                "v1|internal|$eventId",
                0,
                clock.millis,
                clock.millis + 5,
            )
            assertEquals(clock.millis + 5, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            enable("calendar-owner@example.com")
            settings.put(
                CopySettings.RULES,
                CopyRulePreferences(
                    categories = mapOf(taskCategory to false, projectCategory to false),
                ).encode(),
            )

            assertEquals(0, copier.run().copied)

            settings.put(
                CopySettings.RULES,
                CopyRulePreferences(
                    categories = mapOf(taskCategory to false, projectCategory to false),
                    projects = mapOf(projectId to true),
                ).encode(),
            )
            assertEquals(1, copier.run().copied)

            settings.put(
                CopySettings.RULES,
                CopyRulePreferences(
                    categories = mapOf(taskCategory to false, projectCategory to false),
                    projects = mapOf(projectId to false),
                ).encode(),
            )
            assertEquals(1, copier.run().removed)
            assertTrue(google.events.isEmpty())
        }
}
