package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.math.sqrt

/**
 * Sober gamification (spec §10, ADR 0039): points for what was actually done, computed on the device from
 * the data it already has. Nothing is stored and nothing is ever taken away for a day off.
 */
data class Points(
    val total: Long,
    val level: Int,
    val toNextLevel: Long,
    /** Days in a row, up to today or yesterday, with something done. */
    val days: Int,
) {
    companion object {
        private const val TASK = 10L
        private const val ROUTINE = 15L
        private const val PARTIAL_ROUTINE = 5L
        private const val BLOCK_MS = 25 * 60_000L
        private const val BLOCK = 5L
        private const val LEVEL_BASE = 100.0

        fun of(data: AnalyticsData, today: LocalDate): Points {
            val tasks = data.tasks.filter { it.done }
            val completed = data.runs.filter { it.state == RunState.COMPLETED }
            val partial = data.runs.filter { it.state == RunState.PARTIAL }
            val focus = data.activities.filter { it.focus }.sumOf { it.durationMs }
            val total =
                tasks.size * TASK + completed.size * ROUTINE + partial.size * PARTIAL_ROUTINE + focus / BLOCK_MS * BLOCK
            val active =
                buildSet {
                    tasks.forEach { task -> task.completedOn?.let(::add) }
                    (completed + partial).forEach { add(it.day) }
                    data.activities.forEach { add(it.start.date) }
                }
            // Level n starts at 100 * (n - 1) squared: each one asks a bit more than the one before.
            val level = sqrt(total / LEVEL_BASE).toInt() + 1
            val next = (LEVEL_BASE * level * level).toLong()
            return Points(total, level, next - total, inARow(active, today))
        }

        private fun inARow(active: Set<LocalDate>, today: LocalDate): Int {
            var day = if (today in active) today else today.minus(1, DateTimeUnit.DAY)
            var count = 0
            while (day in active) {
                count++
                day = day.minus(1, DateTimeUnit.DAY)
            }
            return count
        }
    }
}
