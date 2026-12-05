package it.matteopinna.myroutines.feature.routines.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Metrics of one routine over a window of days (spec §4 Frequency/streaks: routine metrics). */
data class RoutineStats(
    /** Planned days in the window, today only once it counts. */
    val plannedDays: Int,
    /** Of those, the days with a completed or partial run. */
    val doneDays: Int,
    /** Average active minutes of the completed or partial runs in the window. */
    val averageMinutes: Int?,
    val interruptions: Int,
    val variants: Map<Variant, Int>,
) {
    val ratePercent: Int? get() = if (plannedDays == 0) null else doneDays * PERCENT / plannedDays

    private companion object {
        const val PERCENT = 100
    }
}

object RoutineInsights {
    const val WINDOW_DAYS = 30
    private const val USUAL_RUNS = 10
    private const val USUAL_MIN_RUNS = 3

    /**
     * Spec §4 Duration "adaptive from history": the median active time of the last completed runs of
     * [variant], once there are at least three. [runs] newest first, as the repository gives them.
     */
    fun usualMinutes(runs: List<RoutineRun>, variant: Variant): Int? {
        val minutes =
            runs
                .filter { it.variant == variant && it.state == RunState.COMPLETED && it.endedAt != null }
                .take(USUAL_RUNS)
                .mapNotNull { run -> run.endedAt?.let { run.activeTimeAt(it).inWholeMinutes.toInt() } }
                .filter { it > 0 }
        if (minutes.size < USUAL_MIN_RUNS) return null
        val sorted = minutes.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle] + 1) / 2
    }

    /** Days before the first run are not counted as missed, as for the streak. */
    fun stats(routine: Routine, runs: List<RoutineRun>, today: LocalDate, days: Int = WINDOW_DAYS): RoutineStats {
        val from = today.minus(DatePeriod(days = days - 1))
        val window = runs.filter { it.day in from..today }
        val outcomes = Streaks.dayOutcomes(runs)
        val first = runs.minOfOrNull { it.day }
        var planned = 0
        var done = 0
        if (first != null) {
            var day = maxOf(from, first)
            while (day <= today) {
                val state = outcomes[day]
                val counts = state == RunState.COMPLETED || state == RunState.PARTIAL
                val due = day < today || counts
                if (due && routine.isPlannedOn(day) && state != RunState.SKIPPED) {
                    planned++
                    if (counts) done++
                }
                day = day.plus(DatePeriod(days = 1))
            }
        }
        val counted =
            window.filter {
                (it.state == RunState.COMPLETED || it.state == RunState.PARTIAL) &&
                    it.endedAt != null
            }
        val average =
            counted
                .mapNotNull { run -> run.endedAt?.let { run.activeTimeAt(it).inWholeMinutes } }
                .takeIf { it.isNotEmpty() }
                ?.average()
                ?.let { kotlin.math.round(it).toInt() }
        return RoutineStats(
            plannedDays = planned,
            doneDays = done,
            averageMinutes = average,
            interruptions = window.count { it.state == RunState.ABANDONED },
            variants = counted.groupingBy { it.variant }.eachCount(),
        )
    }
}
