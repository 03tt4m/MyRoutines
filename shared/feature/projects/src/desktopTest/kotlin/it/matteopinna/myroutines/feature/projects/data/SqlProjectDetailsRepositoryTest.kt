package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlRecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

class SqlProjectDetailsRepositoryTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)
    private val tasks =
        SqlTaskRepository(
            database,
            outbox,
            ids,
            Clock.System,
            SystemZoneProvider,
            dispatchers,
            TaskRecurrences(database, outbox, ids, Clock.System, SystemZoneProvider),
            { _, _ -> },
        )
    private val events = ProjectEvents(database, outbox, ids)
    private val details = SqlProjectDetailsRepository(database, outbox, tasks, events, ids, Clock.System, dispatchers)
    private val projects =
        SqlProjectRepository(database, outbox, tasks, details, events, ids, Clock.System, dispatchers)

    private suspend fun <T> ok(outcome: Outcome<T>): T = assertIs<Outcome.Success<T>>(outcome).value

    private fun queued(entity: String): Set<String> =
        database.syncOutboxQueries
            .selectSendable(1_000)
            .executeAsList()
            .filter { it.entity_type == entity }
            .mapTo(mutableSetOf()) { it.entity_id }

    private suspend fun newMilestone(projectId: String, title: String, due: LocalDate? = null): String =
        ok(details.saveMilestone(ProjectMilestone(id = "", projectId = projectId, title = title, dueDate = due)))

    @Test
    fun milestonesCountTheirTasksAndAreQueuedForSync() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val draft = newMilestone(projectId, "Bozza", LocalDate(2026, 12, 1))
            val final = newMilestone(projectId, "Consegna", LocalDate(2027, 1, 15))
            val first = ok(tasks.create(TaskDetails(title = "Capitolo 1", projectId = projectId, milestoneId = draft)))
            ok(tasks.create(TaskDetails(title = "Capitolo 2", projectId = projectId, milestoneId = draft)))
            ok(tasks.create(TaskDetails(title = "Senza tappa", projectId = projectId)))
            tasks.setState(first, TaskState.COMPLETED)

            val list = details.observeMilestones(projectId).first()

            assertEquals(listOf("Bozza", "Consegna"), list.map { it.title })
            assertEquals(Progress(1, 2), list.first().progress)
            assertEquals(Progress.NONE, list.last().progress)
            assertEquals(setOf(draft, final), queued(ProjectPayloads.PROJECT_MILESTONE))
            assertEquals(draft, tasks.observeTask(first).first()?.milestoneId)
        }

    @Test
    fun aTaskKeepsAMilestoneOnlyOfItsOwnProject() =
        runTest {
            val thesis = ok(projects.save(Project(id = "", name = "Tesi")))
            val house = ok(projects.save(Project(id = "", name = "Casa")))
            val step = newMilestone(thesis, "Bozza")
            val elsewhere = ok(tasks.create(TaskDetails(title = "Sbagliata", projectId = house, milestoneId = step)))
            assertNull(tasks.observeTask(elsewhere).first()?.milestoneId)

            val task = ok(tasks.create(TaskDetails(title = "Capitolo", projectId = thesis, milestoneId = step)))
            val created = assertNotNull(tasks.observeTask(task).first())
            // Moving it to another project leaves the milestone behind.
            ok(tasks.updateDetails(task, created.details().copy(projectId = house)))
            assertNull(tasks.observeTask(task).first()?.milestoneId)
        }

    @Test
    fun reachingAndDeletingAMilestoneKeepsItsTasksInTheProject() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val step = newMilestone(projectId, "Bozza")
            val task = ok(tasks.create(TaskDetails(title = "Capitolo", projectId = projectId, milestoneId = step)))

            ok(details.setReached(step, true))
            assertNotNull(
                details
                    .observeMilestones(projectId)
                    .first()
                    .single()
                    .reachedAt,
            )
            ok(details.setReached(step, false))
            assertNull(
                details
                    .observeMilestones(projectId)
                    .first()
                    .single()
                    .reachedAt,
            )

            ok(details.deleteMilestone(step))

            assertTrue(details.observeMilestones(projectId).first().isEmpty())
            val kept = assertNotNull(tasks.observeTask(task).first())
            assertEquals(projectId, kept.projectId)
            assertNull(kept.milestoneId)
        }

    @Test
    fun anEmptyMilestoneTitleIsRefused() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val outcome = details.saveMilestone(ProjectMilestone(id = "", projectId = projectId, title = "  "))
            assertIs<AppError.Validation>(assertIs<Outcome.Failure>(outcome).error)
        }

    @Test
    fun linksKeepAddressesAndRoutinesWithTheirCurrentTitle() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            database.routineQueries.insert(
                "r1",
                "Studio serale",
                "STUDY",
                "",
                0,
                null,
                "STANDARD",
                0,
                1,
                1,
                "WEEK",
                1,
                null,
                "",
                "STEPS",
                null,
                null,
                0,
                "ALL",
                "",
            )
            val drive = ok(details.addUrl(projectId, "Cartella", "https://drive.google.com/drive/folders/x"))
            ok(details.addRoutine(projectId, "r1"))

            val links = details.observeLinks(projectId).first()

            assertEquals(listOf(ProjectLinkKind.URL, ProjectLinkKind.ROUTINE), links.map { it.kind })
            assertTrue(links.first().isDrive)
            assertEquals("Studio serale", links.last().targetTitle)
            assertEquals(listOf("Studio serale"), details.observeRoutines().first().map { it.title })

            ok(details.updateLink(drive, "Materiali", "https://drive.google.com/drive/folders/y"))
            val updated = details.observeLinks(projectId).first().first()
            assertEquals("Materiali", updated.title)
            assertEquals("https://drive.google.com/drive/folders/y", updated.url)

            database.routineQueries.setDeleted(deletedAt = 5, updatedAt = 5, id = "r1")
            assertNull(
                details
                    .observeLinks(projectId)
                    .first()
                    .last()
                    .targetTitle,
            )

            ok(details.deleteLink(drive))
            assertEquals(1, details.observeLinks(projectId).first().size)
            assertTrue(drive in queued(ProjectPayloads.PROJECT_LINK))
        }

    @Test
    fun deletingAProjectRemovesItsMilestonesAndLinks() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val step = newMilestone(projectId, "Bozza")
            ok(details.addUrl(projectId, "Sito", "https://example.org"))
            val task = ok(tasks.create(TaskDetails(title = "Capitolo", projectId = projectId, milestoneId = step)))

            ok(projects.delete(projectId))

            assertTrue(details.observeMilestones(projectId).first().isEmpty())
            assertTrue(details.observeLinks(projectId).first().isEmpty())
            val kept = assertNotNull(tasks.observeTask(task).first())
            assertNull(kept.projectId)
            assertNull(kept.milestoneId)
        }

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

    private fun logTime(taskId: String, startedAt: Long, minutes: Long) {
        database.activityEntryQueries.insert(
            id = "entry-${++counter}",
            source = "TIMER",
            title = "Lavoro",
            task_id = taskId,
            session_id = null,
            started_at = startedAt,
            ended_at = startedAt + minutes * MINUTE_MS,
            duration_ms = minutes * MINUTE_MS,
            pause_ms = 0,
            outcome = "COMPLETED",
            notes = "",
            device_id = "device",
            created_at = startedAt,
            updated_at = startedAt,
            interruptions = 0,
            routine_id = null,
            goal_id = null,
        )
    }

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}
