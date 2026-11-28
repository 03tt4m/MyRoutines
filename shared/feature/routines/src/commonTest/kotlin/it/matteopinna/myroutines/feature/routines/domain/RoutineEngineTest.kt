package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.routine.RoutineSchedule
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Step 4b: completion rules, streak rules, reshaping a run and saving it back to the template. */
class RoutineEngineTest {
    // 2026-11-23 is a Monday.
    private val monday = LocalDate(2026, 11, 23)
    private val start = Instant.fromEpochMilliseconds(1_800_000_000_000)

    private fun day(offset: Int) = monday.plus(DatePeriod(days = offset))

    private fun runStep(
        id: String,
        stepId: String?,
        state: StepState = StepState.PENDING,
        requirement: Requirement = Requirement.MANDATORY,
        isPhase: Boolean = false,
        title: String = id,
    ) = RunStep(id, stepId, title, isPhase, requirement, null, state, null)

    private fun run(
        steps: List<RunStep>,
        state: RunState = RunState.RUNNING,
        variant: Variant = Variant.STANDARD,
        day: LocalDate = monday,
        minutes: Int = 0,
        removed: List<RunStep> = emptyList(),
    ) = RoutineRun(
        id = "run",
        routineId = "r",
        title = "Mattina",
        variant = variant,
        source = RunSource.PLANNED,
        day = day,
        state = state,
        startedAt = start,
        endedAt = if (state.isActive) null else start + minutes.minutes,
        pausedAt = null,
        pause = Duration.ZERO,
        notes = "",
        steps = steps,
        removed = removed,
    )

    @Test
    fun completionRulesDecideCompletedOrPartial() {
        val steps =
            listOf(
                runStep("a", "s1", StepState.DONE),
                runStep("b", "s2", requirement = Requirement.RECOMMENDED),
                runStep("c", "s3"),
            )
        val routine = Routine(id = "r", title = "Mattina")
        val now = start + 10.minutes
        // Only the mandatory "c" is missing; the recommended "b" never holds completion back.
        assertEquals(RunVerdict(RunState.PARTIAL, 1, Duration.ZERO), run(steps).verdict(routine, now))
        val manual = routine.copy(completion = CompletionRule.MANUAL)
        assertEquals(RunState.COMPLETED, run(steps).verdict(manual, now).state)
        val time = routine.copy(completion = CompletionRule.TIME, targetMinutes = 15)
        assertEquals(RunVerdict(RunState.PARTIAL, 0, 5.minutes), run(steps).verdict(time, now))
        assertEquals(RunState.COMPLETED, run(steps).verdict(time, start + 15.minutes).state)
        val both = routine.copy(completion = CompletionRule.STEPS_AND_TIME, targetMinutes = 5)
        assertEquals(RunVerdict(RunState.PARTIAL, 1, Duration.ZERO), run(steps).verdict(both, now))
        // A routine deleted meanwhile falls back to the steps rule.
        assertEquals(RunState.PARTIAL, run(steps).verdict(null, now).state)
    }

    @Test
    fun graceToleratesMissedDaysInARow() {
        val daily = { _: LocalDate -> true }
        // Done today, missed yesterday, done the three days before, missed two days, done one.
        val outcomes =
            mapOf(
                day(0) to RunState.COMPLETED,
                day(-2) to RunState.COMPLETED,
                day(-3) to RunState.COMPLETED,
                day(-4) to RunState.COMPLETED,
                day(-7) to RunState.COMPLETED,
            )
        val strict = Streaks.compute(daily, outcomes, day(0), since = day(-7))
        assertEquals(1, strict.current)
        assertEquals(3, strict.best)
        val lenient = Streaks.compute(daily, outcomes, day(0), since = day(-7), rules = StreakRules(grace = 1))
        // One miss is tolerated, two in a row are not.
        assertEquals(4, lenient.current)
        assertEquals(4, lenient.best)
        val forgiving = Streaks.compute(daily, outcomes, day(0), since = day(-7), rules = StreakRules(grace = 2))
        assertEquals(5, forgiving.current)
    }

    @Test
    fun weeklyTargetCountsWeeksInARow() {
        val never = { _: LocalDate -> false }
        val outcomes =
            mapOf(
                // This week (Mon 23): one so far.
                day(0) to RunState.COMPLETED,
                // Last week: two.
                day(-7) to RunState.COMPLETED,
                day(-5) to RunState.PARTIAL,
                // Two weeks ago: three.
                day(-14) to RunState.COMPLETED,
                day(-13) to RunState.COMPLETED,
                day(-12) to RunState.COMPLETED,
                // Three weeks ago: one only, which ends the series.
                day(-21) to RunState.COMPLETED,
            )
        val streak = Streaks.compute(never, outcomes, day(0), since = day(-21), rules = StreakRules(weeklyTarget = 2))
        assertEquals(1, streak.thisWeek)
        // The open week has not reached the target yet but does not break the series.
        assertEquals(2, streak.weeksInARow)
        assertEquals(0, streak.current)
        val none = Streaks.compute(never, outcomes, day(0), since = day(-21))
        assertEquals(0, none.weeksInARow)
    }

    @Test
    fun changingVariantKeepsHistoryAndFollowsTheNewSteps() {
        val current =
            listOf(
                runStep("r1", "p1", isPhase = true),
                runStep("r2", "s1", StepState.DONE),
                runStep("r3", "s2"),
                runStep("r4", null),
                runStep("r5", "s4", StepState.SKIPPED),
            )
        val full =
            listOf(
                RoutineStep("p1", "Bagno", isPhase = true),
                RoutineStep("s1", "Doccia"),
                RoutineStep("s3", "Skincare"),
                RoutineStep("p2", "Extra", isPhase = true),
                RoutineStep("s5", "Stretching"),
            )
        val plan = RunReshaper.reshape(current, full, refresh = false)
        // s2 is pending and not in the new variant: it goes. s4 was skipped: it stays as history.
        assertEquals(listOf("r3"), plan.removed.map { it.id })
        val order =
            plan.slots.map {
                when (it) {
                    is RunSlot.Kept -> it.step.id
                    is RunSlot.Added -> "+" + it.step.id
                }
            }
        // New template steps come right after the closest earlier template step the run has.
        assertEquals(listOf("r1", "r2", "+s3", "+p2", "+s5", "r4", "r5"), order)
    }

    @Test
    fun applyingTheTemplateRefreshesOnlyStepsStillToDo() {
        val current =
            listOf(runStep("r1", "s1", StepState.DONE, title = "Doccia"), runStep("r2", "s2", title = "Vestirsi"))
        val template = listOf(RoutineStep("s1", "Doccia fredda"), RoutineStep("s2", "Vestirsi bene"))
        val plan = RunReshaper.reshape(current, template, refresh = true)
        val kept = plan.slots.filterIsInstance<RunSlot.Kept>()
        assertNull(kept[0].refresh)
        assertEquals("Vestirsi bene", kept[1].refresh?.title)
        val same = current.map { RoutineStep(it.stepId!!, it.title) }
        assertTrue(RunReshaper.reshape(current, same, refresh = true).isNoOp(current))
    }

    @Test
    fun savingARunToTheTemplateKeepsOtherVariantsInPlace() {
        val template =
            listOf(
                RoutineStep("s1", "Doccia"),
                RoutineStep("s2", "Skincare", variants = setOf(Variant.FULL)),
                RoutineStep("s3", "Vestirsi"),
                RoutineStep("s4", "Caffè"),
            )
        // A STANDARD run: Vestirsi moved first, Doccia renamed, Caffè removed, a step added after Doccia.
        val run =
            run(
                steps =
                    listOf(
                        runStep("r3", "s3", title = "Vestirsi"),
                        runStep("r1", "s1", title = "Doccia fredda"),
                        runStep("r9", null, requirement = Requirement.OPTIONAL, title = "Acqua"),
                    ),
                removed = listOf(runStep("r4", "s4", title = "Caffè")),
            )
        var next = 0
        val (steps, links) = TemplateFromRun.merge(template, run) { "t${++next}" }
        assertEquals(listOf("s3", "s2", "s1", "t1"), steps.map { it.id })
        assertEquals("Doccia fredda", steps[2].title)
        assertEquals(Variant.ALL, steps[3].variants)
        assertEquals(Requirement.OPTIONAL, steps[3].requirement)
        assertEquals(mapOf("r9" to "t1"), links)
    }

    @Test
    fun usualMinutesIsTheMedianOfRecentCompletedRuns() {
        val completed = { minutes: Int -> run(emptyList(), RunState.COMPLETED, minutes = minutes) }
        assertNull(RoutineInsights.usualMinutes(listOf(completed(10), completed(20)), Variant.STANDARD))
        val runs =
            listOf(completed(10), completed(30), completed(20), run(emptyList(), RunState.PARTIAL, minutes = 90))
        assertEquals(20, RoutineInsights.usualMinutes(runs, Variant.STANDARD))
        assertNull(RoutineInsights.usualMinutes(runs, Variant.FULL))
    }

    @Test
    fun statsCountPlannedDaysSinceTheFirstRun() {
        val schedule = RoutineSchedule(days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        val routine = Routine(id = "r", title = "Mattina", schedule = schedule)
        val runs =
            listOf(
                run(emptyList(), RunState.COMPLETED, day = day(-7), minutes = 20),
                run(emptyList(), RunState.ABANDONED, day = day(-5), minutes = 3),
                run(emptyList(), RunState.PARTIAL, variant = Variant.SHORT, day = day(-2), minutes = 10),
            )
        // Planned since day(-7): Mon -7 done, Wed -5 abandoned; today (Mon) not done yet is not counted.
        val stats = RoutineInsights.stats(routine, runs, today = day(0))
        assertEquals(2, stats.plannedDays)
        assertEquals(1, stats.doneDays)
        assertEquals(50, stats.ratePercent)
        assertEquals(1, stats.interruptions)
        assertEquals(15, stats.averageMinutes)
        assertEquals(mapOf(Variant.STANDARD to 1, Variant.SHORT to 1), stats.variants)
    }
}
