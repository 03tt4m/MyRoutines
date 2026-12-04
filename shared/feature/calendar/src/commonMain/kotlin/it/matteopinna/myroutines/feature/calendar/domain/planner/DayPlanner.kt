package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.core.work.expectedMinutes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlin.math.roundToInt

/** Spec §7 tiers, as stored on tasks. */
enum class PlanTier {
    ESSENTIAL,
    TARGET,
    OPTIONAL,
    ;

    companion object {
        fun fromStorage(value: String): PlanTier = entries.firstOrNull { it.name == value } ?: TARGET
    }
}

/** Daily profiles (spec §7): each has its own availability. */
enum class DayProfile(
    val defaults: Availability,
) {
    NORMAL(Availability(LocalTime(8, 30), LocalTime(19, 0), capacityPercent = 70, bufferMinutes = 10)),
    STUDY(Availability(LocalTime(8, 30), LocalTime(20, 0), capacityPercent = 80, bufferMinutes = 10)),
    WORKOUT(Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 60, bufferMinutes = 15)),
    FREE(Availability(LocalTime(10, 0), LocalTime(18, 0), capacityPercent = 30, bufferMinutes = 10)),
    RECOVERY(Availability(LocalTime(10, 0), LocalTime(17, 0), capacityPercent = 25, bufferMinutes = 15)),
    LOW_TIME(Availability(LocalTime(9, 0), LocalTime(13, 0), capacityPercent = 60, bufferMinutes = 10)),
    TRAVEL(Availability(LocalTime(9, 0), LocalTime(18, 0), capacityPercent = 40, bufferMinutes = 20)),
    ;

    companion object {
        fun fromStorage(value: String?): DayProfile = entries.firstOrNull { it.name == value } ?: NORMAL
    }
}

/**
 * When the user is available and how full the Planner may make the day. Capacity is the share of free
 * time that may be planned: the rest stays free on purpose (spec §7 "do not schedule every minute").
 */
data class Availability(
    val start: LocalTime,
    val end: LocalTime,
    val capacityPercent: Int,
    val bufferMinutes: Int,
    val defaultTaskMinutes: Int = 30,
) {
    fun isValid(): Boolean =
        end > start && capacityPercent in 5..100 && bufferMinutes in 0..60 && defaultTaskMinutes in 5..480

    fun encode(): String =
        listOf(
            start.minuteOfDay(),
            end.minuteOfDay(),
            capacityPercent,
            bufferMinutes,
            defaultTaskMinutes,
        ).joinToString(",")

    companion object {
        fun decode(value: String?): Availability? {
            val parts = value?.split(',')?.mapNotNull { it.toIntOrNull() } ?: return null
            if (parts.size != 5) return null
            return Availability(
                parts[0].toTime(),
                parts[1].toTime(),
                parts[2],
                parts[3],
                parts[4],
            ).takeIf { it.isValid() }
        }
    }
}

/** A task the Planner may put in the day. */
data class Candidate(
    val id: String,
    val title: String,
    val priority: Int,
    val asap: Boolean,
    val dueDate: LocalDate?,
    val hardDeadline: Boolean,
    val plannedDate: LocalDate?,
    val estimateMinutes: Int?,
    val tier: PlanTier,
    val inProgress: Boolean,
    /** The most urgent goal at risk or off track that this task helps, if any. */
    val goal: GoalPush? = null,
    /** Where the task can be done and the energy it takes (spec §3 Context/energy), when set. */
    val context: WorkContext? = null,
    val energy: Energy? = null,
    /** Schedule and effort (ADR 0019). */
    val startDate: LocalDate? = null,
    val preferredDate: LocalDate? = null,
    val estimateMinMinutes: Int? = null,
    val estimateMaxMinutes: Int? = null,
    val opportunistic: Boolean = false,
) {
    /** How long a block for it should be; null when nothing was estimated. */
    val plannedLength: Int? get() = expectedMinutes(estimateMinutes, estimateMinMinutes, estimateMaxMinutes)

    fun hasStartedBy(day: LocalDate): Boolean = startDate == null || startDate <= day

    /** Only for the time left over: an essential task is never put behind the others. */
    val fillsLeftoverOnly: Boolean get() = opportunistic && tier != PlanTier.ESSENTIAL

    /** A block of time for [goal] itself, not a task (step 9d). */
    val forGoal: Boolean get() = goal != null && id == goalCandidateId(goal.goalId)

    companion object {
        fun goalCandidateId(goalId: String): String = "goal:$goalId"

        /** A block for a goal that needs time and has no open task to plan; the default length applies. */
        fun forGoal(goal: GoalPush): Candidate =
            Candidate(
                id = goalCandidateId(goal.goalId),
                title = goal.title,
                priority = 0,
                asap = false,
                dueDate = null,
                hardDeadline = false,
                plannedDate = null,
                estimateMinutes = null,
                tier = PlanTier.TARGET,
                inProgress = false,
                goal = goal,
            )
    }
}

/** Why a task scores what it scores: every point has a reason the user can read. */
enum class Reason {
    OVERDUE,
    DUE_TODAY,
    HARD_DEADLINE,
    DUE_SOON,
    DUE_THIS_WEEK,
    PLANNED_TODAY,
    PLANNED_EARLIER,
    PREFERRED_TODAY,
    ASAP,
    PRIORITY,
    IN_PROGRESS,
    ESSENTIAL,
    OPTIONAL,
    GOAL_OFF_TRACK,
    GOAL_AT_RISK,
    CONTEXT_HERE,
    CONTEXT_ELSEWHERE,
    ENERGY_FITS,
    ENERGY_TOO_HIGH,
}

/**
 * How the user is on a day and where they can be (spec §7 inputs: energy, context). Both are optional:
 * an empty situation changes no score, so the Planner only uses what the user told it (spec §3).
 */
data class DaySituation(
    val energy: Energy? = null,
    val contexts: Set<WorkContext> = emptySet(),
) {
    val isSet: Boolean get() = energy != null || contexts.isNotEmpty()

    companion object {
        val NONE = DaySituation()
    }
}

data class Factor(
    val reason: Reason,
    val points: Int,
    /** What the reason refers to, such as the goal's title. */
    val detail: String? = null,
)

data class Scored(
    val candidate: Candidate,
    val factors: List<Factor>,
) {
    val score: Int get() = factors.sumOf { it.points }

    /** Things that belong to this day: they count in the overload if they do not fit. */
    val wantedToday: Boolean
        get() =
            candidate.tier == PlanTier.ESSENTIAL ||
                candidate.asap ||
                factors.any { it.reason in TODAY_REASONS }

    private companion object {
        val TODAY_REASONS = setOf(Reason.OVERDUE, Reason.DUE_TODAY, Reason.PLANNED_TODAY, Reason.PLANNED_EARLIER)
    }
}

/**
 * How much each group of factors weighs in the Planner score (percent, 100 = neutral). The groups
 * are the ones the user can tune in Impostazioni > Planner: deadlines, priority, goals, and fit
 * (context and energy). With the default every factor keeps its base points.
 */
data class ScoreWeights(
    val deadlines: Int = 100,
    val priority: Int = 100,
    val goals: Int = 100,
    val fit: Int = 100,
) {
    fun encode(): String =
        listOf(deadlines, priority, goals, fit).joinToString(",")

    companion object {
        fun decode(value: String?): ScoreWeights? {
            val parts = value?.split(',')?.mapNotNull { it.toIntOrNull() } ?: return null
            if (parts.size != 4) return null
            return ScoreWeights(parts[0], parts[1], parts[2], parts[3])
        }
    }
}

/** Predefined scoring styles; [CUSTOM] means the user moved a slider away from a preset. */
enum class PlannerStyle(
    val weights: ScoreWeights,
) {
    BALANCED(ScoreWeights()),
    DEADLINE_FIRST(ScoreWeights(deadlines = 150, priority = 100, goals = 60, fit = 100)),
    GOALS_FIRST(ScoreWeights(deadlines = 80, priority = 100, goals = 200, fit = 100)),
    CUSTOM(ScoreWeights()),
    ;

    companion object {
        fun fromWeights(weights: ScoreWeights): PlannerStyle =
            when {
                weights == BALANCED.weights -> BALANCED
                weights == DEADLINE_FIRST.weights -> DEADLINE_FIRST
                weights == GOALS_FIRST.weights -> GOALS_FIRST
                else -> CUSTOM
            }
    }
}

/** Planner score (spec §7): separate from the manual priority, which is only one of its factors. */
object PlannerScoring {
    fun score(
        candidate: Candidate,
        day: LocalDate,
        situation: DaySituation = DaySituation.NONE,
        weights: ScoreWeights = ScoreWeights(),
    ): Scored {
        val factors = mutableListOf<Factor>()
        // Deadlines group.
        candidate.dueDate?.let { due ->
            val days = day.daysUntil(due)
            when {
                days < 0 -> factors += weightedFactor(Reason.OVERDUE, minOf(100, 60 + 5 * -days), weights.deadlines)
                days == 0 -> factors += weightedFactor(Reason.DUE_TODAY, 50, weights.deadlines)
                days <= 3 -> factors += weightedFactor(Reason.DUE_SOON, 30 - 5 * (days - 1), weights.deadlines)
                days <= 7 -> factors += weightedFactor(Reason.DUE_THIS_WEEK, 10, weights.deadlines)
            }
            if (candidate.hardDeadline && days <= 3) {
                factors += weightedFactor(Reason.HARD_DEADLINE, 20, weights.deadlines)
            }
        }
        candidate.plannedDate?.let { planned ->
            when {
                planned == day -> factors += weightedFactor(Reason.PLANNED_TODAY, 35, weights.deadlines)
                planned < day -> factors += weightedFactor(Reason.PLANNED_EARLIER, 25, weights.deadlines)
            }
        }
        if (candidate.preferredDate == day) {
            factors += weightedFactor(Reason.PREFERRED_TODAY, 15, weights.deadlines)
        }
        // Priority group.
        if (candidate.asap) factors += weightedFactor(Reason.ASAP, 30, weights.priority)
        if (candidate.priority > 0) {
            factors += weightedFactor(Reason.PRIORITY, candidate.priority * 10, weights.priority)
        }
        if (candidate.inProgress) factors += weightedFactor(Reason.IN_PROGRESS, 10, weights.priority)
        // Goals group.
        candidate.goal?.let { goal ->
            factors +=
                if (goal.offTrack) {
                    weightedFactor(Reason.GOAL_OFF_TRACK, 25, weights.goals, goal.title)
                } else {
                    weightedFactor(Reason.GOAL_AT_RISK, 15, weights.goals, goal.title)
                }
        }
        when (candidate.tier) {
            PlanTier.ESSENTIAL -> factors += weightedFactor(Reason.ESSENTIAL, 40, weights.priority)
            PlanTier.OPTIONAL -> factors += weightedFactor(Reason.OPTIONAL, -20, weights.priority)
            PlanTier.TARGET -> Unit
        }
        // Fit group (context and energy).
        factors += fit(candidate, situation, weights.fit)
        return Scored(candidate, factors)
    }

    /** A factor whose base points are scaled by [weightPercent] and rounded to the nearest integer. */
    private fun weightedFactor(reason: Reason, basePoints: Int, weightPercent: Int, detail: String? = null): Factor {
        val weighted = (basePoints * weightPercent / 100.0).roundToInt()
        return Factor(reason, weighted, detail)
    }

    /**
     * Context and energy (spec §7 scoring): a task for where the user is today goes up, one for somewhere
     * else goes down but stays visible; a task that takes more energy than the user has goes down by step,
     * one that takes the same goes up a little. A lighter task on a strong day is neither.
     */
    private fun fit(candidate: Candidate, situation: DaySituation, fitWeight: Int): List<Factor> =
        buildList {
            val context = candidate.context
            if (context != null && situation.contexts.isNotEmpty()) {
                add(
                    if (context in situation.contexts) {
                        weightedFactor(Reason.CONTEXT_HERE, CONTEXT_HERE_POINTS, fitWeight)
                    } else {
                        weightedFactor(Reason.CONTEXT_ELSEWHERE, CONTEXT_ELSEWHERE_POINTS, fitWeight)
                    },
                )
            }
            val needed = candidate.energy
            val available = situation.energy
            if (needed != null && available != null) {
                val gap = needed.ordinal - available.ordinal
                when {
                    gap == 0 -> add(weightedFactor(Reason.ENERGY_FITS, ENERGY_FITS_POINTS, fitWeight))
                    gap > 0 -> add(weightedFactor(Reason.ENERGY_TOO_HIGH, ENERGY_STEP_POINTS * gap, fitWeight))
                }
            }
        }

    private const val CONTEXT_HERE_POINTS = 10
    private const val CONTEXT_ELSEWHERE_POINTS = -30
    private const val ENERGY_FITS_POINTS = 10
    private const val ENERGY_STEP_POINTS = -15
}

/** A block of the proposed plan. Times are minutes after midnight. */
data class ProposedBlock(
    val scored: Scored,
    val startMinute: Int,
    val endMinute: Int,
)

data class DayPlan(
    val blocks: List<ProposedBlock>,
    /** Candidates left out, best first. */
    val left: List<Scored>,
    val freeMinutes: Int,
    val capacityMinutes: Int,
    val defaultMinutes: Int,
) {
    val plannedMinutes: Int get() = blocks.sumOf { it.endMinute - it.startMinute }

    /** Minutes missing to fit what belongs to today (spec §7 overload). */
    val deficitMinutes: Int get() =
        left.filter { it.wantedToday }.sumOf { it.candidate.plannedLength ?: defaultMinutes }

    val essentialLeft: List<Scored> get() = left.filter { it.candidate.tier == PlanTier.ESSENTIAL }
}

/**
 * Builds a realistic day: free time is the availability window minus commitments and their buffers;
 * only [Availability.capacityPercent] of it gets planned. Essential tasks go first and may use the
 * reserve, optional ones go last and are the first to stay out, and opportunistic ones only take what is
 * left after those. Each task goes in the earliest slot where it fits whole, with a buffer after it.
 */
object DayPlanner {
    fun plan(
        availability: Availability,
        fromMinute: Int,
        busy: List<IntRange>,
        candidates: List<Scored>,
    ): DayPlan {
        val buffer = availability.bufferMinutes
        val start = maxOf(availability.start.minuteOfDay(), fromMinute)
        val end = availability.end.minuteOfDay()
        val slots = freeSlots(start, end, busy.map { (it.first - buffer)..(it.last + buffer) })
        val free = slots.sumOf { it.last - it.first }
        val capacity = free * availability.capacityPercent / 100
        val ordered =
            candidates.sortedWith(
                compareBy<Scored>(
                    { it.candidate.fillsLeftoverOnly },
                    { it.candidate.tier.ordinal },
                    { -it.score },
                    { it.candidate.title },
                ),
            )
        val blocks = mutableListOf<ProposedBlock>()
        val left = mutableListOf<Scored>()
        var used = 0
        ordered.forEach { scored ->
            val length = scored.candidate.plannedLength ?: availability.defaultTaskMinutes
            val essential = scored.candidate.tier == PlanTier.ESSENTIAL
            val index = slots.indexOfFirst { it.last - it.first >= length }
            if (index < 0 || (!essential && used + length > capacity)) {
                left += scored
                return@forEach
            }
            val slot = slots[index]
            blocks += ProposedBlock(scored, slot.first, slot.first + length)
            used += length
            val rest = slot.first + length + buffer
            if (rest < slot.last) slots[index] = rest..slot.last else slots.removeAt(index)
        }
        return DayPlan(
            blocks.sortedBy {
                it.startMinute
            },
            left.sortedByDescending { it.score },
            free,
            capacity,
            availability.defaultTaskMinutes,
        )
    }

    /** [start]..[end] minus the busy ranges, as a mutable list of free ranges. */
    internal fun freeSlots(start: Int, end: Int, busy: List<IntRange>): MutableList<IntRange> {
        val slots = mutableListOf<IntRange>()
        var cursor = start
        busy.sortedBy { it.first }.forEach { range ->
            if (range.first > cursor) slots += cursor..minOf(range.first, end)
            cursor = maxOf(cursor, range.last)
        }
        if (cursor < end) slots += cursor..end
        return slots.filterTo(mutableListOf()) { it.last > it.first }
    }
}

internal fun LocalTime.minuteOfDay(): Int = hour * 60 + minute

internal fun Int.toTime(): LocalTime = LocalTime((this / 60).coerceIn(0, 23), this % 60)
