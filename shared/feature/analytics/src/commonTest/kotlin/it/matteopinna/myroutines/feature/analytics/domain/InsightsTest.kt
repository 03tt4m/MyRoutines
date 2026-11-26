@file:Suppress("ktlint:standard:max-line-length")

package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InsightsTest {
    private val minute = 60_000L
    private val period = Period.of(PeriodKind.WEEK, LocalDate(2026, 11, 26))

    private fun report(
        totals: Totals = Totals(),
        previous: Totals = Totals(),
        focus: FocusStats = emptyFocus,
        plan: PlanStats = emptyPlan,
        routines: List<RoutineStats> = emptyList(),
    ) = Report(
        period,
        period.previous(),
        totals,
        previous,
        Timeline(Granularity.DAY, emptyList()),
        Heatmap(List(7) { List(24) { 0L } }),
        focus,
        plan,
        routines,
        ReviewStats(0, 0, null),
        emptyList(),
    )

    private val emptyFocus = FocusStats(0, 0, 0, 0, 0, null, emptyList(), emptyMap(), List(24) { 0L })
    private val emptyPlan = PlanStats(0, 0, 0, 0, 0, 0, 0, 0, null, emptyList())

    private fun types(report: Report) = Insights.find(report).map { it.type }

    @Test
    fun noInsightsWithoutData() {
        assertTrue(Insights.find(report()).isEmpty())
    }

    @Test
    fun trendNeedsEnoughTimeOnBothSides() {
        val big = Totals(trackedMs = 600 * minute)
        assertEquals(
            listOf(InsightType.TIME_UP),
            types(report(totals = big, previous = Totals(trackedMs = 300 * minute))),
        )
        assertEquals(
            listOf(InsightType.TIME_DOWN),
            types(report(totals = Totals(trackedMs = 300 * minute), previous = big)),
        )
        // Under an hour before: not enough to talk about it.
        assertTrue(types(report(totals = big, previous = Totals(trackedMs = 30 * minute))).isEmpty())
        // A small change is noise.
        assertTrue(types(report(totals = big, previous = Totals(trackedMs = 550 * minute))).isEmpty())
    }

    @Test
    fun trendIsAFactWithItsPercentage() {
        val insight =
            Insights
                .find(
                    report(totals = Totals(trackedMs = 600 * minute), previous = Totals(trackedMs = 300 * minute)),
                ).single()
        assertEquals(InsightNature.FACT, insight.nature)
        assertEquals(100, insight.values.single())
    }

    @Test
    fun bestHoursIsAHypothesisWithConfidenceFromTheSample() {
        val byHour = MutableList(24) { 0L }
        byHour[9] = 120 * minute
        byHour[10] = 120 * minute
        byHour[15] = 60 * minute
        val focus = emptyFocus.copy(focusMs = 300 * minute, sessions = 6, focusByHour = byHour)
        val insight = Insights.find(report(focus = focus)).single()
        assertEquals(InsightType.BEST_HOURS, insight.type)
        assertEquals(InsightNature.HYPOTHESIS, insight.nature)
        assertEquals(listOf(9, 11, 80), insight.values)
        assertEquals(Confidence.MEDIUM, insight.confidence)
    }

    @Test
    fun bestHoursNeedsFiveSessions() {
        val byHour = MutableList(24) { 0L }
        byHour[9] = 120 * minute
        assertTrue(
            types(
                report(focus = emptyFocus.copy(focusMs = 120 * minute, sessions = 4, focusByHour = byHour)),
            ).isEmpty(),
        )
    }

    @Test
    fun estimatesAreFlaggedOnlyWhenFarFromHundred() {
        fun plan(median: Int, tasks: Int = 4) =
            emptyPlan.copy(estimateMedianPercent = median, estimatedTasks = tasks)
        assertEquals(listOf(InsightType.ESTIMATES_LOW), types(report(plan = plan(150))))
        assertEquals(listOf(InsightType.ESTIMATES_HIGH), types(report(plan = plan(60))))
        assertTrue(types(report(plan = plan(105))).isEmpty())
        assertTrue(types(report(plan = plan(200, tasks = 2))).isEmpty())
    }

    @Test
    fun interruptionCauseNeedsAClearLeader() {
        val causes =
            listOf(
                CauseCount(InterruptionCause.PHONE, 4, 0),
                CauseCount(InterruptionCause.PEOPLE, 3, 0),
                CauseCount(InterruptionCause.OTHER, 3, 0),
            )
        val insight = Insights.find(report(focus = emptyFocus.copy(causes = causes))).single()
        assertEquals(InsightType.INTERRUPTION_CAUSE, insight.type)
        assertEquals("PHONE", insight.subject)
        assertEquals(listOf(40, 4, 10), insight.values)

        val spread = List(5) { CauseCount(InterruptionCause.entries[it], 1, 0) }
        assertTrue(types(report(focus = emptyFocus.copy(causes = spread))).isEmpty())
    }

    @Test
    fun overfullPlanIsASuggestion() {
        val plan = emptyPlan.copy(plannedMs = 600 * minute, trackedOnPlannedDaysMs = 300 * minute, plannedDays = 4)
        val insight = Insights.find(report(plan = plan)).single()
        assertEquals(InsightType.PLAN_TOO_FULL, insight.type)
        assertEquals(InsightNature.SUGGESTION, insight.nature)
        assertEquals(50, insight.values.first())
        assertTrue(types(report(plan = plan.copy(plannedDays = 2))).isEmpty())
    }

    @Test
    fun slippingRoutinesNeedFourRunsAndUnderHalfCompleted() {
        val slipping = RoutineStats("r1", "Sera", runs = 5, completed = 2, partial = 1, missed = 2)
        val fine = RoutineStats("r2", "Mattina", runs = 5, completed = 4, partial = 1, missed = 0)
        val few = RoutineStats("r3", "Studio", runs = 3, completed = 0, partial = 0, missed = 3)
        val insight = Insights.find(report(routines = listOf(slipping, fine, few))).single()
        assertEquals("Sera", insight.subject)
        assertEquals(listOf(2, 5), insight.values)
    }

    @Test
    fun settingsHideMutedDismissedAndEverythingWhenOff() {
        val up = Insight(InsightType.TIME_UP, Confidence.HIGH, listOf(50), 3)
        val best = Insight(InsightType.BEST_HOURS, Confidence.LOW, listOf(9, 11, 40), 5)
        val all = listOf(up, best)
        assertEquals(all, InsightSettings().visible(all, period))
        assertEquals(listOf(best), InsightSettings(mutedTypes = setOf(InsightType.TIME_UP)).visible(all, period))
        val dismissed = InsightSettings(dismissed = setOf(InsightSettings.dismissKey(best, period)))
        assertEquals(listOf(up), dismissed.visible(all, period))
        // The dismissal is for that period only.
        assertEquals(all, dismissed.visible(all, period.previous()))
        assertTrue(InsightSettings(enabled = false).visible(all, period).isEmpty())
    }

    @Test
    fun confidenceGrowsWithTheSample() {
        assertEquals(Confidence.LOW, Confidence.fromSample(2))
        assertEquals(Confidence.MEDIUM, Confidence.fromSample(5))
        assertEquals(Confidence.HIGH, Confidence.fromSample(15))
    }
}
