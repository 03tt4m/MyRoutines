package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.task.DependencyBlocker
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.TimeLeft
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.PlannerPlacements
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerAutomation
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

private const val MILLIS_PER_MINUTE = 60_000L

/**
 * Tasks come straight from the shared schema (ADR 0002). Profiles and availability are device
 * settings for now; they will move to synced configuration with the sync engine.
 */
internal class SqlPlannerSource(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val dispatchers: AppDispatchers,
    private val tasks: TaskSync,
    private val blocker: DependencyBlocker,
) : PlannerSource,
    PlannerPlacements by SqlPlannerPlacements(database, settings, dispatchers, tasks) {
    override fun observeCandidates(): Flow<List<Candidate>> =
        combine(
            database.taskQueries
                .selectPlannable()
                .asFlow()
                .mapToList(dispatchers.io),
            blocker.observeBlocked(),
            database.placeQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io),
        ) { rows, blocked, places ->
            val titles = places.associate { it.id to it.title }
            rows.filterNot { it.id in blocked }.map {
                Candidate(
                    id = it.id,
                    title = it.title,
                    priority = it.priority.toInt(),
                    asap = it.asap != 0L,
                    dueDate = it.due_date?.let(LocalDate::parse),
                    hardDeadline = it.hard_deadline != 0L,
                    plannedDate = it.planned_date?.let(LocalDate::parse),
                    estimateMinutes = it.estimate_minutes?.toInt(),
                    tier = PlanTier.fromStorage(it.tier),
                    inProgress = it.state == "IN_PROGRESS",
                    context = WorkContext.fromStorage(it.context),
                    energy = Energy.fromStorage(it.energy),
                    startDate = it.start_date?.let(LocalDate::parse),
                    preferredDate = it.preferred_date?.let(LocalDate::parse),
                    estimateMinMinutes = it.estimate_min_minutes?.toInt(),
                    estimateMaxMinutes = it.estimate_max_minutes?.toInt(),
                    opportunistic = it.opportunistic != 0L,
                    earliestDate = it.earliest_date?.let(LocalDate::parse),
                    placeId = it.place_id,
                    placeTitle = it.place_id?.let(titles::get),
                    canAnticipate = it.can_anticipate != 0L,
                    unblocks = it.unblocks.toInt(),
                    timeLeft =
                        TimeLeft(
                            trackedMinutes = (it.tracked_ms / MILLIS_PER_MINUTE).toInt(),
                            writtenMinutes = it.remaining_minutes?.toInt(),
                            writtenAtTracked = it.remaining_baseline_minutes?.toInt(),
                        ),
                )
            }
        }

    override fun observeScheduled(): Flow<List<ScheduledTask>> = database.observeScheduledTasks(dispatchers)

    override fun observeProfile(day: LocalDate): Flow<DayProfile> =
        settings
            .observe(
                PlannerKeys.profile(day),
            ).map(DayProfile::fromStorage)

    override suspend fun setProfile(day: LocalDate, profile: DayProfile) =
        settings.put(
            PlannerKeys.profile(day),
            profile.name,
        )

    override fun observeSituation(day: LocalDate): Flow<DaySituation> =
        combine(
            settings.observe(PlannerKeys.energy(day)),
            settings.observe(contextsKey(day)),
            settings.observe(PlannerKeys.wake(day)),
            settings.observe(PlannerKeys.startPlace(day)),
        ) { energy, contexts, wake, place ->
            DaySituation(
                Energy.fromStorage(energy),
                WorkContext.decodeSet(contexts),
                wake?.toIntOrNull(),
                place?.takeIf { it.isNotEmpty() },
            )
        }

    /** An empty value clears the setting: the store has no removal. */
    override suspend fun setSituation(day: LocalDate, situation: DaySituation) {
        settings.put(PlannerKeys.energy(day), situation.energy?.name.orEmpty())
        settings.put(contextsKey(day), WorkContext.encodeSet(situation.contexts))
        settings.put(PlannerKeys.wake(day), situation.wakeMinute?.toString().orEmpty())
        settings.put(PlannerKeys.startPlace(day), situation.startPlaceId.orEmpty())
    }

    override fun observeAvailability(profile: DayProfile): Flow<Availability> =
        settings.observe(availabilityKey(profile)).map { Availability.decode(it) ?: profile.defaults }

    override suspend fun setAvailability(profile: DayProfile, availability: Availability) =
        settings.put(availabilityKey(profile), availability.encode())

    override fun observeRoutineVariants(day: LocalDate): Flow<Map<String, RoutineVariant>> =
        settings.observe(routineVariantsKey(day)).map(::decodeRoutineVariants)

    override suspend fun setRoutineVariant(day: LocalDate, routineId: String, variant: RoutineVariant?) {
        val current = decodeRoutineVariants(settings.observe(routineVariantsKey(day)).first()).toMutableMap()
        if (variant == null) current.remove(routineId) else current[routineId] = variant
        settings.put(routineVariantsKey(day), encodeRoutineVariants(current))
    }

    override suspend fun reschedule(moves: Map<String, LocalDate>): Outcome<Unit> =
        database.write(dispatchers) { moves.forEach { (id, day) -> tasks.reschedule(id, day.toString()) } }

    override fun observeWeights(): Flow<ScoreWeights> =
        settings.observe(weightsKey).map { ScoreWeights.decode(it) ?: ScoreWeights() }

    override suspend fun setWeights(weights: ScoreWeights) = settings.put(weightsKey, weights.encode())

    override fun observeAutomation(): Flow<PlannerAutomation> =
        combine(settings.observe(automationKey), observeProposeEveryMorning(), PlannerAutomation::of)

    override suspend fun setAutomation(level: PlannerAutomation) {
        settings.put(automationKey, level.name)
        setProposeEveryMorning(level != PlannerAutomation.MANUAL)
    }

    override fun observeProposeEveryMorning(): Flow<Boolean> =
        settings.observe(proposeEveryMorningKey).map { it == "true" }

    override suspend fun setProposeEveryMorning(enabled: Boolean) =
        settings.put(proposeEveryMorningKey, enabled.toString())

    override fun observeLastProposeDate(): Flow<LocalDate?> =
        // Empty after a reset; an unreadable value counts as never proposed.
        settings.observe(lastProposeDateKey).map { stored ->
            stored?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        }

    override suspend fun setLastProposeDate(date: LocalDate?) =
        settings.put(lastProposeDateKey, date?.toString().orEmpty())

    private val automationKey = "planner.automation"
    private val proposeEveryMorningKey = "planner.propose_every_morning"
    private val lastProposeDateKey = "planner.last_propose_date"

    private fun contextsKey(day: LocalDate) = PlannerKeys.contexts(day)

    private fun availabilityKey(profile: DayProfile) = "planner.availability.${profile.name}"

    private fun routineVariantsKey(day: LocalDate) = "planner.routine_variants.$day"

    private val weightsKey = "planner.weights"

    private fun encodeRoutineVariants(map: Map<String, RoutineVariant>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value.name}" }

    private fun decodeRoutineVariants(raw: String?): Map<String, RoutineVariant> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw
            .split(',')
            .mapNotNull { entry ->
                val parts = entry.split('=', limit = 2)
                val id = parts.getOrNull(0)?.trim().orEmpty()
                val variantName = parts.getOrNull(1)?.trim()
                val variant = RoutineVariant.entries.firstOrNull { it.name == variantName }
                if (id.isNotEmpty() && variant != null) id to variant else null
            }.toMap()
    }
}
