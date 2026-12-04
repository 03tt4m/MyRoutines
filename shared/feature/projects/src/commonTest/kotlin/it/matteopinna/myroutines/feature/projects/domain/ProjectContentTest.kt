package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.core.project.ProjectCalendarEvent
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.tasks.domain.MilestoneStatus
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.nextOpen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ProjectContentTest {
    // Thursday.
    private val today = LocalDate(2026, 11, 26)
    private val zone = TimeZone.UTC

    private fun task(
        id: String,
        state: TaskState = TaskState.TODO,
        due: LocalDate? = null,
        planned: LocalDate? = null,
        milestone: String? = null,
        completedAt: Instant? = null,
    ) = Task(
        id = id,
        parentId = null,
        title = id,
        notes = "",
        state = state,
        priority = Priority.NONE,
        asap = false,
        dueDate = due,
        hardDeadline = false,
        plannedDate = planned,
        estimateMinutes = null,
        createdAt = Instant.fromEpochMilliseconds(0),
        completedAt = completedAt,
        milestoneId = milestone,
    )

    private fun milestone(
        id: String,
        due: LocalDate? = null,
        reached: Boolean = false,
        progress: Progress = Progress.NONE,
    ) =
        ProjectMilestone(
            id = id,
            projectId = "p",
            title = id,
            dueDate = due,
            reachedAt = if (reached) Instant.fromEpochMilliseconds(1) else null,
            progress = progress,
        )

    private fun at(day: LocalDate, hour: Int = 10): Instant =
        LocalDateTime(day.year, day.month, day.day, hour, 0).toInstant(zone)

    @Test
    fun addressesGetASchemeAndBadOnesAreRefused() {
        assertEquals("https://drive.google.com/x", normalizeUrl("  drive.google.com/x "))
        assertEquals("http://example.org", normalizeUrl("http://example.org"))
        assertNull(normalizeUrl(""))
        assertNull(normalizeUrl("due parole.it"))
        assertNull(normalizeUrl("localhost"))
        assertNull(normalizeUrl("javascript://alert.x"))
        assertNull(normalizeUrl("https://.it"))
    }

    @Test
    fun driveAddressesAreRecognisedAndTitledByHost() {
        assertTrue(isDriveUrl("https://drive.google.com/drive/folders/abc"))
        assertTrue(isDriveUrl("https://docs.google.com/document/d/1"))
        assertFalse(isDriveUrl("https://example.org/drive.google.com"))
        assertEquals("example.org", titleFromUrl("https://www.example.org/pagina?x=1"))
        assertTrue(ProjectLink("l", ProjectLinkKind.URL, "Cartella", url = "https://drive.google.com/d").isDrive)
    }

    @Test
    fun milestoneStatusFollowsReachedDateAndTasks() {
        assertEquals(MilestoneStatus.REACHED, milestone("a", due = LocalDate(2026, 1, 1), reached = true).status(today))
        assertEquals(MilestoneStatus.LATE, milestone("b", due = LocalDate(2026, 11, 25)).status(today))
        assertEquals(MilestoneStatus.READY, milestone("c", progress = Progress(2, 2)).status(today))
        assertEquals(MilestoneStatus.OPEN, milestone("d", due = today, progress = Progress(1, 2)).status(today))
    }

    @Test
    fun theNextMilestoneIsTheNearestOpenOneThenTheFirstWithoutDate() {
        val list =
            listOf(
                milestone("senza data"),
                milestone("dopo", due = LocalDate(2026, 12, 20)),
                milestone("prima", due = LocalDate(2026, 12, 1)),
                milestone("fatta", due = LocalDate(2026, 11, 1), reached = true),
            )
        assertEquals("prima", list.nextOpen()?.id)
        assertEquals("senza data", listOf(milestone("senza data"), milestone("altra")).nextOpen()?.id)
        assertNull(listOf(milestone("fatta", reached = true)).nextOpen())
    }

    @Test
    fun weeksCountTimeAndCompletedTasksOnTheirLocalDay() {
        val monday = LocalDate(2026, 11, 23)
        val entries =
            listOf(
                at(monday) to 30 * 60_000L,
                at(today) to 15 * 60_000L,
                // Previous week.
                at(LocalDate(2026, 11, 22), hour = 23) to 60 * 60_000L,
                // Before the analysis window.
                at(LocalDate(2026, 1, 1)) to 999 * 60_000L,
            )
        val tasks =
            listOf(
                task("fatta", TaskState.COMPLETED, completedAt = at(today)),
                task("riaperta", TaskState.TODO, completedAt = at(today)),
                task("annullata", TaskState.CANCELLED, completedAt = at(today)),
            )

        val weeks = projectWeeks(entries, tasks, today, zone)

        assertEquals(ANALYSIS_WEEKS, weeks.size)
        assertEquals(monday, weeks.last().start)
        assertEquals(45, weeks.last().minutes)
        assertEquals(1, weeks.last().completed)
        assertEquals(60, weeks[weeks.size - 2].minutes)
        assertEquals(weekStart(today), weeks.last().start)
        assertEquals(analysisStart(today), weeks.first().start)
    }

    @Test
    fun theMonthCoversWholeWeeksAndPutsEachTaskOnItsDays() {
        val tasks =
            listOf(
                task("pianificata", planned = LocalDate(2026, 11, 3), due = LocalDate(2026, 11, 10)),
                task("stesso giorno", planned = LocalDate(2026, 11, 10), due = LocalDate(2026, 11, 10)),
                task("annullata", TaskState.CANCELLED, due = LocalDate(2026, 11, 10)),
            )
        val weeks = projectMonth(tasks, listOf(milestone("tappa", due = LocalDate(2026, 11, 10))), today)
        val days = weeks.flatten()

        // November 2026 starts on Sunday: the first week opens on Monday 26 October.
        assertEquals(LocalDate(2026, 10, 26), days.first().date)
        assertTrue(weeks.all { it.size == 7 })
        assertEquals(LocalDate(2026, 12, 6), days.last().date)
        val tenth = days.first { it.date == LocalDate(2026, 11, 10) }
        assertEquals(listOf("pianificata", "stesso giorno"), tenth.due.map { it.id })
        assertTrue(tenth.planned.isEmpty())
        assertEquals(listOf("tappa"), tenth.milestones.map { it.id })
        assertEquals(3, tenth.count)
        assertEquals(listOf("pianificata"), days.first { it.date == LocalDate(2026, 11, 3) }.planned.map { it.id })
    }

    @Test
    fun theMonthIncludesLinkedCalendarEventsAndStableReferencesRoundTrip() {
        val reference = ProjectCalendarEventReference.google("calendar@example.com", "event-id")
        val event =
            ProjectCalendarEvent(
                reference = reference,
                title = "Colloquio",
                start = LocalDateTime(2026, 11, 10, 14, 30),
                end = LocalDateTime(2026, 11, 10, 15, 30),
                allDay = false,
                recurring = false,
            )
        val day =
            projectMonth(emptyList(), emptyList(), today, listOf(event))
                .flatten()
                .first { it.date == LocalDate(2026, 11, 10) }

        assertEquals(listOf(event), day.calendarEvents)
        assertEquals(1, day.count)
        val internalReference = ProjectCalendarEventReference.internal("series-id")
        assertEquals(internalReference, ProjectCalendarEventReference.decode(internalReference.encode()))
        assertEquals(reference, ProjectCalendarEventReference.decode(reference.encode()))
        assertNull(ProjectCalendarEventReference.decode("v2|google|calendar@example.com|event-id"))
        assertNull(ProjectCalendarEventReference.decode("v1|google||event-id"))
    }

    @Test
    fun tasksSplitByMilestoneInTheMilestonesOrderAndTheRestLast() {
        val milestones = listOf(milestone("m1"), milestone("m2"))
        val tasks =
            listOf(
                task("a", milestone = "m2"),
                task("b"),
                task("c", milestone = "m1"),
                task("d", milestone = "cancellata"),
                task("e", TaskState.COMPLETED, milestone = "m1"),
            )

        val sections = projectTaskSections(tasks, milestones, ProjectTaskGrouping.MILESTONE)

        assertEquals(listOf("m1", "m2", null), sections.map { it.milestone?.id })
        assertEquals(listOf("b", "d"), sections.last().tasks.map { it.id })
        assertEquals(listOf("c"), sections.first().tasks.map { it.id })
        val byState = projectTaskSections(tasks + task("w", TaskState.WAITING), milestones, ProjectTaskGrouping.STATE)
        assertEquals(listOf(TaskState.TODO, TaskState.WAITING), byState.map { it.state })
        assertEquals(4, projectTaskSections(tasks, milestones, ProjectTaskGrouping.NONE).single().tasks.size)
    }
}
