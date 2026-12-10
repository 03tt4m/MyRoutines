package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.goals.GoalPush
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.TimeLeft
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.core.work.expectedMinutes
import it.matteopinna.myroutines.feature.calendar.domain.HardDeadline
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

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
        end > start && capacityPercent in MIN_CAPACITY..MAX_CAPACITY && bufferMinutes in 0..MAX_BUFFER &&
            defaultTaskMinutes in MIN_TASK_MINUTES..MAX_TASK_MINUTES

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
            if (parts.size != AVAILABILITY_PARTS) return null
            return Availability(
                parts[0].toTime(),
                parts[1].toTime(),
                parts[2],
                parts[BUFFER_PART],
                parts[TASK_PART],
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
    /** Not before this day, and the time already spent or left (ADR 0022). */
    val earliestDate: LocalDate? = null,
    val timeLeft: TimeLeft = TimeLeft(),
    val placeId: String? = null,
    /** The name of [placeId], which is how events say where they are. */
    val placeTitle: String? = null,
    /** May be shown before its planned day, apart from the plan. */
    val canAnticipate: Boolean = false,
    /** How many open tasks cannot start until this one is done. */
    val unblocks: Int = 0,
    /** The time of [dueDate], when the user gave one. */
    val dueMinute: Int? = null,
    /** The address of [placeId], which is what Google events say. */
    val placeAddress: String = "",
    /** Places a short trip from [placeId]. */
    val nearbyPlaces: List<PlaceSpot> = emptyList(),
) {
    /** Where the task can be done from, its own place first. */
    val spots: List<PlaceSpot>
        get() = listOfNotNull(placeTitle?.let { PlaceSpot(it, placeAddress) }) + nearbyPlaces

    val deadline: HardDeadline? get() = dueDate?.takeIf { hardDeadline }?.let { HardDeadline(it, dueMinute) }

    /** How long a block for it should be: what is left of the estimate; null when nothing was estimated. */
    val plannedLength: Int?
        get() = timeLeft.planned(expectedMinutes(estimateMinutes, estimateMinMinutes, estimateMaxMinutes))

    fun hasStartedBy(day: LocalDate): Boolean =
        (startDate == null || startDate <= day) && (earliestDate == null || earliestDate <= day)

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
    UNBLOCKS,
}
