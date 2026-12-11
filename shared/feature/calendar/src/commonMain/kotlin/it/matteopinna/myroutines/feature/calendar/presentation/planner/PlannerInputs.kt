package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.goals.GoalSignals
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.EventDays
import it.matteopinna.myroutines.feature.calendar.domain.EventOrigin
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.observeAvailabilityOn
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerContextFactory
import it.matteopinna.myroutines.feature.calendar.domain.planner.Replanner
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val TICK_MS = 30_000L

internal data class PlannerDayData(
    val events: List<CalendarEvent>,
    val others: List<CalendarItem>,
    val profile: DayProfile,
    val availability: Availability,
    val situation: DaySituation,
    /** Busy minutes of each of the next [Replanner.DAYS_AHEAD] days, for the replanning proposal. */
    val upcomingBusy: Map<LocalDate, List<IntRange>>,
    val routines: List<RoutinePlanCandidate>,
    val routineVariants: Map<String, RoutineVariant>,
    val blocked: List<IntRange> = emptyList(),
    val rest: Rest? = null,
    /** True once the user said from when to when to plan this day. */
    val hoursChosen: Boolean = false,
    val blockedNames: Map<IntRange, String> = emptyMap(),
    /** Tasks the stored proposal of another day, today or later, already holds. */
    val placedElsewhere: Set<String> = emptySet(),
    /** Open tasks with a day, for the times the user fixed past a hard deadline. */
    val scheduled: List<ScheduledTask> = emptyList(),
    val trips: PlannerTrips = PlannerTrips(),
)

private data class SetupData(
    val profile: DayProfile,
    val availability: Availability,
    val situation: DaySituation,
    val routines: List<RoutinePlanCandidate>,
    val routineVariants: Map<String, RoutineVariant>,
)

/** What the Planner reads: the clock, the selected day with its surroundings and the candidates to place. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class PlannerInputs(
    private val events: EventRepository,
    private val feed: CalendarFeed,
    private val google: GoogleEventRepository,
    private val source: PlannerSource,
    private val clock: Clock,
    private val zones: ZoneProvider,
    goals: GoalSignals,
    private val routines: RoutineSignals,
    private val places: PlaceRepository? = null,
) {
    private val zone: TimeZone get() = zones.current()

    val now: Flow<LocalDateTime> =
        flow {
            while (true) {
                emit(clock.now().toLocalDateTime(zone))
                delay(TICK_MS)
            }
        }.distinctUntilChanged { old, new ->
            old.hour == new.hour &&
                old.minute / ROUND_MINUTES == new.minute / ROUND_MINUTES
        }

    fun dayData(day: Flow<LocalDate>): Flow<PlannerDayData> =
        day.flatMapLatest { selected ->
            val profileAndAvailability =
                combine(source.observeProfile(selected), source.observeAvailabilityOn(selected), ::Pair)
            val setup =
                combine(
                    profileAndAvailability,
                    source.observeSituation(selected),
                    EventDays.observe(events, google, selected, selected, zone),
                ) { profileAvail, situation, eventDays ->
                    Triple(profileAvail, situation, eventDays)
                }.flatMapLatest { (profileAvail, situation, eventDays) ->
                    val context =
                        PlannerContextFactory.build(
                            now = clock.now().toLocalDateTime(zone).time,
                            today = selected,
                            profile = profileAvail.first.name,
                            energy = situation.energy,
                            places = situation.contexts.map { it.name }.toSet(),
                            calendarDays = eventDays,
                        )
                    combine(
                        routines.observePlannedOn(selected, context),
                        source.observeRoutineVariants(selected),
                    ) { plannedRoutines, chosenVariants ->
                        SetupData(profileAvail.first, profileAvail.second, situation, plannedRoutines, chosenVariants)
                    }
                }
            val from = selected.plus(1, DateTimeUnit.DAY)
            val to = selected.plus(Replanner.DAYS_AHEAD, DateTimeUnit.DAY)
            val upcoming =
                combine(events.observeBetween(from, to), feed.observe(from, to, zone)) { list, others ->
                    (1..Replanner.DAYS_AHEAD).associate { offset ->
                        val day = selected.plus(offset, DateTimeUnit.DAY)
                        day to busyOn(day, list.flatMap { it.toItems(day, day, zone) } + others)
                    }
                }
            val today = clock.now().toLocalDateTime(zone).date
            val elsewhere =
                events.observeBetween(today, maxOf(today, to)).map { list ->
                    list
                        .filter {
                            it.origin == EventOrigin.PLANNER && it.startDate != selected && it.startDate >= today
                        }.mapNotNullTo(mutableSetOf()) { it.taskId }
                }
            val limits =
                combine(source.observeBlockedHours(selected), source.observeBlockedNames(selected), elsewhere) {
                    hours,
                    names,
                    placed,
                    ->
                    Triple(hours, names, placed)
                }
            val base =
                combine(
                    events.observeBetween(selected, selected),
                    feed.observe(selected, selected, zone),
                    setup,
                    upcoming,
                ) { list, others, daySetup, busy ->
                    PlannerDayData(
                        events = list,
                        others = others,
                        profile = daySetup.profile,
                        availability = daySetup.availability,
                        situation = daySetup.situation,
                        upcomingBusy = busy,
                        routines = daySetup.routines,
                        routineVariants = daySetup.routineVariants,
                    )
                }
            val full =
                combine(base, limits, source.observeScheduled()) { data, (blocked, names, placed), scheduled ->
                    data.copy(blocked = blocked, blockedNames = names, placedElsewhere = placed, scheduled = scheduled)
                }
            full.withHours(selected).withTrips()
        }

    private fun Flow<PlannerDayData>.withTrips(): Flow<PlannerDayData> {
        val repository = places ?: return this
        return combine(this, repository.observeAllPlaces(), repository.observeMovements()) { data, all, movements ->
            data.copy(trips = PlannerTrips(all, movements))
        }
    }

    private fun Flow<PlannerDayData>.withHours(day: LocalDate): Flow<PlannerDayData> =
        combine(this, source.observeDayHours(day), source.observeRest()) { data, own, rest ->
            data.copy(
                hoursChosen = own != null,
                rest = rest,
                // Nothing is proposed for the next days while resting either.
                upcomingBusy = data.upcomingBusy.mapValues { it.value + rest?.ranges().orEmpty() },
            )
        }

    val candidates: Flow<List<Candidate>> =
        combine(
            source.observeCandidates(),
            goals.observeTaskPushes(),
            goals.observeGoalsNeedingTime(),
        ) { list, pushes, needingTime ->
            list.map { candidate -> pushes[candidate.id]?.let { candidate.copy(goal = it) } ?: candidate } +
                needingTime.map(Candidate::forGoal)
        }
}
