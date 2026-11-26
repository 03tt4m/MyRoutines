package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatisticsTest {
    private val week = Period.of(PeriodKind.WEEK, LocalDate(2026, 11, 26)) // 23 - 29 Nov
    private val today = LocalDate(2026, 11, 26)
    private val minute = 60_000L

    private fun activity(
        day: Int,
        hour: Int,
        minutes: Int,
        focus: Boolean = true,
        interruptions: Int = 0,
        taskId: String? = null,
        category: Group? = null,
        project: Group? = null,
        outcome: ActivityOutcome = ActivityOutcome.COMPLETED,
    ) = ActivityRecord(
        id = "a-$day-$hour",
        title = "Studio",
        start = LocalDateTime(2026, 11, day, hour, 0),
        durationMs = minutes * minute,
        focus = focus,
        interruptions = interruptions,
        outcome = outcome,
        taskId = taskId,
        taskTitle = taskId?.let { "Task $it" },
        project = project,
        category = category,
    )

    @Test
    fun totalsSplitFocusFromOtherTimeAndCountActiveDays() {
        val data =
            AnalyticsData(
                activities = listOf(activity(23, 9, 60), activity(23, 15, 30, focus = false), activity(25, 9, 90)),
            )
        val totals = Statistics.totals(week, data, today)
        assertEquals(180 * minute, totals.trackedMs)
        assertEquals(150 * minute, totals.focusMs)
        assertEquals(2, totals.activeDays)
        assertEquals(3, totals.sessions)
    }

    @Test
    fun dailyMeanCountsOnlyDaysThatHavePassed() {
        // Mon-Thu elapsed (4 days): 90, 0, 90, 0 minutes -> mean 45, lower median 0.
        val data = AnalyticsData(activities = listOf(activity(23, 9, 90), activity(25, 9, 90)))
        val totals = Statistics.totals(week, data, today)
        assertEquals(45 * minute, totals.dailyMeanMs)
        assertEquals(0L, totals.dailyMedianMs)
    }

    @Test
    fun activitiesOutsideThePeriodAreIgnored() {
        val data = AnalyticsData(activities = listOf(activity(22, 9, 60), activity(30, 9, 60)))
        assertEquals(0L, Statistics.totals(week, data, today).trackedMs)
    }

    @Test
    fun runningPeriodIsComparedWithTheSameNumberOfDaysBefore() {
        val before = Statistics.comparable(week, today)
        assertEquals(LocalDate(2026, 11, 16), before.start)
        assertEquals(LocalDate(2026, 11, 19), before.end)
        // A finished period is compared whole.
        assertEquals(week.previous(), Statistics.comparable(week, LocalDate(2026, 12, 5)))
    }

    @Test
    fun timelineUsesHoursForADayAndDaysForAWeek() {
        val data = listOf(activity(23, 9, 60), activity(23, 9, 30, focus = false))
        val day = Statistics.timeline(Period.of(PeriodKind.DAY, LocalDate(2026, 11, 23)), data)
        assertEquals(Granularity.HOUR, day.granularity)
        assertEquals(24, day.buckets.size)
        assertEquals(90 * minute, day.buckets[9].trackedMs)
        assertEquals(60 * minute, day.buckets[9].focusMs)

        val weekly = Statistics.timeline(week, data)
        assertEquals(Granularity.DAY, weekly.granularity)
        assertEquals(7, weekly.buckets.size)
        assertEquals(90 * minute, weekly.buckets[0].trackedMs)
    }

    @Test
    fun yearIsGroupedByMonth() {
        val year = Period.of(PeriodKind.YEAR, today)
        val timeline = Statistics.timeline(year, listOf(activity(23, 9, 60)))
        assertEquals(Granularity.MONTH, timeline.granularity)
        assertEquals(12, timeline.buckets.size)
        assertEquals(60 * minute, timeline.buckets[10].trackedMs)
    }

    @Test
    fun heatmapSpreadsALongSessionOverTheHoursItCovered() {
        // Monday 2026-11-23, 9:30 for 90 minutes: 30 min in hour 9, 60 in hour 10.
        val record = activity(23, 9, 90).copy(start = LocalDateTime(2026, 11, 23, 9, 30))
        val heat = Statistics.heatmap(listOf(record))
        assertEquals(30 * minute, heat.cells[0][9])
        assertEquals(60 * minute, heat.cells[0][10])
        assertEquals(60 * minute, heat.maxMs)
    }

    @Test
    fun heatmapWrapsPastSundayMidnight() {
        // Sunday 2026-11-29, 23:30 for 60 minutes: 30 in Sunday 23, 30 in Monday 0.
        val record = activity(29, 23, 60).copy(start = LocalDateTime(2026, 11, 29, 23, 30))
        val heat = Statistics.heatmap(listOf(record))
        assertEquals(30 * minute, heat.cells[6][23])
        assertEquals(30 * minute, heat.cells[0][0])
    }

    @Test
    fun focusStatsReportRateCausesAndOutcomes() {
        val data =
            AnalyticsData(
                activities =
                    listOf(
                        activity(23, 9, 60, interruptions = 2),
                        activity(24, 9, 60, interruptions = 1, outcome = ActivityOutcome.INTERRUPTED),
                        activity(25, 9, 30, focus = false),
                    ),
                interruptions =
                    listOf(
                        InterruptionRecord(InterruptionCause.PHONE, LocalDateTime(2026, 11, 23, 9, 10), 5 * minute),
                        InterruptionRecord(InterruptionCause.PHONE, LocalDateTime(2026, 11, 23, 9, 30), 3 * minute),
                        InterruptionRecord(InterruptionCause.PEOPLE, LocalDateTime(2026, 11, 24, 9, 30), null),
                    ),
            )
        val focus = Statistics.focus(data)
        assertEquals(2, focus.sessions)
        assertEquals(120 * minute, focus.focusMs)
        assertEquals(3, focus.interruptions)
        assertEquals(15, focus.interruptionsPerHourTenths) // 1.5 per hour
        assertEquals(InterruptionCause.PHONE, focus.causes.first().cause)
        assertEquals(8 * minute, focus.causes.first().durationMs)
        assertEquals(1, focus.outcomes[ActivityOutcome.INTERRUPTED])
    }

    @Test
    fun interruptionRateNeedsHalfAnHourOfFocus() {
        val data = AnalyticsData(activities = listOf(activity(23, 9, 20, interruptions = 3)))
        assertNull(Statistics.focus(data).interruptionsPerHourTenths)
    }

    @Test
    fun planComparesBlocksWithTrackedTimeOnThoseDays() {
        val data =
            AnalyticsData(
                activities = listOf(activity(23, 9, 120), activity(24, 9, 60)),
                blocks =
                    listOf(
                        PlannedBlock(LocalDate(2026, 11, 23), 120, "t1"),
                        PlannedBlock(LocalDate(2026, 11, 23), 60, "t2"),
                    ),
                tasks =
                    listOf(
                        task("t1", done = true, completedOn = LocalDate(2026, 11, 23)),
                        task("t2", done = false, plannedDate = LocalDate(2026, 11, 23)),
                    ),
            )
        val plan = Statistics.plan(week, data, today)
        assertEquals(180 * minute, plan.plannedMs)
        assertEquals(120 * minute, plan.trackedOnPlannedDaysMs) // the 24th had no blocks
        assertEquals(66, plan.realismPercent)
        assertEquals(2, plan.plannedTasks)
        assertEquals(1, plan.plannedTasksDone)
        assertEquals(1, plan.missedTasks)
    }

    @Test
    fun estimateAccuracyUsesTheMedianAndListsTheBiggestOverruns() {
        val data =
            AnalyticsData(
                tasks =
                    listOf(
                        task("a", true, LocalDate(2026, 11, 23), estimate = 60, trackedMin = 60),
                        task("b", true, LocalDate(2026, 11, 24), estimate = 30, trackedMin = 90),
                        task("c", true, LocalDate(2026, 11, 25), estimate = 60, trackedMin = 120),
                        task("d", true, LocalDate(2026, 11, 25), estimate = null, trackedMin = 50),
                    ),
            )
        val plan = Statistics.plan(week, data, today)
        assertEquals(3, plan.estimatedTasks)
        assertEquals(200, plan.estimateMedianPercent) // ratios 100, 300, 200 -> 200
        assertEquals(
            "b",
            plan.overruns
                .first()
                .title
                .removePrefix("Task "),
        )
    }

    @Test
    fun lateTasksAreThoseFinishedAfterTheirDeadline() {
        val data =
            AnalyticsData(
                tasks =
                    listOf(
                        task("a", true, LocalDate(2026, 11, 25), dueDate = LocalDate(2026, 11, 24)),
                        task("b", true, LocalDate(2026, 11, 25), dueDate = LocalDate(2026, 11, 25)),
                    ),
            )
        assertEquals(1, Statistics.plan(week, data, today).lateTasks)
    }

    @Test
    fun routinesCountFinishedRunsOnly() {
        val runs =
            listOf(
                RoutineRunRecord("r", "Mattina", LocalDate(2026, 11, 23), RunState.COMPLETED),
                RoutineRunRecord("r", "Mattina", LocalDate(2026, 11, 24), RunState.PARTIAL),
                RoutineRunRecord("r", "Mattina", LocalDate(2026, 11, 25), RunState.SKIPPED),
                RoutineRunRecord("r", "Mattina", LocalDate(2026, 11, 26), RunState.RUNNING),
            )
        val stats = Statistics.routines(runs).single()
        assertEquals(3, stats.runs)
        assertEquals(1, stats.completed)
        assertEquals(1, stats.partial)
        assertEquals(1, stats.missed)
        assertEquals(33, stats.completionPercent)
    }

    @Test
    fun reviewsAverageTheRatings() {
        val stats =
            Statistics.reviews(
                listOf(
                    DayReviewRecord(LocalDate(2026, 11, 23), true, 4),
                    DayReviewRecord(LocalDate(2026, 11, 24), true, 3),
                    DayReviewRecord(LocalDate(2026, 11, 25), false, null),
                ),
            )
        assertEquals(2, stats.closedDays)
        assertEquals(1, stats.skippedDays)
        assertEquals(35, stats.averageRatingTenths)
    }

    @Test
    fun medianOfAnEvenListIsALowerValueThatHappened() {
        assertEquals(2L, Statistics.median(listOf(4, 1, 2, 9)))
        assertEquals(0L, Statistics.median(emptyList()))
    }

    @Test
    fun reportIsEmptyWithoutData() {
        val report = Statistics.report(week, AnalyticsData(), AnalyticsData(), today)
        assertTrue(report.isEmpty)
        assertTrue(report.insights.isEmpty())
    }

    private fun task(
        id: String,
        done: Boolean,
        completedOn: LocalDate? = null,
        plannedDate: LocalDate? = null,
        dueDate: LocalDate? = null,
        estimate: Int? = null,
        trackedMin: Int = 0,
    ) = TaskRecord(id, "Task $id", done, completedOn, plannedDate, dueDate, estimate, trackedMin * minute)

    @Test
    fun goalsCountWhatHappenedInThePeriodOnly() {
        val inside = LocalDate(2026, 11, 24)
        val outside = LocalDate(2026, 10, 1)
        val data =
            AnalyticsData(
                goalEvents =
                    listOf(
                        GoalEventRecord("a", "Studiare", GoalEventType.COMPLETED, inside),
                        GoalEventRecord("b", "Correre", GoalEventType.ABANDONED, inside),
                        GoalEventRecord("b", "Correre", GoalEventType.RESIZED, inside),
                        GoalEventRecord("c", "Leggere", GoalEventType.COMPLETED, outside),
                    ),
                milestones = listOf(MilestoneRecord("Prima parte", "Studiare", inside)),
                activeGoals = 2,
            )
        val stats = Statistics.goals(Period.of(PeriodKind.WEEK, inside), data)
        assertEquals(listOf("Studiare"), stats.completed)
        assertEquals(1, stats.abandoned)
        assertEquals(1, stats.resized)
        assertEquals(2, stats.active)
        assertEquals(1, stats.milestones.size)
    }
}
