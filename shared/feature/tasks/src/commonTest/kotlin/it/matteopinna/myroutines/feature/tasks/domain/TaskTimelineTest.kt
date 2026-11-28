package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class TaskTimelineTest {
    private val today = LocalDate(2026, 11, 28)
    private val window = TimelineWindow(today, 7)

    private fun task(
        id: String,
        planned: LocalDate? = null,
        due: LocalDate? = null,
        state: TaskState = TaskState.TODO,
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
        completedAt = null,
        projectId = null,
    )

    private fun day(offset: Int) = LocalDate.fromEpochDays(today.toEpochDays() + offset)

    private fun group(vararg tasks: Task) = TaskGroup(GroupKey.ByProject(null), tasks.toList())

    @Test
    fun spanGoesFromPlannedToDueAndKeepsOrder() {
        assertEquals(DateSpan(day(1), day(4)), task("a", planned = day(1), due = day(4)).dateSpan())
        assertEquals(DateSpan(day(1), day(4)), task("b", planned = day(4), due = day(1)).dateSpan())
        assertEquals(DateSpan(day(2), day(2)), task("c", due = day(2)).dateSpan())
        assertEquals(DateSpan(day(3), day(3)), task("d", planned = day(3)).dateSpan())
        assertNull(task("e").dateSpan())
    }

    @Test
    fun windowKnowsItsDaysAndMovesByWholeWindows() {
        assertEquals(day(6), window.end)
        assertEquals(7, window.dates.size)
        assertEquals(day(7), window.shifted(1).start)
        assertEquals(day(-7), window.shifted(-1).start)
        assertTrue(window.contains(day(6)))
        assertFalse(window.contains(day(7)))
    }

    @Test
    fun barsAreClippedToTheWindowAndSayWhereTheyGoOn() {
        val long = task("long", planned = day(-3), due = day(10))
        val bar =
            buildTimeline(listOf(group(long)), window, today)
                .lanes
                .single()
                .bars
                .single()
        assertEquals(0, bar.first)
        assertEquals(6, bar.last)
        assertTrue(bar.startsBefore)
        assertTrue(bar.endsAfter)
        assertFalse(bar.overdue)
    }

    @Test
    fun countsWhatIsNotDrawn() {
        val timeline =
            buildTimeline(
                listOf(
                    group(
                        task("past", due = day(-2)),
                        task("later", planned = day(9)),
                        task("undated"),
                        task("done", due = day(1), state = TaskState.COMPLETED),
                        task("shown", due = day(2)),
                    ),
                ),
                window,
                today,
            )
        assertEquals(
            listOf("shown"),
            timeline.lanes
                .single()
                .bars
                .map { it.task.id },
        )
        assertEquals(1, timeline.before)
        assertEquals(1, timeline.after)
        assertEquals(1, timeline.undated)
    }

    @Test
    fun overdueBarsAreMarkedWhenTheWindowIsInThePast() {
        val late = task("late", planned = day(-5), due = day(-1))
        val bar =
            buildTimeline(listOf(group(late)), window.shifted(-1), today)
                .lanes
                .single()
                .bars
                .single()
        assertTrue(bar.overdue)
        assertEquals(2, bar.first)
        assertEquals(6, bar.last)
    }

    @Test
    fun barsAreOrderedByFirstDayThenLastDayAndEmptyLanesDisappear() {
        val groups =
            listOf(
                group(
                    task("c", planned = day(3)),
                    task("b", planned = day(1), due = day(5)),
                    task("a", planned = day(1), due = day(2)),
                ),
                TaskGroup(GroupKey.Closed, listOf(task("x", due = day(1), state = TaskState.COMPLETED))),
            )
        val timeline = buildTimeline(groups, window, today)
        assertEquals(1, timeline.lanes.size)
        assertEquals(
            listOf("a", "b", "c"),
            timeline.lanes
                .single()
                .bars
                .map { it.task.id },
        )
    }

    @Test
    fun noDatedTaskInTheWindowIsAnEmptyTimeline() {
        assertTrue(buildTimeline(listOf(group(task("a"))), window, today).isEmpty)
    }

    @Test
    fun draggingShiftsPlannedAndDueTogether() {
        val shifted = task("a", planned = day(1), due = day(4)).shiftedDates(2)
        assertEquals(day(3), shifted?.plannedDate)
        assertEquals(day(6), shifted?.dueDate)
        val back = task("b", due = day(2)).shiftedDates(-3)
        assertNull(back?.plannedDate)
        assertEquals(day(-1), back?.dueDate)
    }

    @Test
    fun noShiftWithoutMovementDatesHardDeadlineOrClosedTask() {
        assertNull(task("a", due = day(1)).shiftedDates(0))
        assertNull(task("b").shiftedDates(2))
        assertNull(task("c", due = day(1), state = TaskState.COMPLETED).shiftedDates(2))
        assertNull(task("d", due = day(1)).copy(hardDeadline = true).shiftedDates(2))
        assertFalse(task("d", due = day(1)).copy(hardDeadline = true).canShiftDates())
        assertTrue(task("e", planned = day(1)).canShiftDates())
    }

    @Test
    fun dragDistanceRoundsToWholeDays() {
        assertEquals(0, daysDragged(30f, 100f))
        assertEquals(1, daysDragged(60f, 100f))
        assertEquals(-2, daysDragged(-190f, 100f))
        assertEquals(0, daysDragged(500f, 0f))
    }
}
