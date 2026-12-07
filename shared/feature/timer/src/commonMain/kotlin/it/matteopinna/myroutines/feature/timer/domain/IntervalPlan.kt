package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

enum class PlanPhase { WORK, REST }

/** One stretch of a plan: [round] is 1-based and shared by a work stretch and the rest after it. */
data class PlanSegment(
    val phase: PlanPhase,
    val round: Int,
    val duration: Duration,
)

/** Where a running time falls inside a plan. When [finished], [segment] is the last one and [remaining] is zero. */
data class PlanPosition(
    val segment: PlanSegment,
    val rounds: Int,
    val remaining: Duration,
    val finished: Boolean,
)

/**
 * The scheme of an interval or progressive timer (ADR 0027): [rounds] stretches of work with a rest between
 * them. With a [stepSeconds] above zero each work stretch lasts that much longer than the one before.
 * Everything is derived from the running time, so a pause or a restart cannot move it.
 */
data class IntervalPlan(
    val workSeconds: Int,
    val restSeconds: Int,
    val rounds: Int,
    val stepSeconds: Int = 0,
) {
    val isProgressive: Boolean get() = stepSeconds > 0

    val segments: List<PlanSegment> by lazy(LazyThreadSafetyMode.NONE) {
        buildList {
            for (round in 1..rounds) {
                add(PlanSegment(PlanPhase.WORK, round, (workSeconds + (round - 1) * stepSeconds).seconds))
                if (round < rounds && restSeconds > 0) add(PlanSegment(PlanPhase.REST, round, restSeconds.seconds))
            }
        }
    }

    /** Running time at which each stretch ends; the last one is [total]. */
    val ends: List<Duration> by lazy(LazyThreadSafetyMode.NONE) {
        var sum = Duration.ZERO
        segments.map { segment ->
            sum += segment.duration
            sum
        }
    }

    val total: Duration get() = ends.last()

    fun positionAt(elapsed: Duration): PlanPosition {
        val index = ends.indexOfFirst { elapsed < it }
        val finished = index < 0
        val at = if (finished) segments.lastIndex else index
        return PlanPosition(
            segment = segments[at],
            rounds = rounds,
            remaining = if (finished) Duration.ZERO else ends[at] - elapsed.coerceAtLeast(Duration.ZERO),
            finished = finished,
        )
    }

    fun validate(): AppError.Validation? =
        when {
            workSeconds !in MIN_WORK..MAX_WORK -> outOfRange("workSeconds")
            restSeconds !in 0..MAX_REST -> outOfRange("restSeconds")
            rounds !in 1..MAX_ROUNDS -> outOfRange("rounds")
            stepSeconds !in 0..MAX_STEP -> outOfRange("stepSeconds")
            lastWorkSeconds() > MAX_WORK -> outOfRange("workSeconds")
            total > MAX_TOTAL -> outOfRange("total")
            else -> null
        }

    private fun lastWorkSeconds(): Long = workSeconds.toLong() + (rounds - 1).toLong() * stepSeconds

    private fun outOfRange(field: String) =
        AppError.Validation(field, "Out of range", AppError.Validation.Reason.OUT_OF_RANGE)

    /** The text stored in `plan` columns and sync payloads: "work,rest,rounds,step". */
    fun encode(): String = "$workSeconds,$restSeconds,$rounds,$stepSeconds"

    companion object {
        const val MIN_WORK = 5
        const val MAX_WORK = 7_200
        const val MAX_REST = 3_600
        const val MAX_ROUNDS = 60
        const val MAX_STEP = 1_800
        val MAX_TOTAL: Duration = 12.hours

        /** The plan in [text], or null when it is empty, malformed or out of range: never a half-valid plan. */
        fun decode(text: String?): IntervalPlan? {
            val parts = text?.split(',')?.map { it.trim().toIntOrNull() ?: return null } ?: return null
            if (parts.size != PARTS) return null
            val (work, rest, rounds, step) = parts
            return IntervalPlan(work, rest, rounds, step).takeIf { it.validate() == null }
        }

        private const val PARTS = 4
    }
}
