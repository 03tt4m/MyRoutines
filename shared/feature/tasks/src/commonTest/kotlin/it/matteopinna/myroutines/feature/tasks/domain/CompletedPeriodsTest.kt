package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class CompletedPeriodsTest {
    private val now = Instant.parse("2026-12-17T12:00:00Z")

    private fun done(id: String, ago: Duration?) =
        Task(
            id = id,
            parentId = null,
            title = id,
            notes = "",
            state = TaskState.COMPLETED,
            priority = Priority.NONE,
            asap = false,
            dueDate = null,
            hardDeadline = false,
            plannedDate = null,
            estimateMinutes = null,
            createdAt = Instant.fromEpochMilliseconds(0),
            completedAt = ago?.let { now - it },
        )

    private fun split(vararg tasks: Task) =
        byCompletionPeriod(tasks.toList(), now).map { (period, list) -> period to list.map { it.id } }

    @Test
    fun splitsByLastDayLastWeekAndEarlierLatestFirst() {
        val result =
            split(
                done("old", 30.days),
                done("yesterdayAndMore", 25.hours),
                done("morning", 3.hours),
                done("justNow", 1.hours),
            )

        assertEquals(
            listOf(
                CompletedPeriod.LAST_DAY to listOf("justNow", "morning"),
                CompletedPeriod.LAST_WEEK to listOf("yesterdayAndMore"),
                CompletedPeriod.EARLIER to listOf("old"),
            ),
            result,
        )
    }

    @Test
    fun aPeriodEndsExactlyAtItsLength() {
        val result = split(done("day", 24.hours), done("week", 7.days))

        assertEquals(
            listOf(CompletedPeriod.LAST_WEEK to listOf("day"), CompletedPeriod.EARLIER to listOf("week")),
            result,
        )
    }

    @Test
    fun anUnknownMomentCountsAsOldAndEmptyPeriodsAreLeftOut() {
        assertEquals(listOf(CompletedPeriod.EARLIER to listOf("unknown")), split(done("unknown", null)))
        assertEquals(emptyList(), split())
    }
}
