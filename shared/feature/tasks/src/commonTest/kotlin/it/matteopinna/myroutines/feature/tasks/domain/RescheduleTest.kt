package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class RescheduleTest {
    private val now = LocalDateTime(2026, 12, 8, 10, 0)

    @Test
    fun anEarlierDayCountsAndALaterOneDoesNot() {
        assertTrue(task(LocalDate(2026, 12, 7)).needsRescheduling(now))
        assertFalse(task(LocalDate(2026, 12, 9), minute = 0).needsRescheduling(now))
        assertFalse(task(null).needsRescheduling(now))
    }

    @Test
    fun todayCountsOnlyOnceTheFixedTimeIsOver() {
        val day = LocalDate(2026, 12, 8)
        assertFalse(task(day).needsRescheduling(now))
        assertTrue(task(day, minute = 9 * 60 + 45).needsRescheduling(now))
        assertFalse(task(day, minute = 9 * 60 + 50).needsRescheduling(now))
        assertFalse(task(day, minute = 9 * 60, minutes = 90).needsRescheduling(now))
    }

    @Test
    fun aClosedTaskNeverCounts() {
        assertFalse(task(LocalDate(2026, 12, 7), state = TaskState.COMPLETED).needsRescheduling(now))
    }

    private fun task(
        day: LocalDate?,
        minute: Int? = null,
        minutes: Int? = null,
        state: TaskState = TaskState.TODO,
    ) = Task(
        id = "t",
        parentId = null,
        title = "t",
        notes = "",
        state = state,
        priority = Priority.NONE,
        asap = false,
        dueDate = null,
        hardDeadline = false,
        plannedDate = day,
        estimateMinutes = minutes,
        createdAt = Instant.fromEpochMilliseconds(0),
        completedAt = null,
        plannedMinute = minute,
    )
}
