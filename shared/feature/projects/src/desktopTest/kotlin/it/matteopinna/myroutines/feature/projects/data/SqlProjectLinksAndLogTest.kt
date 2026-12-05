package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlProjectLinksAndLogTest : SqlProjectDetailsRepositoryFixture() {
    @Test
    fun calendarLinksSyncOnlyReferencesMoveBetweenProjectsAndDoNotDeleteEvents() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val anotherProjectId = ok(projects.save(Project(id = "", name = "Ricerca")))
            val eventId = "internal-event"
            driver.execute(
                null,
                "INSERT INTO calendar_event (id, title, start_date, end_date, time_zone, created_at, updated_at) " +
                    "VALUES ('$eventId', 'Colloquio', '2026-11-26', '2026-11-26', 'UTC', 1, 1)",
                0,
            )
            database.googleCalendarQueries.insertCalendar(
                "local-calendar",
                "calendar@example.com",
                "Personale",
                0,
                "owner",
                0,
                1,
                1,
                1,
                1,
            )
            database.googleCalendarQueries.insertEvent(
                "local-google-event",
                "local-calendar",
                "google-event",
                "\"1\"",
                "Riunione",
                "",
                "",
                1,
                2,
                null,
                null,
                "UTC",
                1,
                null,
                0,
                1,
                null,
                null,
                1,
                1,
            )
            val internalReference = ProjectCalendarEventReference.internal(eventId)
            val googleReference = ProjectCalendarEventReference.google("calendar@example.com", "google-event")

            ok(details.setProject(internalReference, projectId))
            ok(details.setProject(googleReference, projectId))

            val initialLinks = details.observeProjectEventLinks(projectId).first()
            assertEquals(setOf(internalReference, googleReference), initialLinks.map { it.reference }.toSet())
            val googleLink = initialLinks.single { it.reference == googleReference }
            val stored = database.projectLinkQueries.selectById(googleLink.id).executeAsOne()
            assertEquals(ProjectLinkKind.CALENDAR_EVENT.name, stored.kind)
            assertEquals("Evento del calendario", stored.title)
            assertEquals(googleReference.encode(), stored.target_id)
            assertEquals(projectId, details.observeProjectId(internalReference).first())

            ok(details.setProject(internalReference, anotherProjectId))
            assertTrue(details.observeProjectEventLinks(projectId).first().none { it.reference == internalReference })
            assertEquals(
                internalReference,
                details
                    .observeProjectEventLinks(anotherProjectId)
                    .first()
                    .single()
                    .reference,
            )

            ok(projects.delete(projectId))

            assertTrue(details.observeProjectEventLinks(projectId).first().isEmpty())
            assertEquals(anotherProjectId, details.observeProjectId(internalReference).first())
            assertNull(
                database.calendarEventQueries
                    .selectById(eventId)
                    .executeAsOne()
                    .deleted_at,
            )
            assertNotNull(database.googleCalendarQueries.selectGoogleEvent("local-google-event").executeAsOneOrNull())
            assertTrue(initialLinks.map { it.id }.all { it in queued(ProjectPayloads.PROJECT_LINK) })
        }

    @Test
    fun theLogListsTheProjectEntriesNewestFirstAndGoalsAreThoseThatCountIt() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val task = ok(tasks.create(TaskDetails(title = "Capitolo", projectId = projectId)))
            val other = ok(tasks.create(TaskDetails(title = "Altro")))
            logTime(task, startedAt = 1_000, minutes = 30)
            logTime(task, startedAt = 9_000_000, minutes = 20)
            logTime(other, startedAt = 9_000_000, minutes = 99)
            driver.execute(
                null,
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, " +
                    "created_at, updated_at) " +
                    "VALUES ('g1', 'Laurea', 'COMPLETION', '2026-01-01', 100, 100, 1, 1)",
                0,
            )
            database.goalLinkQueries.insert("gl1", "g1", "PROJECT", projectId, 1, 1)

            val entries = details.observeEntries(projectId, limit = 10).first()

            assertEquals(listOf(20, 30), entries.map { it.minutes })
            assertEquals("Capitolo", entries.first().taskTitle)
            assertEquals(1, details.observeEntries(projectId, limit = 1).first().size)
            val recent = details.observeEntryTimes(projectId, sinceMs = 5_000_000).first()
            assertEquals(listOf(20L * MINUTE_MS), recent.map { it.second })
            assertEquals(listOf("Laurea"), details.observeGoals(projectId).first().map { it.title })
        }
}
