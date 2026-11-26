package it.matteopinna.myroutines.feature.analytics.domain

/** Spec §10: an insight says whether it is a fact, a hypothesis or a suggestion. */
enum class InsightNature {
    FACT,
    HYPOTHESIS,
    SUGGESTION,
}

enum class Confidence {
    LOW,
    MEDIUM,
    HIGH,
    ;

    companion object {
        private const val MEDIUM_FROM = 5
        private const val HIGH_FROM = 15

        /** How sure a pattern is, from how many observations support it. */
        fun fromSample(size: Int): Confidence =
            when {
                size >= HIGH_FROM -> HIGH
                size >= MEDIUM_FROM -> MEDIUM
                else -> LOW
            }
    }
}

/** Every kind of insight. The name is stored when the user turns a kind off, so do not rename them. */
enum class InsightType(
    val nature: InsightNature,
) {
    TIME_UP(InsightNature.FACT),
    TIME_DOWN(InsightNature.FACT),
    BEST_HOURS(InsightNature.HYPOTHESIS),
    ESTIMATES_LOW(InsightNature.SUGGESTION),
    ESTIMATES_HIGH(InsightNature.SUGGESTION),
    INTERRUPTION_CAUSE(InsightNature.FACT),
    PLAN_TOO_FULL(InsightNature.SUGGESTION),
    ROUTINE_SLIPPING(InsightNature.FACT),
}

/**
 * One finding, with the numbers that explain it. [values] fill the sentence of its type, [subject] is a name
 * (a routine, a cause) when the sentence needs one, [sample] is how many observations it rests on.
 */
data class Insight(
    val type: InsightType,
    val confidence: Confidence,
    val values: List<Int>,
    val sample: Int,
    val subject: String? = null,
) {
    val nature: InsightNature get() = type.nature
}

/**
 * Simple, explainable rules (spec §10, C8): each one fires only above a minimum amount of data, so a quiet
 * week does not produce advice. Thresholds are deliberately conservative.
 */
object Insights {
    private const val MINUTE_MS = 60_000L
    private const val PERCENT = 100
    private const val TREND_MIN_MS = 60 * MINUTE_MS
    private const val TREND_MIN_CHANGE = 20
    private const val BEST_HOURS_MIN_SESSIONS = 5
    private const val BEST_HOURS_WINDOW = 2
    private const val BEST_HOURS_MIN_SHARE = 30
    private const val ESTIMATES_MIN_TASKS = 3
    private const val ESTIMATES_LOW_FROM = 125
    private const val ESTIMATES_HIGH_UNDER = 80
    private const val CAUSE_MIN_COUNT = 3
    private const val CAUSE_MIN_SHARE = 40
    private const val PLAN_MIN_DAYS = 3
    private const val PLAN_TOO_FULL_UNDER = 70
    private const val ROUTINE_MIN_RUNS = 4
    private const val ROUTINE_SLIPPING_UNDER = 50

    fun find(report: Report): List<Insight> =
        listOfNotNull(
            trend(report),
            bestHours(report.focus),
            estimates(report.plan),
            interruptionCause(report.focus),
            planTooFull(report.plan),
        ) + slippingRoutines(report.routines)

    private fun trend(report: Report): Insight? {
        val now = report.totals.trackedMs
        val before = report.previousTotals.trackedMs
        if (now < TREND_MIN_MS || before < TREND_MIN_MS) return null
        val change = ((now - before) * PERCENT / before).toInt()
        if (change in -TREND_MIN_CHANGE + 1 until TREND_MIN_CHANGE) return null
        val type = if (change > 0) InsightType.TIME_UP else InsightType.TIME_DOWN
        // Comparing two totals is a fact, not an estimate.
        return Insight(type, Confidence.HIGH, listOf(kotlin.math.abs(change)), report.totals.activeDays)
    }

    private fun bestHours(focus: FocusStats): Insight? {
        if (focus.sessions < BEST_HOURS_MIN_SESSIONS || focus.focusMs == 0L) return null
        val hours = focus.focusByHour
        val start =
            (0..hours.size - BEST_HOURS_WINDOW).maxByOrNull { h -> (0 until BEST_HOURS_WINDOW).sumOf { hours[h + it] } }
                ?: return null
        val windowMs = (0 until BEST_HOURS_WINDOW).sumOf { hours[start + it] }
        val share = (windowMs * PERCENT / focus.focusMs).toInt()
        if (share < BEST_HOURS_MIN_SHARE) return null
        return Insight(
            InsightType.BEST_HOURS,
            Confidence.fromSample(focus.sessions),
            listOf(start, start + BEST_HOURS_WINDOW, share),
            focus.sessions,
        )
    }

    private fun estimates(plan: PlanStats): Insight? {
        val median = plan.estimateMedianPercent ?: return null
        if (plan.estimatedTasks < ESTIMATES_MIN_TASKS) return null
        val confidence = Confidence.fromSample(plan.estimatedTasks)
        return when {
            median >= ESTIMATES_LOW_FROM -> {
                Insight(InsightType.ESTIMATES_LOW, confidence, listOf(median - PERCENT), plan.estimatedTasks)
            }

            median <= ESTIMATES_HIGH_UNDER -> {
                Insight(InsightType.ESTIMATES_HIGH, confidence, listOf(PERCENT - median), plan.estimatedTasks)
            }

            else -> {
                null
            }
        }
    }

    private fun interruptionCause(focus: FocusStats): Insight? {
        val total = focus.causes.sumOf { it.count }
        val top = focus.causes.firstOrNull() ?: return null
        if (total < CAUSE_MIN_COUNT) return null
        val share = top.count * PERCENT / total
        if (share < CAUSE_MIN_SHARE) return null
        return Insight(
            InsightType.INTERRUPTION_CAUSE,
            Confidence.HIGH,
            listOf(share, top.count, total),
            total,
            subject = top.cause.name,
        )
    }

    private fun planTooFull(plan: PlanStats): Insight? {
        val realism = plan.realismPercent ?: return null
        if (plan.plannedDays < PLAN_MIN_DAYS || realism >= PLAN_TOO_FULL_UNDER) return null
        return Insight(
            InsightType.PLAN_TOO_FULL,
            Confidence.fromSample(plan.plannedDays),
            listOf(realism, plan.plannedDays),
            plan.plannedDays,
        )
    }

    private fun slippingRoutines(routines: List<RoutineStats>): List<Insight> =
        routines
            .filter { it.runs >= ROUTINE_MIN_RUNS && it.completionPercent < ROUTINE_SLIPPING_UNDER }
            .map {
                Insight(
                    InsightType.ROUTINE_SLIPPING,
                    Confidence.HIGH,
                    listOf(it.completed, it.runs),
                    it.runs,
                    subject = it.title,
                )
            }
}
