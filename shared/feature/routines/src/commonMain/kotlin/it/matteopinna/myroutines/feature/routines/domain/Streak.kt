package it.matteopinna.myroutines.feature.routines.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

data class Streak(
    /** Planned days in a row with the routine done, up to today. */
    val current: Int,
    val best: Int,
    /** Runs completed in the last 7 days, planned or not. */
    val lastWeek: Int,
)

/**
 * Spec §4 Frequency/streaks, first version: only planned days count. A skipped day neither breaks nor
 * extends the streak; today does not break it until it is over. A day counts when a run on it is
 * completed or partial.
 */
object Streaks {
    private const val MAX_DAYS = 3 * 366

    fun compute(
        days: Set<DayOfWeek>,
        outcomes: Map<LocalDate, RunState>,
        today: LocalDate,
        since: LocalDate,
    ): Streak {
        val lastWeek =
            outcomes.count { (day, state) ->
                state.counts && day > today.minus(DatePeriod(days = 7)) && day <= today
            }
        if (days.isEmpty()) return Streak(current = 0, best = 0, lastWeek = lastWeek)

        var current = 0
        var best = 0
        var run = 0
        var currentClosed = false
        var day = today
        var steps = 0
        while (day >= since && steps < MAX_DAYS) {
            if (day.dayOfWeek in days) {
                val state = outcomes[day]
                when {
                    state?.counts == true -> {
                        run++
                    }

                    state == RunState.SKIPPED || (day == today && state?.isActive != false) -> {}

                    else -> {
                        if (!currentClosed) {
                            current = run
                            currentClosed = true
                        }
                        best = maxOf(best, run)
                        run = 0
                    }
                }
            }
            day = day.minus(DatePeriod(days = 1))
            steps++
        }
        if (!currentClosed) current = run
        best = maxOf(best, run)
        return Streak(current = current, best = best, lastWeek = lastWeek)
    }

    /** The best state of each day, when a day has several runs. */
    fun dayOutcomes(runs: List<RoutineRun>): Map<LocalDate, RunState> =
        runs.groupBy { it.day }.mapValues { (_, sameDay) -> sameDay.map { it.state }.minBy { it.rank } }

    /** Streak of one routine from all its runs; days before its first run do not count as missed. */
    fun of(routine: Routine, runs: List<RoutineRun>, today: LocalDate): Streak =
        compute(routine.days, dayOutcomes(runs), today, since = runs.minOfOrNull { it.day } ?: today)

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
