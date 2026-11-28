package it.matteopinna.myroutines.feature.routines.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

data class Streak(
    /** Planned days in a row with the routine done, up to today. */
    val current: Int,
    val best: Int,
    /** Runs completed in the last 7 days, planned or not. */
    val lastWeek: Int,
    /** Days counted since Monday, planned or not. */
    val thisWeek: Int = 0,
    /** Weeks in a row up to this one that reached the weekly target; zero without a target. */
    val weeksInARow: Int = 0,
)

/**
 * Spec §4 Frequency/streaks. Only planned days count for the streak in days: a skipped day neither
 * breaks nor extends it, today does not break it until it is over, and up to [StreakRules.grace] missed
 * days in a row are tolerated. A day counts when a run on it is completed or partial. The weekly streak
 * counts every day with a run, planned or spontaneous; the current week does not break it while open.
 */
object Streaks {
    private const val MAX_DAYS = 3 * 366
    private const val DAYS_PER_WEEK = 7

    fun compute(
        planned: (LocalDate) -> Boolean,
        outcomes: Map<LocalDate, RunState>,
        today: LocalDate,
        since: LocalDate,
        rules: StreakRules = StreakRules(),
    ): Streak {
        val counted = outcomes.filterValues { it.counts }.keys
        val lastWeek = counted.count { it > today.minus(DatePeriod(days = DAYS_PER_WEEK)) && it <= today }
        val weekly = weekly(counted, today, since, rules.weeklyTarget)
        var current = 0
        var best = 0
        var run = 0
        var misses = 0
        var currentClosed = false
        var day = today
        var steps = 0
        while (day >= since && steps < MAX_DAYS) {
            if (planned(day)) {
                val state = outcomes[day]
                when {
                    state?.counts == true -> {
                        run++
                        misses = 0
                    }

                    state == RunState.SKIPPED || (day == today && state?.isActive != false) -> {}

                    ++misses > rules.grace -> {
                        if (!currentClosed) {
                            current = run
                            currentClosed = true
                        }
                        best = maxOf(best, run)
                        run = 0
                        misses = 0
                    }
                }
            }
            day = day.minus(DatePeriod(days = 1))
            steps++
        }
        if (!currentClosed) current = run
        best = maxOf(best, run)
        return Streak(current, best, lastWeek, weekly.first, weekly.second)
    }

    /** Days counted this week, and weeks in a row reaching [target]. */
    private fun weekly(counted: Set<LocalDate>, today: LocalDate, since: LocalDate, target: Int?): Pair<Int, Int> {
        var monday = today.minus(DatePeriod(days = today.dayOfWeek.ordinal))
        val countIn = { start: LocalDate -> counted.count { it >= start && it < start.plusDays(DAYS_PER_WEEK) } }
        val thisWeek = countIn(monday)
        if (target == null) return thisWeek to 0
        var weeks = if (thisWeek >= target) 1 else 0
        monday = monday.minus(DatePeriod(days = DAYS_PER_WEEK))
        while (monday.plusDays(DAYS_PER_WEEK) > since && countIn(monday) >= target) {
            weeks++
            monday = monday.minus(DatePeriod(days = DAYS_PER_WEEK))
        }
        return thisWeek to weeks
    }

    private fun LocalDate.plusDays(days: Int): LocalDate = minus(DatePeriod(days = -days))

    /** The best state of each day, when a day has several runs. */
    fun dayOutcomes(runs: List<RoutineRun>): Map<LocalDate, RunState> =
        runs.groupBy { it.day }.mapValues { (_, sameDay) -> sameDay.map { it.state }.minBy { it.rank } }

    /** Streak of one routine from all its runs; days before its first run do not count as missed. */
    fun of(routine: Routine, runs: List<RoutineRun>, today: LocalDate): Streak =
        compute(
            routine::isPlannedOn,
            dayOutcomes(runs),
            today,
            since = runs.minOfOrNull { it.day } ?: today,
            rules = routine.streakRules,
        )

    private val RunState.counts: Boolean get() = this == RunState.COMPLETED || this == RunState.PARTIAL

    private val RunState.rank: Int
        get() =
            when (this) {
                RunState.COMPLETED -> 0
                RunState.PARTIAL -> 1
                RunState.RUNNING, RunState.PAUSED -> 2
                RunState.SKIPPED -> 3
                RunState.ABANDONED -> 4
            }
}
