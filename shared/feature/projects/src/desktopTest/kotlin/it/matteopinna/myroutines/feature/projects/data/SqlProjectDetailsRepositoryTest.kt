package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlProjectDetailsRepositoryTest : SqlProjectDetailsRepositoryFixture() {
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
    fun aLinkedChecklistFollowsItsTitleAndSurvivesDeletion() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            database.standaloneChecklistQueries.insert("c1", "Valigia", 1, 1)
            val link = ok(details.addChecklist(projectId, "c1"))
            assertEquals(listOf("Valigia"), details.observeChecklists().first().map { it.title })

            database.standaloneChecklistQueries.update(title = "Zaino", updated_at = 2, id = "c1")
            ok(details.updateLink(link, "Valigia", "https://example.com"))
            val linked = details.observeLinks(projectId).first().single()
            assertEquals(ProjectLinkKind.CHECKLIST, linked.kind)
            assertEquals("Zaino", linked.targetTitle)
            assertNull(linked.url)

            database.standaloneChecklistQueries.setDeleted(deletedAt = 5, updatedAt = 5, id = "c1")
            assertNull(
                details
                    .observeLinks(projectId)
                    .first()
                    .single()
                    .targetTitle,
            )
            assertIs<Outcome.Failure>(details.addChecklist(projectId, "c1"))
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
                null,
                "",
                "",
                "",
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
}
