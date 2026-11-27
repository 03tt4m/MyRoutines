package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * Tasks come straight from the shared schema (ADR 0002). Profiles and availability are device
 * settings for now; they will move to synced configuration with the sync engine.
 */
internal class SqlPlannerSource(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val dispatchers: AppDispatchers,
    private val tasks: TaskSync,
) : PlannerSource {
    override fun observeCandidates(): Flow<List<Candidate>> =
        database.taskQueries
            .selectPlannable()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map {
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
                    )
                }
            }

    override fun observeProfile(day: LocalDate): Flow<DayProfile> =
        settings
            .observe(
                profileKey(day),
            ).map(DayProfile::fromStorage)

    override suspend fun setProfile(day: LocalDate, profile: DayProfile) = settings.put(profileKey(day), profile.name)

    override fun observeSituation(day: LocalDate): Flow<DaySituation> =
        combine(settings.observe(energyKey(day)), settings.observe(contextsKey(day))) { energy, contexts ->
            DaySituation(Energy.fromStorage(energy), WorkContext.decodeSet(contexts))
        }

    /** An empty value clears the setting: the store has no removal. */
    override suspend fun setSituation(day: LocalDate, situation: DaySituation) {
        settings.put(energyKey(day), situation.energy?.name.orEmpty())
        settings.put(contextsKey(day), WorkContext.encodeSet(situation.contexts))
    }

    override fun observeAvailability(profile: DayProfile): Flow<Availability> =
        settings.observe(availabilityKey(profile)).map { Availability.decode(it) ?: profile.defaults }

    override suspend fun setAvailability(profile: DayProfile, availability: Availability) =
        settings.put(availabilityKey(profile), availability.encode())

    override suspend fun reschedule(moves: Map<String, LocalDate>): Outcome<Unit> =
        database.write(dispatchers) { moves.forEach { (id, day) -> tasks.reschedule(id, day.toString()) } }

    private fun profileKey(day: LocalDate) = "planner.profile.$day"

    private fun energyKey(day: LocalDate) = "planner.energy.$day"

    private fun contextsKey(day: LocalDate) = "planner.contexts.$day"

    private fun availabilityKey(profile: DayProfile) = "planner.availability.${profile.name}"
}
