package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

private const val KEY = "planner.inserted_trips"
private const val FIELDS = 5
private const val TO_PLACE_FIELD = 3
private const val EVENT_FIELD = 4
private const val DAYS_KEPT = 7

/** A trip the app wrote by itself when a task was confirmed. */
internal data class InsertedTrip(
    val day: LocalDate,
    val taskId: String,
    val arriveMinute: Int,
    val toId: String,
    val eventId: String,
)

/** Whether this trip of [day] was already written once, so it is not proposed again. */
internal fun List<InsertedTrip>.covers(day: LocalDate, leg: TravelLeg): Boolean =
    any { it.day == day && it.arriveMinute == leg.arriveMinute && it.toId == leg.toId }

/**
 * Which trips were written for which task, on this device: one the user deletes is not proposed again, and
 * one whose task leaves that time goes with it.
 */
internal class InsertedTrips(
    private val settings: KeyValueStore,
) {
    fun observe(): Flow<List<InsertedTrip>> = settings.observe(KEY).map(::decode)

    suspend fun add(trips: List<InsertedTrip>) {
        if (trips.isEmpty()) return
        val oldest = trips.minOf { it.day }.minus(DAYS_KEPT, DateTimeUnit.DAY)
        put(observe().first().filter { it.day >= oldest } + trips)
    }

    /** Forgets the trips of [taskIds] and returns them. */
    suspend fun take(taskIds: Set<String>): List<InsertedTrip> {
        val (taken, left) = observe().first().partition { it.taskId in taskIds }
        if (taken.isNotEmpty()) put(left)
        return taken
    }

    private suspend fun put(trips: List<InsertedTrip>) =
        settings.put(
            KEY,
            trips.joinToString("\n") { "${it.day}|${it.taskId}|${it.arriveMinute}|${it.toId}|${it.eventId}" },
        )

    private fun decode(value: String?): List<InsertedTrip> =
        value.orEmpty().lines().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != FIELDS) return@mapNotNull null
            val day = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val arrive = parts[2].toIntOrNull() ?: return@mapNotNull null
            InsertedTrip(day, parts[1], arrive, parts[TO_PLACE_FIELD], parts[EVENT_FIELD])
        }
}
