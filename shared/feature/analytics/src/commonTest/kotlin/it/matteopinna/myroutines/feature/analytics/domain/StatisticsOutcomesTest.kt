package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StatisticsOutcomesTest : StatisticsFixture() {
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
