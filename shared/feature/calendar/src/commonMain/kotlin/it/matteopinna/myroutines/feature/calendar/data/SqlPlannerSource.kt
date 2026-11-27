package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.coroutines.flow.Flow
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
                    )
                }
            }

    override fun observeProfile(day: LocalDate): Flow<DayProfile> =
        settings
            .observe(
                profileKey(day),
            ).map(DayProfile::fromStorage)

    override suspend fun setProfile(day: LocalDate, profile: DayProfile) = settings.put(profileKey(day), profile.name)

    override fun observeAvailability(profile: DayProfile): Flow<Availability> =
        settings.observe(availabilityKey(profile)).map { Availability.decode(it) ?: profile.defaults }

    override suspend fun setAvailability(profile: DayProfile, availability: Availability) =
        settings.put(availabilityKey(profile), availability.encode())

    override suspend fun reschedule(moves: Map<String, LocalDate>): Outcome<Unit> =
        database.write(dispatchers) { moves.forEach { (id, day) -> tasks.reschedule(id, day.toString()) } }

    private fun profileKey(day: LocalDate) = "planner.profile.$day"

    private fun availabilityKey(profile: DayProfile) = "planner.availability.${profile.name}"
}
