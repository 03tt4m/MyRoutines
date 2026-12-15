package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerAutomation
import it.matteopinna.myroutines.feature.calendar.domain.planner.ReservedTime
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.domain.planner.WaitingTask
import it.matteopinna.myroutines.feature.calendar.domain.review.LoggedActivity
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewTask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Which part of a series a change applies to. */
enum class EditScope {
    THIS,
    FOLLOWING,
    ALL,
}

interface EventRepository {
    /** Events and series that may have an occurrence from [from] to [to]. */
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<CalendarEvent>>

    fun observe(id: String): Flow<CalendarEvent?>

    /** Creates the event when its id is blank, otherwise replaces it. Returns the id. */
    suspend fun save(event: CalendarEvent): Outcome<String>

    /**
     * Applies [edited] to the occurrence of [seriesId] that starts on [occurrence]. THIS detaches it as a
     * single event, FOLLOWING splits the series, ALL changes the whole series. Returns the id now holding it.
     */
    suspend fun saveOccurrence(
        seriesId: String,
        occurrence: LocalDate,
        edited: CalendarEvent,
        scope: EditScope,
    ): Outcome<String>

    /** Without [occurrence] the whole event goes. Deleted events can come back with [restore]. */
    suspend fun delete(id: String, occurrence: LocalDate? = null, scope: EditScope = EditScope.ALL): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>

    /**
     * Replaces the Planner's blocks of [day] that start at [fromMinute] or later with [blocks], in one
     * transaction. Earlier blocks stay: what is past is history.
     */
    suspend fun replacePlannerBlocks(day: LocalDate, fromMinute: Int, blocks: List<CalendarEvent>): Outcome<Unit>

    /**
     * Records the goal block [id] on [occurrence] as done in the Activity Ledger, for its goal (step 9d).
     * Logging the same occurrence again does nothing.
     */
    suspend fun logGoalBlock(id: String, occurrence: LocalDate): Outcome<Unit>
}

/** A deliberately imported Google occurrence, updated from its source on this device. */
interface GoogleEventImportRepository {
    fun observeTracked(reference: ProjectCalendarEventReference): Flow<Boolean>

    /** Creates the internal event and its device-local source link in one transaction. */
    suspend fun importAndTrack(event: CalendarEvent, reference: ProjectCalendarEventReference): Outcome<String>
}

/** Everything else the calendar shows: tasks with dates, routines on their days, actual activity. */
interface CalendarFeed {
    fun observe(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<CalendarItem>>
}

data class TaskTarget(
    val id: String,
    val title: String,
)

/** Open tasks a block can reserve time for. */
interface TaskTargets {
    fun observeOpen(): Flow<List<TaskTarget>>
}

/** What the user fixes by hand from the Planner: kept-free times and the time of a task. */
interface PlannerPlacements {
    fun observeBlockedHours(day: LocalDate): Flow<List<IntRange>> = flowOf(emptyList())

    /** The names the user gave to some of the kept-free times of [day]. */
    fun observeBlockedNames(day: LocalDate): Flow<Map<IntRange, String>> = flowOf(emptyMap())

    /** The kept-free times of [day] with their names and places. */
    fun observeReserved(day: LocalDate): Flow<List<ReservedTime>> = flowOf(emptyList())

    /** [locations] null keeps the places already given to the ranges that are left. */
    suspend fun setBlockedHours(
        day: LocalDate,
        ranges: List<IntRange>,
        scope: BlockedScope,
        names: Map<IntRange, String> = emptyMap(),
        locations: Map<IntRange, String>? = null,
    ) = Unit

    /** The day and time the user chose; a null day takes the task out of the schedule (ADR 0046). */
    suspend fun planAt(taskId: String, day: LocalDate?, minute: Int?): Outcome<Unit> = Outcome.Success(Unit)

    fun observeWaiting(): Flow<List<WaitingTask>> = flowOf(emptyList())
}

/** What the Planner needs besides the calendar: tasks it may schedule, the day's profile, availability. */
interface PlannerSource :
    PlannerPlacements,
    PlannerHoursSource,
    PlannerOrder {
    fun observeCandidates(): Flow<List<Candidate>>

    /** Open tasks with a day chosen by the user. */
    fun observeScheduled(): Flow<List<ScheduledTask>> = flowOf(emptyList())

    fun observeProfile(day: LocalDate): Flow<DayProfile>

    suspend fun setProfile(day: LocalDate, profile: DayProfile)

    /** Energy and places the user gave for [day]; empty when they gave none. */
    fun observeSituation(day: LocalDate): Flow<DaySituation>

    suspend fun setSituation(day: LocalDate, situation: DaySituation)

    fun observeAvailability(profile: DayProfile): Flow<Availability>

    suspend fun setAvailability(profile: DayProfile, availability: Availability)

    /** Per-day routine variant choices made in the Planner (device-local, like profile/situation). */
    fun observeRoutineVariants(day: LocalDate): Flow<Map<String, RoutineVariant>>

    suspend fun setRoutineVariant(day: LocalDate, routineId: String, variant: RoutineVariant?)

    /** Moves each task to its day: planned then and, unless the deadline is hard, due then. */
    suspend fun reschedule(moves: Map<String, LocalDate>): Outcome<Unit>

    /** Score weights for the Planner (device-local, like availability). */
    fun observeWeights(): Flow<ScoreWeights>

    suspend fun setWeights(weights: ScoreWeights)

    /** B3 part 1: whether to propose a plan every morning (device-local). */
    fun observeAutomation(): Flow<PlannerAutomation> =
        observeProposeEveryMorning().map { PlannerAutomation.of(null, it) }

    suspend fun setAutomation(level: PlannerAutomation) = setProposeEveryMorning(level != PlannerAutomation.MANUAL)

    fun observeProposeEveryMorning(): Flow<Boolean>

    suspend fun setProposeEveryMorning(enabled: Boolean)

    /** B3 part 1: last date a morning proposal was shown (device-local). */
    fun observeLastProposeDate(): Flow<LocalDate?>

    suspend fun setLastProposeDate(date: LocalDate?)
}

/** Daily review and weekly planning: what happened, the saved reviews, and moving tasks between days. */
interface ReviewRepository {
    fun observe(kind: ReviewKind, periodStart: LocalDate): Flow<PlanReview?>

    suspend fun save(review: PlanReview): Outcome<Unit>

    fun observeTasks(day: LocalDate, zone: TimeZone): Flow<List<ReviewTask>>

    fun observeActivity(day: LocalDate, zone: TimeZone): Flow<List<LoggedActivity>>

    /** Minutes of the Planner's blocks on [day]. */
    fun observePlannedMinutes(day: LocalDate): Flow<Int>

    /** Sets the planned day of each task (null clears it), in one transaction. */
    suspend fun setPlannedDates(changes: Map<String, LocalDate?>): Outcome<Unit>

    /** "Salta" in the evening review: closes the tasks as skipped; returns the state each had, to put it back. */
    suspend fun skipTasks(ids: List<String>): Outcome<Map<String, String>>

    /** Puts tasks back in the state [skipTasks] returned. */
    suspend fun restoreStates(states: Map<String, String>): Outcome<Unit>
}
